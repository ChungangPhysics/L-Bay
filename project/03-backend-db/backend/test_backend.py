from contextlib import closing
import http.client
import json
from pathlib import Path
import sqlite3
import tempfile
import threading
import time
import unittest

from server import make_server, token_hash
from simulator import CYCLES, FLOORS, IDS, STOPS, snapshot


class SimulationTests(unittest.TestCase):
    def test_contract_and_transfer_stops(self):
        cars = {c["id"]: c for c in snapshot(0, 41)}
        self.assertEqual(set(cars), IDS)
        self.assertEqual(len(cars), 12)
        self.assertEqual(set(cars["mock-elevator-2"]["servedFloors"]) & {-6, -3, 12}, {-6, -3})
        self.assertEqual(set(cars["mock-elevator-5"]["servedFloors"]) & {-6, -3, 12}, {-3, 12})
        self.assertTrue(all(c["observedAtMillis"] == 41 for c in cars.values()))

    def test_entire_cycle_has_valid_positions_and_closed_moving_doors(self):
        for cycle in CYCLES:
            for elapsed in range(0, cycle.starts[-1], 500):
                c = cycle.snapshot(elapsed, 41)
                self.assertIn(c["currentFloor"], FLOORS)
                self.assertNotIn(0, c["servedFloors"])
                self.assertTrue(set(c["destinationFloors"]) <= set(STOPS[cycle.number]))
                if c["direction"] != "IDLE":
                    self.assertEqual(c["doorStatus"], "CLOSED")
                else:
                    self.assertIn(c["currentFloor"], cycle.stops)

    def test_known_door_and_movement_timing(self):
        cycle = CYCLES[0]
        self.assertEqual(cycle.snapshot(2000, 41)["doorStatus"], "OPEN")
        self.assertEqual(cycle.snapshot(6000, 41)["direction"], "UP")
        self.assertEqual(cycle.snapshot(7200, 41)["currentFloor"], -5)


class HttpTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.db_path = Path(self.tmp.name) / "test.sqlite3"
        self.start_server()

    def start_server(self):
        self.server = make_server("127.0.0.1", 0, self.db_path)
        self.thread = threading.Thread(target=self.server.serve_forever, args=(0.05,), daemon=True)
        self.thread.start()

    def stop_server(self):
        self.server.shutdown()
        self.server.server_close()
        self.thread.join()

    def tearDown(self):
        self.stop_server()

    def request(self, method, path, obj=None, token=None, *, raw=None, content_type=None):
        con = http.client.HTTPConnection("127.0.0.1", self.server.server_port, timeout=5)
        headers = {}
        if token:
            headers["Authorization"] = "Bearer " + token
        if obj is not None:
            raw = json.dumps(obj)
            content_type = "application/json"
        if content_type:
            headers["Content-Type"] = content_type
        try:
            con.request(method, "/api/v1" + path, body=raw, headers=headers)
            res = con.getresponse()
            self.assertEqual(res.getheader("Cache-Control"), "no-store")
            body = res.read()
            return res.status, json.loads(body) if body else None
        finally:
            con.close()

    def signup(self, user="demo_user", password="example-test-only"):
        return self.request("POST", "/auth/register", {"username": user, "password": password})

    def login(self, user="demo_user", password="example-test-only"):
        return self.request("POST", "/auth/login", {"username": user, "password": password})

    def new_user(self, user="demo_user"):
        self.assertEqual(self.signup(user)[0], 201)
        status, payload = self.login(user)
        self.assertEqual(status, 200)
        return payload["accessToken"]

    def test_http_simulation_shape_and_freshness(self):
        self.assertEqual(self.request("GET", "/health"), (200, {"status": "ok", "mode": "simulation"}))
        status, payload = self.request("GET", "/elevators")
        self.assertEqual(status, 200)
        self.assertIs(payload["simulated"], True)
        self.assertEqual(payload["buildingId"], "cau-310")
        self.assertEqual(len(payload["elevators"]), 12)
        for c in payload["elevators"]:
            self.assertLess(abs(time.time_ns() // 1_000_000 - c["observedAtMillis"]), 1000)

    def test_duplicate_invalid_login_logout(self):
        token = self.new_user()
        self.assertEqual(self.signup("DEMO_USER")[0], 409)
        self.assertEqual(self.login(password="wrong-password")[0], 401)
        self.assertEqual(self.login(user="absent_user")[0], 401)
        self.assertEqual(self.request("GET", "/me", token=token)[1]["user"]["username"], "demo_user")
        self.assertEqual(self.request("POST", "/auth/logout", token=token), (204, None))
        self.assertEqual(self.request("GET", "/me", token=token)[0], 401)

    def test_favorites_crud_and_account_isolation(self):
        a, b = self.new_user("alice"), self.new_user("bobby")
        eid = "mock-elevator-2"
        path = "/favorites/" + eid
        self.assertEqual(self.request("GET", "/favorites")[0], 401)
        self.assertEqual(self.request("POST", "/favorites", {"elevatorId": eid}, a)[0], 201)
        self.assertEqual(self.request("POST", "/favorites", {"elevatorId": eid}, a)[0], 409)
        self.assertEqual(self.request("GET", "/favorites", token=b)[1], {"favorites": []})
        self.assertEqual(self.request("PATCH", path, {"label": "B6"}, b)[0], 404)
        self.assertEqual(self.request("DELETE", path, token=b)[0], 404)
        self.assertEqual(self.request("PATCH", path, {"label": " 출근 "}, a), (200, {"elevatorId": eid, "label": "출근"}))
        self.assertEqual(self.request("GET", "/favorites", token=a)[1]["favorites"], [{"elevatorId": eid, "label": "출근"}])
        self.assertEqual(self.request("DELETE", path, token=a), (204, None))
        self.assertEqual(self.request("GET", "/favorites", token=a)[1], {"favorites": []})

    def test_persistence_and_token_expiry(self):
        token = self.new_user()
        with closing(sqlite3.connect(self.db_path)) as db:
            salt, digest = db.execute("SELECT salt,password_hash FROM users").fetchone()
            stored = db.execute("SELECT token_hash FROM sessions").fetchone()[0]
            self.assertEqual(len(salt), 16)
            self.assertEqual(len(digest), 64)
            self.assertNotIn(b"example-test-only", digest)
            self.assertEqual(stored, token_hash(token))
        self.assertEqual(self.request("POST", "/favorites", {"elevatorId": "mock-elevator-12"}, token)[0], 201)
        self.stop_server()
        self.start_server()
        self.assertEqual(self.request("GET", "/favorites", token=token)[1]["favorites"][0]["elevatorId"], "mock-elevator-12")
        with closing(sqlite3.connect(self.db_path)) as db, db:
            db.execute("UPDATE sessions SET expires_at = 0")
        self.assertEqual(self.request("GET", "/me", token=token)[0], 401)

    def test_invalid_inputs_are_rejected(self):
        self.assertEqual(self.signup("x")[0], 400)
        self.assertEqual(self.request("POST", "/auth/register", raw="{", content_type="application/json")[0], 400)
        self.assertEqual(self.request("POST", "/auth/register", raw="[]", content_type="application/json")[0], 400)
        self.assertEqual(self.request("POST", "/auth/register", raw="x"*4097, content_type="application/json")[0], 413)
        self.assertEqual(self.request("POST", "/auth/register", raw="text", content_type="text/plain")[0], 415)
        token = self.new_user()
        self.assertEqual(self.request("POST", "/favorites", {"elevatorId": "mock-elevator-13"}, token)[0], 400)
        self.assertEqual(self.request("POST", "/favorites", {"elevatorId": "mock-elevator-2", "label": " "}, token)[0], 400)
        self.assertEqual(self.request("GET", "/me", token="x")[0], 401)
        self.assertEqual(self.request("GET", "/missing")[0], 404)


if __name__ == "__main__":
    unittest.main()
