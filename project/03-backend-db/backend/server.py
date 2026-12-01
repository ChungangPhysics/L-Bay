"""L-Bay course-demo JSON API. Python 3.10+, standard library only."""

import argparse
from contextlib import closing
import hashlib
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import hmac
import json
import logging
import re
import secrets
import sqlite3
import threading
import time
from pathlib import Path
from urllib.parse import urlsplit

from simulator import IDS, snapshot

USERNAME = re.compile(r"[a-zA-Z0-9_.-]{3,32}")
TOKEN = re.compile(r"[A-Za-z0-9_-]{43}")
FAVORITE_PATH = re.compile(r"/api/v1/favorites/(mock-elevator-[0-9]+)")
SESSION_SECONDS = 24 * 60 * 60
MAX_BODY = 4096
SCHEMA = """
CREATE TABLE IF NOT EXISTS users (
  id INTEGER PRIMARY KEY,
  username TEXT NOT NULL UNIQUE COLLATE NOCASE,
  salt BLOB NOT NULL,
  password_hash BLOB NOT NULL
);
CREATE TABLE IF NOT EXISTS sessions (
  token_hash BLOB PRIMARY KEY,
  user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  expires_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS favorites (
  user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  elevator_id TEXT NOT NULL,
  label TEXT,
  PRIMARY KEY (user_id, elevator_id)
);
"""


class ApiError(Exception):
    def __init__(self, status, code, message):
        self.status, self.code, self.message = status, code, message


def password_hash(password, salt):
    return hashlib.scrypt(password.encode("utf-8"), salt=salt, n=2**15, r=8, p=1, maxmem=64 * 1024 * 1024)


def token_hash(token):
    return hashlib.sha256(token.encode("ascii")).digest()


def credentials(data):
    if set(data) != {"username", "password"}:
        raise ApiError(400, "invalid_credentials", "Provide username and password.")
    u, p = data["username"], data["password"]
    if (
        not isinstance(u, str) or not USERNAME.fullmatch(u) or not isinstance(p, str)
        or not 8 <= len(p) <= 128 or not p.isprintable()
    ):
        raise ApiError(400, "invalid_credentials", "Use a 3–32 character username and an 8–128 character password.")
    return u, p


def favorite_label(data, *, optional=False):
    if "label" not in data and not optional:
        raise ApiError(400, "invalid_label", "Provide label or null.")
    label = data.get("label")
    if label is not None:
        if not isinstance(label, str) or not 1 <= len(label.strip()) <= 40 or not label.isprintable():
            raise ApiError(400, "invalid_label", "Label must be null or 1–40 printable characters.")
        label = label.strip()
    return label


class App:
    def __init__(self, db_path):
        self.db_path = Path(db_path)
        self.db_path.parent.mkdir(mode=0o700, parents=True, exist_ok=True)
        try:
            self.db_path.touch(mode=0o600, exist_ok=False)
        except FileExistsError:
            pass
        self.started = time.monotonic_ns()
        self.auth_slots = threading.BoundedSemaphore(2)
        self.dummy_salt = secrets.token_bytes(16)
        with closing(self.connect()) as db, db:
            db.executescript(SCHEMA)

    def connect(self):
        db = sqlite3.connect(self.db_path, timeout=5)
        db.row_factory = sqlite3.Row
        db.execute("PRAGMA foreign_keys = ON")
        return db

    def authenticate(self, header, db):
        parts = (header or "").split()
        if len(parts) != 2 or parts[0].lower() != "bearer" or not TOKEN.fullmatch(parts[1]):
            raise ApiError(401, "unauthorized", "A valid bearer token is required.")
        digest = token_hash(parts[1])
        user = db.execute(
            "SELECT u.id, u.username FROM sessions s JOIN users u ON u.id=s.user_id "
            "WHERE s.token_hash=? AND s.expires_at>?",
            (digest, int(time.time())),
        ).fetchone()
        if user is None:
            raise ApiError(401, "unauthorized", "A valid bearer token is required.")
        return user, digest

    def handle(self, method, path, headers, get_body):
        if path == "/api/v1/health" and method == "GET":
            return 200, {"status": "ok", "mode": "simulation"}
        if path == "/api/v1/elevators" and method == "GET":
            now_ms = time.time_ns() // 1_000_000
            elapsed_ms = (time.monotonic_ns() - self.started) // 1_000_000
            return 200, {
                "buildingId": "cau-310", "source": "simulation", "simulated": True,
                "elevators": snapshot(elapsed_ms, now_ms),
            }
        if path in ("/api/v1/auth/register", "/api/v1/auth/login") and method == "POST":
            username, password = credentials(get_body())
            if not self.auth_slots.acquire(blocking=False):
                raise ApiError(429, "busy", "Retry shortly.")
            try:
                with closing(self.connect()) as db, db:
                    if path.endswith("/register"):
                        salt = secrets.token_bytes(16)
                        hashed = password_hash(password, salt)
                        try:
                            cur = db.execute(
                                "INSERT INTO users(username,salt,password_hash) VALUES(?,?,?)",
                                (username, salt, hashed),
                            )
                        except sqlite3.IntegrityError:
                            raise ApiError(409, "username_taken", "Username is already in use.") from None
                        return 201, {"user": {"id": cur.lastrowid, "username": username}}
                    row = db.execute("SELECT * FROM users WHERE username=?", (username,)).fetchone()
                    candidate = password_hash(password, row["salt"] if row else self.dummy_salt)
                    if not row or not hmac.compare_digest(candidate, row["password_hash"]):
                        raise ApiError(401, "invalid_login", "Incorrect username or password.")
                    token = secrets.token_urlsafe(32)
                    now = int(time.time())
                    db.execute("DELETE FROM sessions WHERE expires_at <= ?", (now,))
                    db.execute("INSERT INTO sessions VALUES(?,?,?)", (token_hash(token), row["id"], now + SESSION_SECONDS))
                    return 200, {
                        "accessToken": token, "tokenType": "Bearer", "expiresIn": SESSION_SECONDS,
                        "user": {"id": row["id"], "username": row["username"]},
                    }
            finally:
                self.auth_slots.release()

        favorite = FAVORITE_PATH.fullmatch(path)
        valid = ((path, method) in {("/api/v1/me", "GET"), ("/api/v1/auth/logout", "POST"),
                                    ("/api/v1/favorites", "GET"), ("/api/v1/favorites", "POST")}
                 or (favorite and method in {"PATCH", "DELETE"}))
        if not valid:
            raise ApiError(404, "not_found", "Endpoint not found.")
        with closing(self.connect()) as db, db:
            user, digest = self.authenticate(headers.get("Authorization"), db)
            uid = user["id"]
            if path == "/api/v1/me":
                return 200, {"user": dict(user)}
            if path == "/api/v1/auth/logout":
                db.execute("DELETE FROM sessions WHERE token_hash=?", (digest,))
                return 204, None
            if path == "/api/v1/favorites" and method == "GET":
                rows = db.execute(
                    "SELECT elevator_id AS elevatorId, label FROM favorites WHERE user_id=? "
                    "ORDER BY CAST(substr(elevator_id, 15) AS INTEGER)", (uid,),
                )
                return 200, {"favorites": [dict(row) for row in rows]}
            if path == "/api/v1/favorites":
                data = get_body()
                eid = data.get("elevatorId")
                if not isinstance(eid, str) or eid not in IDS or set(data) - {"elevatorId", "label"}:
                    raise ApiError(400, "invalid_favorite", "Provide a known elevatorId and optional label.")
                label = favorite_label(data, optional=True)
                try:
                    db.execute("INSERT INTO favorites VALUES(?,?,?)", (uid, eid, label))
                except sqlite3.IntegrityError:
                    raise ApiError(409, "favorite_exists", "Elevator is already a favorite.") from None
                return 201, {"elevatorId": eid, "label": label}
            eid = favorite.group(1)
            if method == "PATCH":
                data = get_body()
                if set(data) != {"label"}:
                    raise ApiError(400, "invalid_label", "Provide only label.")
                label = favorite_label(data)
                cur = db.execute("UPDATE favorites SET label=? WHERE user_id=? AND elevator_id=?", (label, uid, eid))
                result = (200, {"elevatorId": eid, "label": label})
            else:
                cur = db.execute("DELETE FROM favorites WHERE user_id=? AND elevator_id=?", (uid, eid))
                result = (204, None)
            if cur.rowcount == 0:
                raise ApiError(404, "favorite_not_found", "Favorite not found.")
            return result


