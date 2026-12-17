import argparse
from contextlib import closing
from concurrent.futures import ThreadPoolExecutor
import http.client
import json
from pathlib import Path
import sqlite3
import tempfile
import threading
import time
import unittest

from server import ApiError, AuthWindow, demo_host, make_server, token_hash
from simulator import CYCLES, FLOORS, IDS, STOPS, snapshot


class SimulationTests(unittest.TestCase):
    def test_demo_host_only_allows_loopback_and_private_ipv4(self):
        for host in ("127.0.0.1", "10.0.0.3", "172.16.0.9", "192.168.1.2"):
            self.assertEqual(demo_host(host), host)
        for host in ("0.0.0.0", "::", "example.org", "172.32.0.1", "8.8.8.8"):
            with self.assertRaises(argparse.ArgumentTypeError):
                demo_host(host)

    def test_simulated_weight_matches_percentage_at_each_stop(self):
        for cycle in CYCLES:
            for elapsed in range(0, cycle.starts[-1], 500):
                car = cycle.snapshot(elapsed, 0)
                self.assertEqual(car["ratedLoadKg"], 1500)
                self.assertEqual(car["loadKg"] % 75, 0)
                self.assertEqual(car["loadKg"] * 100, car["ratedLoadKg"] * car["loadPercent"])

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

    def test_load_changes_only_with_open_doors_across_the_whole_cycle(self):
        for cycle in CYCLES:
            previous = cycle.snapshot(0, 41)
            deltas = []
            for t in range(100, cycle.starts[-1] + 1, 100):
                car = cycle.snapshot(t, 41)
                load = car["loadPercent"]
                self.assertIn(load, range(101))
                delta = load - previous["loadPercent"]
                if delta:
                    self.assertEqual((previous["doorStatus"], car["doorStatus"]), ("OPEN", "OPEN"))
                    self.assertEqual(car["direction"], "IDLE")
                    self.assertEqual(abs(delta), 5)
                    deltas.append(delta)
                previous = car
            self.assertLess(min(deltas), 0)
            self.assertGreater(max(deltas), 0)

    def test_load_changes_are_visible_while_open_at_app_poll_interval(self):
        for cycle in CYCLES:
            previous = cycle.snapshot(0, 41)
            # 앱의 1초 대기에 응답 지연 0.1초를 더해도 문이 닫히기 전에 갱신된다.
            for t in range(1100, cycle.starts[-1] + 1100, 1100):
                car = cycle.snapshot(t, 41)
                if car["loadPercent"] != previous["loadPercent"]:
                    self.assertEqual(car["doorStatus"], "OPEN")
                    self.assertLessEqual(abs(car["loadPercent"] - previous["loadPercent"]), 15)
                previous = car

    def test_load_is_repeatable_and_passengers_exit_before_boarding(self):
        for cycle in CYCLES:
            for start, end in zip(cycle.starts, cycle.starts[1:]):
                arrival = (start - cycle.offset) % cycle.starts[-1]
                loads = [cycle.snapshot(arrival + t, 41)["loadPercent"] for t in range(0, end - start, 100)]
                split = loads.index(min(loads))
                self.assertEqual(loads[:split], sorted(loads[:split], reverse=True))
                self.assertEqual(loads[split:], sorted(loads[split:]))
                self.assertEqual(cycle.snapshot(arrival, 44)["loadPercent"], loads[0])
                self.assertEqual(cycle.snapshot(arrival + cycle.starts[-1], 45)["loadPercent"], loads[0])
                self.assertEqual(cycle.snapshot(arrival + end - start, 46)["loadPercent"], loads[-1])

    def test_peak_boarding_depends_on_departure_direction_and_available_space(self):
        peaks = {(-3, "UP"), (1, "UP"), (5, "UP"), (6, "DOWN"), (7, "DOWN"), (9, "DOWN")}
        increases = {key: set() for key in peaks}
        for cycle in CYCLES:
            for start, end in zip(cycle.starts, cycle.starts[1:]):
                arrival = (start - cycle.offset) % cycle.starts[-1]
                floor = cycle.snapshot(arrival, 41)["currentFloor"]
                departing = cycle.snapshot(arrival + end - start - 1, 41)
                key = floor, departing["direction"]
                lowest = min(cycle.snapshot(arrival + t, 41)["loadPercent"]
                             for t in range(0, end - start, 100))
                if floor in (cycle.stops[0], cycle.stops[-1]):
                    self.assertEqual(lowest, 0)
                boarded = departing["loadPercent"] - lowest
                self.assertLess(departing["loadPercent"], 100)
                if key in peaks:
                    self.assertLessEqual(boarded, 60)
                    increases[key].add(boarded)
                else:
                    self.assertLessEqual(boarded, 15)
        for key, values in increases.items():
            self.assertGreater(len(values), 1, key)
            self.assertGreater(max(values), 15, key)
        self.assertIn(60, set().union(*increases.values()))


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

    def test_auth_window(self):
        now = 0
        window = AuthWindow(lambda: now)
        for peer in range(6):
            for _ in range(20):
                window.admit(peer)
            with self.assertRaises(ApiError):
                window.admit(peer)
        with self.assertRaises(ApiError):
            window.admit(7)
        now = 60
        window.admit(7)
        self.assertEqual(len(window.events), 1)

    def test_auth_limit_preserves_logout_and_health(self):
        for _ in range(20):
            self.server.auth_window.admit("127.0.0.1")
        for path in ("login", "register", "password-reset", "recovery-code"):
            status, body = self.request("POST", "/auth/" + path, {})
            self.assertEqual(status, 429)
            self.assertEqual(body["error"]["code"], "rate_limited")
        self.assertEqual(self.request("GET", "/health")[0], 200)
        self.assertEqual(self.request("POST", "/auth/logout")[0], 401)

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
            self.assertEqual(c["loadKg"] * 100, c["loadPercent"] * c["ratedLoadKg"])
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

    def test_course_account_scope_updates_and_retries(self):
        a, b = self.new_user("alice"), self.new_user("bobby")
        cid = "533094ed-9dcc-4893-963b-e4a60c06def4"
        path = "/courses/" + cid
        meeting = {"day": 1, "startMinute": 540, "endMinute": 615, "place": "310관 421호", "floor": 4}
        course = {"name": "역학", "professor": "김교수", "meetings": [meeting]}
        for method, url in (("GET", "/courses"), ("PUT", path), ("DELETE", path)):
            self.assertEqual(self.request(method, url)[0], 401)
        self.assertEqual(self.request("GET", "/courses", token=a), (200, {"courses": []}))
        for _ in range(2):
            self.assertEqual(self.request("PUT", path, course, a), (200, {"course": {"id": cid, **course}}))
        self.stop_server()
        self.start_server()
        self.assertEqual(self.request("GET", "/courses", token=a), (200, {"courses": [{"id": cid, **course}]}))
        self.assertEqual(self.request("GET", "/courses", token=b), (200, {"courses": []}))
        self.assertEqual(self.request("DELETE", path, token=b), (204, None))
        self.assertEqual(self.request("PUT", path + "?createOnly=true", {**course, "name": "전기학"}, b)[0], 200)
        self.assertEqual(self.request("GET", "/courses", token=a), (200, {"courses": [{"id": cid, **course}]}))
        updated = {**course, "name": "양자역학", "meetings": [{**meeting, "floor": None}]}
        self.assertEqual(self.request("PUT", path, updated, a), (200, {"course": {"id": cid, **updated}}))
        self.stop_server()
        self.start_server()
        self.assertEqual(self.request("GET", "/courses", token=a), (200, {"courses": [{"id": cid, **updated}]}))
        self.assertEqual(self.request("GET", "/courses", token=b)[1]["courses"][0]["name"], "전기학")
        for _ in range(2):
            self.assertEqual(self.request("DELETE", path, token=a), (204, None))
        self.assertEqual(self.request("GET", "/courses", token=a), (200, {"courses": []}))
        self.assertEqual(self.request("POST", "/auth/logout", token=b), (204, None))
        self.assertEqual(self.request("DELETE", path, token=b)[0], 401)

    def test_parallel_course_import_and_independent_writes(self):
        token = self.new_user()
        path = "/courses/533094ed-9dcc-4893-963b-e4a60c06def4"
        meeting = {"day": 7, "startMinute": 1439, "endMinute": 1440}

        def put(url, name, day=7):
            return self.request("PUT", url, {"name": name, "meetings": [{**meeting, "day": day}]}, token)

        with ThreadPoolExecutor(max_workers=2) as pool:
            futures = [pool.submit(put, path + "?createOnly=true", name) for name in ("첫째", "둘째")]
            responses = [task.result() for task in futures]
            self.assertEqual(sorted(status for status, _ in responses), [200, 409])
            self.assertEqual(next(body["error"]["code"] for status, body in responses if status == 409), "course_exists")
            created = next(body["course"] for status, body in responses if status == 200)
            self.assertEqual(self.request("GET", "/courses", token=token)[1]["courses"], [created])
            self.assertEqual(created["professor"], "")
            self.assertEqual(created["meetings"], [{**meeting, "place": "", "floor": None}])
            futures = [pool.submit(put, path[:-1] + suffix, suffix, day) for day, suffix in enumerate(("0", "1"), 1)]
            self.assertTrue(all(task.result()[0] == 200 for task in futures))
        self.assertEqual({c["name"] for c in self.request("GET", "/courses", token=token)[1]["courses"]},
                         {created["name"], "0", "1"})

    def test_cross_course_conflicts_report_intersection_and_preserve_schedule(self):
        alice, bob = self.new_user("alice"), self.new_user("bob")
        base = "/courses/533094ed-9dcc-4893-963b-e4a60c06def"
        early = {"day": 1, "startMinute": 540, "endMinute": 600}
        later = {**early, "startMinute": 600, "endMinute": 660}
        first = {"name": "역학", "meetings": [early]}
        second = {"name": "수학", "meetings": [later, {**early, "day": 2}]}
        conflicting = {**early, "startMinute": 570, "endMinute": 630}
        self.assertEqual(self.request("PUT", base + "1", first, alice)[0], 200)
        status, saved = self.request("PUT", base + "2", second, alice)
        self.assertEqual(status, 200)
        incoming = {**second, "meetings": [{**early, "day": 2}, conflicting]}
        for suffix in ("2", "3?createOnly=true"):
            status, response = self.request("PUT", base + suffix, incoming, alice)
            self.assertEqual(status, 409)
            self.assertEqual(response["error"]["code"], "course_time_conflict")
            self.assertEqual(response["error"]["conflict"],
                             {"courseName": "역학", "day": 1, "startMinute": 570, "endMinute": 600})
        self.assertEqual(self.request("PUT", base + "2?createOnly=true", incoming, alice)[1]["error"]["code"],
                         "course_exists")
        self.assertEqual(self.request("GET", "/courses", token=alice)[1]["courses"][1], saved["course"])
        self.assertEqual(self.request("PUT", base + "3", incoming, bob)[0], 200)

    def test_concurrent_overlaps_only_save_one_course(self):
        token = self.new_user()
        base = "/courses/533094ed-9dcc-4893-963b-e4a60c06def"
        gate = threading.Barrier(2)

        def save(suffix):
            gate.wait(timeout=5)
            return self.request("PUT", base + suffix, {"name": suffix, "meetings": [
                {"day": 5, "startMinute": 1380, "endMinute": 1440},
            ]}, token)

        with ThreadPoolExecutor(max_workers=2) as pool:
            results = list(pool.map(save, ("1", "2")))
        self.assertEqual(sorted(status for status, _ in results), [200, 409])
        winner = next(body["course"] for status, body in results if status == 200)
        failure = next(body["error"] for status, body in results if status == 409)
        self.assertEqual(failure["code"], "course_time_conflict")
        self.assertEqual(failure["conflict"]["courseName"], winner["name"])
        self.assertEqual(self.request("GET", "/courses", token=token)[1]["courses"], [winner])

    def test_existing_overlapping_course_can_edit_metadata_and_remove_conflict(self):
        token = self.new_user()
        base = "/courses/533094ed-9dcc-4893-963b-e4a60c06def"
        meeting = {"day": 1, "startMinute": 540, "endMinute": 600, "place": "", "floor": None}
        first = {"name": "물리", "meetings": [meeting]}
        self.assertEqual(self.request("PUT", base + "1", first, token)[0], 200)
        course_id = (base + "2").split("/")[-1]
        legacy = {"id": course_id, "name": "실험", "professor": "", "meetings": [meeting]}
        with closing(sqlite3.connect(self.db_path)) as db, db:
            db.execute("INSERT INTO courses(user_id,course_id,course_json) SELECT id,?,? FROM users",
                       (course_id, json.dumps(legacy)))
        updated = {"name": "실험 II", "meetings": [{**meeting, "place": "421", "floor": 4}]}
        self.assertEqual(self.request("PUT", base + "2", updated, token)[0], 200)
        self.assertEqual(self.request("PUT", base + "2", {**updated, "meetings": [
            {**meeting, "startMinute": 530},
        ]}, token)[0], 409)
        self.assertEqual(self.request("PUT", base + "2", {**updated, "meetings": [{**meeting, "day": 2}]}, token)[0], 200)

    def test_course_validation_and_maximum_body(self):
        token = self.new_user()
        path = "/courses/533094ed-9dcc-4893-963b-e4a60c06def4"
        meeting = {"day": 1, "startMinute": 0, "endMinute": 60, "place": "강의실", "floor": -6}
        base = {"name": "기초", "meetings": [meeting]}
        self.assertEqual(self.request("PUT", path.upper().replace("/COURSES/", "/courses/"), base, token)[0], 404)
        self.assertEqual(self.request("PUT", path + "?createOnly=tru", base, token)[0], 400)
        invalid = [
            {"name": " "}, {"name": "가" * 81}, {"professor": "김" * 81}, {"user_id": 1},
            {"meetings": []}, {"meetings": [meeting] * 17}, {"meetings": [None]},
            {"meetings": [meeting, {**meeting, "startMinute": 59}]},
        ]
        for field, value in (("day", 0), ("day", 8), ("day", True), ("endMinute", 0), ("endMinute", 1441),
                             ("startMinute", -1), ("startMinute", 0.5), ("floor", 0), ("floor", 13),
                             ("floor", -7), ("floor", False), ("place", "가" * 121), ("place", [])):
            invalid.append({"meetings": [{**meeting, field: value}]})
        # Sixteen adjacent slots and the longest allowed fields, including escaped supplementary characters.
        largest = {"name": "🌱" * 80, "professor": "김" * 80,
                   "meetings": [{**meeting, "startMinute": i, "endMinute": i + 1, "place": "🌱" * 120}
                                for i in range(16)]}
        self.assertEqual(self.request("PUT", path, largest, token)[0], 200)
        for case in invalid:
            with self.subTest(invalid=case):
                self.assertEqual(self.request("PUT", path, {**base, **case}, token)[0], 400)
        self.assertEqual(self.request("GET", "/courses", token=token)[1]["courses"][0]["name"], largest["name"])

    def test_adds_course_table_to_existing_database(self):
        token = self.new_user()
        self.assertEqual(self.request("POST", "/favorites", {"elevatorId": "mock-elevator-2"}, token)[0], 201)
        self.stop_server()
        with closing(sqlite3.connect(self.db_path)) as db, db:
            db.execute("DROP TABLE courses")
        self.start_server()
        self.assertEqual(self.request("GET", "/courses", token=token), (200, {"courses": []}))
        self.assertEqual(self.request("GET", "/favorites", token=token)[1]["favorites"][0]["elevatorId"], "mock-elevator-2")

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

    def test_recovery_code_is_single_use_and_reset_preserves_account_data(self):
        status, signup = self.signup()
        self.assertEqual(status, 201)
        code = signup["recoveryCode"]
        self.assertRegex(code, r"^(?:[A-F0-9]{4}-){7}[A-F0-9]{4}$")
        with closing(sqlite3.connect(self.db_path)) as db:
            self.assertEqual(db.execute("SELECT code_hash FROM recovery_codes").fetchone()[0],
                             token_hash(code.replace("-", "")))
        first = self.login()[1]["accessToken"]
        second = self.login()[1]["accessToken"]
        self.request("POST", "/favorites", {"elevatorId": "mock-elevator-2"}, first)
        payload = {"username": "DEMO_USER", "recoveryCode": code.lower().replace("-", " "),
                   "newPassword": "updated-password"}
        for invalid in ({"username": "unknown"}, {"recoveryCode": "0" * 32}, {"recoveryCode": None}):
            status, body = self.request("POST", "/auth/password-reset", {**payload, **invalid})
            self.assertEqual((status, body["error"]["code"]), (400, "invalid_recovery_code"))
        self.assertEqual(self.request("POST", "/auth/password-reset", {**payload, "newPassword": "short"})[0], 400)
        with ThreadPoolExecutor(max_workers=2) as pool:
            attempts = [pool.submit(self.request, "POST", "/auth/password-reset", payload) for _ in range(2)]
            results = [attempt.result() for attempt in attempts]
        self.assertEqual(sorted(status for status, _ in results), [200, 400])
        next_code = next(body["recoveryCode"] for status, body in results if status == 200)
        self.assertNotEqual(next_code, code)
        for token in (first, second):
            self.assertEqual(self.request("GET", "/me", token=token)[0], 401)
        self.assertEqual(self.login()[0], 401)
        token = self.login(password=payload["newPassword"])[1]["accessToken"]
        self.assertEqual(self.request("GET", "/favorites", token=token)[1]["favorites"][0]["elevatorId"],
                         "mock-elevator-2")
        self.assertEqual(self.request("POST", "/auth/password-reset", {**payload, "recoveryCode": next_code})[0], 200)

    def test_existing_user_can_enroll_and_rotate_only_with_session_and_password(self):
        token = self.new_user()
        self.stop_server()
        with closing(sqlite3.connect(self.db_path)) as db, db:
            db.execute("DROP TABLE recovery_codes")
        self.start_server()
        path = "/auth/recovery-code"
        password = {"password": "example-test-only"}
        self.assertEqual(self.request("POST", path, password)[0], 401)
        self.assertEqual(self.request("POST", path, {"password": "wrong-password"}, token)[0], 403)
        status, first = self.request("POST", path, password, token)
        self.assertEqual(status, 200)
        status, second = self.request("POST", path, password, token)
        self.assertEqual(status, 200)
        reset = {"username": "demo_user", "newPassword": "after-legacy-reset", **first}
        self.assertEqual(self.request("POST", "/auth/password-reset", reset)[0], 400)
        self.assertEqual(self.request("POST", "/auth/password-reset", {**reset, **second})[0], 200)
        self.assertEqual(self.login(password=reset["newPassword"])[0], 200)


if __name__ == "__main__":
    unittest.main()
