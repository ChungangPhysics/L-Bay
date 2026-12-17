"""310관 안내도 기반의 모의 운행. 실제 설비 조회 및 제어 없음."""

from bisect import bisect_right
from random import Random

FLOORS = tuple(range(-6, 0)) + tuple(range(1, 13))
INDEX = {floor: i for i, floor in enumerate(FLOORS)}
STOPS = {
    1: tuple(f for f in FLOORS if f <= 9),
    2: tuple(f for f in FLOORS if f <= 9),
    3: (-6, -5, -4, -3, 1, 3, 6, 9),
    4: (1, 4, 7, 10),
    5: tuple(f for f in FLOORS if f >= -3),
    6: (-3, -2, -1, 1, 3, 6, 9, 12),
    7: tuple(f for f in FLOORS if f >= -3),
    8: tuple(f for f in FLOORS if -3 <= f <= 9),
    9: (-3, -2, -1, 1, 3, 6, 9),
    10: (1, 5, 8, 11),
    11: (1, 2, 4, 6, 8),
    12: (1, 3, 5, 7, 9),
}
IDS = frozenset(f"mock-elevator-{n}" for n in STOPS)

# 실제 이용량이 아닌 시연용 승차 수요. 방향은 정차 후 출발 기준이다.
BUSY_UP = {-3, 1, 5}
BUSY_DOWN = {6, 7, 9}
LOAD_PER_RIDER = 5
# 시연 가정값. 탑승자 1명(75kg)이 정격하중의 5%를 차지한다.
RATED_LOAD_KG = 1500
MAX_RIDERS = 19  # 시연 중에도 탑승 여유 5%를 남긴다.
FIRST_RIDER_MS = 2100
RIDER_INTERVAL_MS = 400


def _stop_loads(number, stops):
    """호기별 세 번의 왕복을 미리 구성해 조회 순서와 무관하게 같은 운행을 재현한다."""
    rng = Random(number)
    visits = []
    for trip in (stops, stops[::-1]) * 3:
        busy = BUSY_UP if trip[0] < trip[-1] else BUSY_DOWN
        exits = [0] * len(trip)
        riding = 0
        # 종점은 반대 방향의 첫 정차로 처리한다. 기존 승객은 모두 내린다.
        for i, floor in enumerate(trip[:-1]):
            riding -= exits[i]
            # 혼잡층은 중간 규모의 승차가 흔하고 최대 12명(60%p), 일반층은 최대 3명.
            waiting = rng.randint(1, 4) + rng.randint(3, 8) if floor in busy else rng.randint(0, 3)
            boarding = min(waiting, MAX_RIDERS - riding)
            for _ in range(boarding):
                destination = rng.randint(i + 1, min(i + 5, len(trip) - 1))
                exits[destination] += 1
            visits.append((floor, riding, riding + boarding))
            riding += boarding

    for i, (floor, staying, departing) in enumerate(visits):
        arriving = visits[i - 1][2]  # 마지막 출발과 다음 왕복의 첫 도착도 연결한다.
        riders = list(range(arriving, staying, -1)) + list(range(staying, departing + 1))
        yield floor, [count * LOAD_PER_RIDER for count in riders]


class Cycle:
    def __init__(self, number, stops):
        self.number, self.stops = number, stops
        self.route, self.loads = zip(*_stop_loads(number, stops))
        self.starts = [0]
        self.dwell_ms = []
        for i, floor in enumerate(self.route):
            target = self.route[(i + 1) % len(self.route)]
            # 기본 6초에 네 명까지 승하차한다. 추가 인원만큼 문을 더 오래 연다.
            exchanges = len(self.loads[i]) - 1
            dwell = 6000 + max(0, exchanges - 4) * RIDER_INTERVAL_MS
            self.dwell_ms.append(dwell)
            self.starts.append(self.starts[-1] + dwell + 1200 * abs(INDEX[floor] - INDEX[target]))
        self.offset = self.starts[(number - 1) % len(stops)] + (number - 1) * 500

    def snapshot(self, elapsed_ms, now_ms):
        phase = (elapsed_ms + self.offset) % self.starts[-1]
        leg = bisect_right(self.starts, phase) - 1
        elapsed = phase - self.starts[leg]
        dwell = self.dwell_ms[leg]
        floor = self.route[leg]
        upcoming = [self.route[(leg + i) % len(self.route)] for i in range(1, min(3, len(self.route) - 1) + 1)]
        direction = "IDLE"
        if elapsed >= dwell:
            step = 1 if upcoming[0] > floor else -1
            direction = "UP" if step > 0 else "DOWN"
            floor = FLOORS[INDEX[floor] + step * ((elapsed - dwell) // 1200)]
        door = ("CLOSED" if elapsed < 1000 else "OPENING" if elapsed < 2000
                else "OPEN" if elapsed < dwell - 1500 else "CLOSING" if elapsed < dwell - 500 else "CLOSED")
        loads = self.loads[leg]
        exchanged = max(0, 1 + (elapsed - FIRST_RIDER_MS) // RIDER_INTERVAL_MS)
        load = loads[min(exchanged, len(loads) - 1)]
        return {
            "id": f"mock-elevator-{self.number}",
            "currentFloor": floor,
            "direction": direction,
            "doorStatus": door,
            "operationStatus": "NORMAL",
            "loadPercent": load,
            "loadKg": load * RATED_LOAD_KG // 100,
            "ratedLoadKg": RATED_LOAD_KG,
            "destinationFloors": upcoming,
            "servedFloors": list(self.stops),
            "observedAtMillis": now_ms,
        }


CYCLES = [Cycle(n, stops) for n, stops in STOPS.items()]


def snapshot(elapsed_ms, now_ms):
    return [cycle.snapshot(max(elapsed_ms, 0), now_ms) for cycle in CYCLES]