class Handler(BaseHTTPRequestHandler):
    server_version = "L-Bay-Demo"

    def setup(self):
        super().setup()
        self.connection.settimeout(5)

    def log_message(self, fmt, *args):
        # Do not log request URLs, user credentials, tokens or body.
        return

    def body(self):
        if self.headers.get_content_type() != "application/json":
            raise ApiError(415, "unsupported_content_type", "Use application/json.")
        raw = self.headers.get("Content-Length", "")
        if not re.fullmatch(r"[0-9]{1,10}", raw):
            raise ApiError(400, "invalid_body", "A valid Content-Length is required.")
        size = int(raw)
        if not 0 < size <= MAX_BODY:
            raise ApiError(413, "invalid_size", "JSON body must be 1–4096 bytes.")
        try:
            data = json.loads(self.rfile.read(size).decode("utf-8"))
        except (ValueError, RecursionError):
            raise ApiError(400, "invalid_json", "Invalid JSON.") from None
        if not isinstance(data, dict):
            raise ApiError(400, "invalid_json", "Expected a JSON object.")
        return data

    def dispatch(self):
        try:
            path = urlsplit(self.path).path
            status, data = self.server.app.handle(self.command, path, self.headers, self.body)
        except ApiError as e:
            status, data = e.status, {"error": {"code": e.code, "message": e.message}}
        except ValueError:
            status, data = 400, {"error": {"code": "bad_request", "message": "Invalid request."}}
        except TimeoutError:
            return
        except Exception as e:
            logging.error("Request failed: %s", type(e).__name__)
            status, data = 500, {"error": {"code": "internal_error", "message": "Internal server error."}}
        raw = b"" if data is None else json.dumps(data, ensure_ascii=False).encode("utf-8")
        try:
            self.send_response(status)
            self.send_header("Cache-Control", "no-store")
            self.send_header("X-Content-Type-Options", "nosniff")
            self.send_header("Content-Length", str(len(raw)))
            if raw:
                self.send_header("Content-Type", "application/json; charset=utf-8")
            if status == 401:
                self.send_header("WWW-Authenticate", "Bearer")
            self.end_headers()
            if raw:
                self.wfile.write(raw)
        except (BrokenPipeError, ConnectionResetError):
            pass

    do_GET = do_POST = do_PATCH = do_DELETE = dispatch


def make_server(host, port, db_path):
    app = App(db_path)
    server = ThreadingHTTPServer((host, port), Handler)
    server.app = app
    return server


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--port", type=int, default=8000)
    parser.add_argument("--db", default=str(Path(__file__).resolve().parent / ".data" / "lbay.sqlite3"))
    args = parser.parse_args()
    with make_server("127.0.0.1", args.port, args.db) as server:
        print(f"L-Bay simulation listening at http://127.0.0.1:{server.server_port}", flush=True)
        try:
            server.serve_forever()
        except KeyboardInterrupt:
            pass
