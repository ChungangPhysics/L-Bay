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


def _stop_loads(number, count):
    """각 정차 지점의 도착 시점, 하차 후, 승차 후 모의 적재율을 계산한다."""
    # 호기별로 고정된 승차 계획을 사용해 조회 순서나 주기에 영향을 받지 않는다.
    rng = Random(number)
    boarding = [0] * count
    alighting = [0] * count
    staying = [0] * count
    # 시연용 가정: 한 명당 5%p, 두 정거장 가는 승객 0~1명과 다섯 정거장 가는 승객 0~2명.
    for stops, max_group in ((2, 1), (5, 2)):
        for i in range(count):
            load = 5 * rng.randint(0, max_group)
            boarding[i] += load
            alighting[(i + stops) % count] += load
            for step in range(1, stops):
                staying[(i + step) % count] += load
    return [(stay + off, stay, stay + on) for stay, off, on in zip(staying, alighting, boarding)]


class Cycle:
    def __init__(self, number, stops):
        self.number, self.stops = number, stops
        self.route = stops + stops[-2:0:-1]
        self.loads = _stop_loads(number, len(self.route))
        self.starts = [0]
        for i, floor in enumerate(self.route):
            target = self.route[(i + 1) % len(self.route)]
            self.starts.append(self.starts[-1] + 6000 + 1200 * abs(INDEX[floor] - INDEX[target]))
        self.offset = self.starts[(number - 1) % len(stops)] + (number - 1) * 500

    def snapshot(self, elapsed_ms, now_ms):
        phase = (elapsed_ms + self.offset) % self.starts[-1]
        leg = bisect_right(self.starts, phase) - 1
        elapsed = phase - self.starts[leg]
        floor = self.route[leg]
        upcoming = [self.route[(leg + i) % len(self.route)] for i in range(1, min(3, len(self.route) - 1) + 1)]
        direction = "IDLE"
        if elapsed >= 6000:
            step = 1 if upcoming[0] > floor else -1
            direction = "UP" if step > 0 else "DOWN"
            floor = FLOORS[INDEX[floor] + step * ((elapsed - 6000) // 1200)]
        door = ("CLOSED" if elapsed < 1000 else "OPENING" if elapsed < 2000
                else "OPEN" if elapsed < 4500 else "CLOSING" if elapsed < 5500 else "CLOSED")
        # 문이 열린 구간(2~4.5초)에 1초 간격 조회로도 하차와 승차를 각각 볼 수 있게 한다.
        arriving, remaining, departing = self.loads[leg]
        load = arriving if elapsed < 2100 else remaining if elapsed < 3300 else departing
        return {
            "id": f"mock-elevator-{self.number}",
            "currentFloor": floor,
            "direction": direction,
            "doorStatus": door,
            "operationStatus": "NORMAL",
            "loadPercent": load,
            "destinationFloors": upcoming,
            "servedFloors": list(self.stops),
            "observedAtMillis": now_ms,
        }


CYCLES = [Cycle(n, stops) for n, stops in STOPS.items()]


def snapshot(elapsed_ms, now_ms):
    return [cycle.snapshot(max(elapsed_ms, 0), now_ms) for cycle in CYCLES]
