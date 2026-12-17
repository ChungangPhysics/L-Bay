"""L-Bay course-demo JSON API. Python 3.10+, standard library only."""

import argparse
from contextlib import closing
import hashlib
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import hmac
from ipaddress import IPv4Address, IPv4Network
import json
import logging
import re
import secrets
import sqlite3
import threading
import time
from pathlib import Path
from urllib.parse import urlsplit

from simulator import FLOORS, IDS, snapshot

USERNAME = re.compile(r"[a-zA-Z0-9_.-]{3,32}")
TOKEN = re.compile(r"[A-Za-z0-9_-]{43}")
FAVORITE_PATH = re.compile(r"/api/v1/favorites/(mock-elevator-[0-9]+)")
COURSE_PATH = re.compile(r"/api/v1/courses/([0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12})")
SESSION_SECONDS = 24 * 60 * 60
MAX_BODY = 4096
MAX_COURSE_BODY = 32 * 1024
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
CREATE TABLE IF NOT EXISTS recovery_codes (
  user_id INTEGER PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  code_hash BLOB NOT NULL
);
CREATE TABLE IF NOT EXISTS favorites (
  user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  elevator_id TEXT NOT NULL,
  label TEXT,
  PRIMARY KEY (user_id, elevator_id)
);
CREATE TABLE IF NOT EXISTS courses (
  user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  course_id TEXT NOT NULL,
  course_json TEXT NOT NULL,
  PRIMARY KEY (user_id, course_id)
);
"""


class ApiError(Exception):
    def __init__(self, status, code, message):
        self.status, self.code, self.message = status, code, message


def password_hash(password, salt):
    return hashlib.scrypt(password.encode("utf-8"), salt=salt, n=2**15, r=8, p=1, maxmem=64 * 1024 * 1024)


def token_hash(token):
    return hashlib.sha256(token.encode("ascii")).digest()


def issue_recovery_code(db, uid):
    key = secrets.token_hex(16).upper()
    db.execute("INSERT INTO recovery_codes(user_id,code_hash) VALUES(?,?) "
               "ON CONFLICT(user_id) DO UPDATE SET code_hash=excluded.code_hash",
               (uid, token_hash(key)))
    return "-".join(key[i:i + 4] for i in range(0, len(key), 4))


def valid_password(value):
    return isinstance(value, str) and 8 <= len(value) <= 128 and value.isprintable()


def credentials(data):
    if set(data) != {"username", "password"}:
        raise ApiError(400, "invalid_credentials", "Provide username and password.")
    u, p = data["username"], data["password"]
    if not isinstance(u, str) or not USERNAME.fullmatch(u) or not valid_password(p):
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


def course_text(value, field, minimum, maximum):
    if isinstance(value, str):
        value = value.strip()
        if minimum <= len(value) <= maximum and not re.search(r"[\ud800-\udfff]", value):
            return value
    raise ApiError(400, "invalid_course", f"{field} must be a string of {minimum}–{maximum} characters.")


def parse_course(course_id, data):
    if set(data) - {"name", "professor", "meetings"}:
        raise ApiError(400, "invalid_course", "Unexpected course field.")
    name = course_text(data.get("name"), "name", 1, 80)
    professor = course_text(data.get("professor", ""), "professor", 0, 80)
    rows = data.get("meetings")
    if not isinstance(rows, list) or not 1 <= len(rows) <= 16:
        raise ApiError(400, "invalid_course", "Provide 1–16 meetings.")
    meetings = []
    for row in rows:
        if not isinstance(row, dict) or set(row) - {"day", "startMinute", "endMinute", "place", "floor"}:
            raise ApiError(400, "invalid_course", "Invalid meeting fields.")
        day, start, end = (row.get(key) for key in ("day", "startMinute", "endMinute"))
        if type(day) is not int or day not in range(1, 8):
            raise ApiError(400, "invalid_course", "day must be an ISO weekday (1–7).")
        if type(start) is not int or type(end) is not int or not 0 <= start < end <= 1440:
            raise ApiError(400, "invalid_course", "Meeting times must satisfy 0 <= startMinute < endMinute <= 1440.")
        floor = row.get("floor")
        if floor is not None and (type(floor) is not int or floor not in FLOORS):
            raise ApiError(400, "invalid_course", "floor must be null or a floor in building 310.")
        place = course_text(row.get("place", ""), "place", 0, 120)
        if any(m["day"] == day and start < m["endMinute"] and m["startMinute"] < end for m in meetings):
            raise ApiError(400, "invalid_course", "Meetings for this course overlap.")
        meetings.append({"day": day, "startMinute": start, "endMinute": end, "place": place, "floor": floor})
    return {"id": course_id, "name": name, "professor": professor, "meetings": meetings}


def put_course(db, uid, course, create_only):
    # Reserve the writer before reading, so concurrent inserts see the latest timetable.
    db.execute("BEGIN IMMEDIATE")
    course_id = course["id"]
    previous = db.execute("SELECT course_json FROM courses WHERE user_id=? AND course_id=?",
                          (uid, course_id)).fetchone()
    if previous and create_only:
        raise ApiError(409, "course_exists", "Course already exists.")
    old_meetings = json.loads(previous["course_json"])["meetings"] if previous else []
    old_times = {(m["day"], m["startMinute"], m["endMinute"]) for m in old_meetings}
    new_times = [(m["day"], m["startMinute"], m["endMinute"]) for m in course["meetings"]]
    changed_times = [slot for slot in new_times if slot not in old_times]
    if changed_times:
        rows = db.execute("SELECT course_json FROM courses WHERE user_id=? AND course_id<>? ORDER BY course_id",
                          (uid, course_id))
        for row in rows:
            existing = json.loads(row["course_json"])
            for day, start, end in changed_times:
                for meeting in existing["meetings"]:
                    overlap_start = max(start, meeting["startMinute"])
                    overlap_end = min(end, meeting["endMinute"])
                    if day == meeting["day"] and overlap_start < overlap_end:
                        return 409, {"error": {
                            "code": "course_time_conflict",
                            "message": "Course time overlaps an existing course.",
                            "conflict": {"courseName": existing["name"], "day": day,
                                         "startMinute": overlap_start, "endMinute": overlap_end},
                        }}
    db.execute("INSERT INTO courses(user_id,course_id,course_json) VALUES(?,?,?) "
               "ON CONFLICT(user_id,course_id) DO UPDATE SET course_json=excluded.course_json",
               (uid, course_id, json.dumps(course, ensure_ascii=False)))
    return 200, {"course": course}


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

    def reset_password(self, db, data):
        if set(data) != {"username", "recoveryCode", "newPassword"}:
            raise ApiError(400, "invalid_credentials", "Provide username, recoveryCode and newPassword.")
        username, password = credentials({"username": data["username"], "password": data["newPassword"]})
        key = data["recoveryCode"]
        if isinstance(key, str):
            key = key.replace("-", "").replace(" ", "")
        if not isinstance(key, str) or not re.fullmatch(r"[a-fA-F0-9]{32}", key):
            raise ApiError(400, "invalid_recovery_code", "Incorrect username or recovery code.")

        # Consume, replace and revoke in one transaction, even under parallel requests.
        db.execute("BEGIN IMMEDIATE")
        row = db.execute("SELECT u.id,r.code_hash FROM users u JOIN recovery_codes r ON r.user_id=u.id "
                         "WHERE u.username=?", (username,)).fetchone()
        if not row or not hmac.compare_digest(row["code_hash"], token_hash(key.upper())):
            raise ApiError(400, "invalid_recovery_code", "Incorrect username or recovery code.")
        uid = row["id"]
        salt = secrets.token_bytes(16)
        db.execute("UPDATE users SET salt=?,password_hash=? WHERE id=?", (salt, password_hash(password, salt), uid))
        db.execute("DELETE FROM sessions WHERE user_id=?", (uid,))
        return 200, {"recoveryCode": issue_recovery_code(db, uid)}

    def rotate_recovery_code(self, db, header, data):
        db.execute("BEGIN IMMEDIATE")
        user, _ = self.authenticate(header, db)
        if set(data) != {"password"} or not valid_password(data["password"]):
            raise ApiError(403, "invalid_password", "Incorrect current password.")
        row = db.execute("SELECT salt,password_hash FROM users WHERE id=?", (user["id"],)).fetchone()
        if not hmac.compare_digest(row["password_hash"], password_hash(data["password"], row["salt"])):
            raise ApiError(403, "invalid_password", "Incorrect current password.")
        return 200, {"recoveryCode": issue_recovery_code(db, user["id"])}

    def handle(self, method, path, headers, get_body, query=""):
        if path == "/api/v1/health" and method == "GET":
            return 200, {"status": "ok", "mode": "simulation"}
        if path == "/api/v1/elevators" and method == "GET":
            now_ms = time.time_ns() // 1_000_000
            elapsed_ms = (time.monotonic_ns() - self.started) // 1_000_000
            return 200, {
                "buildingId": "cau-310", "source": "simulation", "simulated": True,
                "elevators": snapshot(elapsed_ms, now_ms),
            }
        if method == "POST" and path in AUTH_PATHS:
            data = get_body()
            if not self.auth_slots.acquire(blocking=False):
                raise ApiError(429, "busy", "Retry shortly.")
            try:
                with closing(self.connect()) as db, db:
                    if path.endswith("/password-reset"):
                        return self.reset_password(db, data)
                    if path.endswith("/recovery-code"):
                        return self.rotate_recovery_code(db, headers.get("Authorization"), data)
                    username, password = credentials(data)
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
                        return 201, {"user": {"id": cur.lastrowid, "username": username},
                                     "recoveryCode": issue_recovery_code(db, cur.lastrowid)}
                    row = db.execute("SELECT * FROM users WHERE username=?", (username,)).fetchone()
                    candidate = password_hash(password, row["salt"] if row else self.dummy_salt)
                    if not row or not hmac.compare_digest(candidate, row["password_hash"]):
                        raise ApiError(401, "invalid_login", "Incorrect username or password.")
                    token = secrets.token_urlsafe(32)
                    now = int(time.time())
                    db.execute("DELETE FROM sessions WHERE expires_at <= ?", (now,))
                    # A concurrent reset may revoke the password between verification and this write.
                    session = db.execute("INSERT INTO sessions(token_hash,user_id,expires_at) "
                                         "SELECT ?,id,? FROM users WHERE id=? AND password_hash=?",
                                         (token_hash(token), now + SESSION_SECONDS, row["id"], candidate))
                    if not session.rowcount:
                        raise ApiError(401, "invalid_login", "Incorrect username or password.")
                    return 200, {
                        "accessToken": token, "tokenType": "Bearer", "expiresIn": SESSION_SECONDS,
                        "user": {"id": row["id"], "username": row["username"]},
                    }
            finally:
                self.auth_slots.release()

        favorite = FAVORITE_PATH.fullmatch(path)
        course = COURSE_PATH.fullmatch(path)
        valid = ((path, method) in {("/api/v1/me", "GET"), ("/api/v1/auth/logout", "POST"),
                                    ("/api/v1/favorites", "GET"), ("/api/v1/favorites", "POST"),
                                    ("/api/v1/courses", "GET")}
                 or (favorite and method in {"PATCH", "DELETE"})
                 or (course and method in {"PUT", "DELETE"}))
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
            if path == "/api/v1/courses":
                rows = db.execute("SELECT course_json FROM courses WHERE user_id=? ORDER BY course_id", (uid,))
                return 200, {"courses": [json.loads(row["course_json"]) for row in rows]}
            if course:
                course_id = course.group(1)
                if method == "DELETE":
                    db.execute("DELETE FROM courses WHERE user_id=? AND course_id=?", (uid, course_id))
                    return 204, None
                if query not in ("", "createOnly=true", "createOnly=false"):
                    raise ApiError(400, "invalid_query", "Use createOnly=true or omit the query.")
                value = parse_course(course_id, get_body(MAX_COURSE_BODY))
                return put_course(db, uid, value, query == "createOnly=true")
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


AUTH_PATHS = {
    "/api/v1/auth/register", "/api/v1/auth/login",
    "/api/v1/auth/password-reset", "/api/v1/auth/recovery-code",
}


class AuthWindow:
    """Bound memory and work by retaining at most 120 accepted requests."""

    def __init__(self, clock=time.monotonic):
        self.clock = clock
        self.lock = threading.Lock()
        self.events = []

    def admit(self, peer):
        with self.lock:
            now = self.clock()
            self.events = [(ts, ip) for ts, ip in self.events if ts > now - 60]
            if len(self.events) >= 120 or sum(ip == peer for _, ip in self.events) >= 20:
                raise ApiError(429, "rate_limited", "Retry in one minute.")
            self.events.append((now, peer))


class Handler(BaseHTTPRequestHandler):
    server_version = "L-Bay-Demo"

    def setup(self):
        super().setup()
        self.connection.settimeout(5)

    def log_message(self, fmt, *args):
        # Do not log request URLs, user credentials, tokens or body.
        return

    def body(self, max_size=MAX_BODY):
        if self.headers.get_content_type() != "application/json":
            raise ApiError(415, "unsupported_content_type", "Use application/json.")
        raw = self.headers.get("Content-Length", "")
        if not re.fullmatch(r"[0-9]{1,10}", raw):
            raise ApiError(400, "invalid_body", "A valid Content-Length is required.")
        size = int(raw)
        if not 0 < size <= max_size:
            raise ApiError(413, "invalid_size", f"JSON body must be 1–{max_size} bytes.")
        try:
            data = json.loads(self.rfile.read(size).decode("utf-8"))
        except (ValueError, RecursionError):
            raise ApiError(400, "invalid_json", "Invalid JSON.") from None
        if not isinstance(data, dict):
            raise ApiError(400, "invalid_json", "Expected a JSON object.")
        return data

    def dispatch(self):
        try:
            url = urlsplit(self.path)
            if self.command == "POST" and url.path in AUTH_PATHS:
                self.server.auth_window.admit(self.client_address[0])
            status, data = self.server.app.handle(self.command, url.path, self.headers, self.body, url.query)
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
            if status == 429 and data["error"]["code"] == "rate_limited":
                self.send_header("Retry-After", "60")
            if status == 401:
                self.send_header("WWW-Authenticate", "Bearer")
            self.end_headers()
            if raw:
                self.wfile.write(raw)
        except (BrokenPipeError, ConnectionResetError):
            pass

    do_GET = do_POST = do_PUT = do_PATCH = do_DELETE = dispatch


def make_server(host, port, db_path):
    app = App(db_path)
    server = ThreadingHTTPServer((host, port), Handler)
    server.auth_window = AuthWindow()
    server.app = app
    return server


def demo_host(value):
    """기본 USB 연결 또는 사용자가 지정한 사설망 인터페이스 하나만 허용한다."""
    try:
        address = IPv4Address(value)
    except ValueError as exc:
        raise argparse.ArgumentTypeError("사설 IPv4 주소를 입력하세요.") from exc
    if value == "127.0.0.1" or any(address in IPv4Network(block)
                                   for block in ("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16")):
        return str(address)
    raise argparse.ArgumentTypeError("127.0.0.1 또는 컴퓨터의 사설 IPv4 주소만 사용할 수 있습니다.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--host", type=demo_host, default="127.0.0.1",
                        help="USB 기본값 127.0.0.1 또는 이 컴퓨터의 사설 IPv4 주소")
    parser.add_argument("--port", type=int, default=8000)
    parser.add_argument("--db", default=str(Path(__file__).resolve().parent / ".data" / "lbay.sqlite3"))
    args = parser.parse_args()
    with make_server(args.host, args.port, args.db) as server:
        print(f"L-Bay simulation listening at http://{args.host}:{server.server_port}", flush=True)
        try:
            server.serve_forever()
        except KeyboardInterrupt:
            pass
