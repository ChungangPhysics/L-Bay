# L-Bay / CAU lift · 백엔드 시연판

중앙대 310관의 **모의 운행**과 앱 자체 계정, 계정별 호기 즐겨찾기를 제공하는 JSON API입니다. 실제 MIRI 연결, 승강기 호출·제어, 학교 포털 로그인은 하지 않습니다. 모의 층·방향·문·적재율을 실측값으로 발표하지 않습니다.

## 실행

Python 3.10 이상과 기본 라이브러리만 필요합니다. 저장소 루트에서:

```bash
cd project/03-backend-db/backend
python3 server.py
```

Windows의 Python Launcher를 쓰면 `py -3 server.py`도 됩니다. 기본 주소는 `http://127.0.0.1:8000`, 저장 위치는 이 폴더의 `.data/lbay.sqlite3`입니다. 포트는 `--port`, DB 파일은 `--db`로 지정할 수 있습니다. 서버를 재시작해도 계정과 즐겨찾기는 유지됩니다. 운행 시뮬레이션과 경과 시간은 다시 시작합니다.

다른 터미널에서:

```bash
curl http://127.0.0.1:8000/api/v1/health
curl http://127.0.0.1:8000/api/v1/elevators
python3 -m unittest -v
```

Windows PowerShell에서는 `curl.exe`를 사용할 수 있습니다. 시연 계정에는 학교 또는 실제 서비스에서 쓰는 비밀번호를 사용하지 마세요.

## API 계약

모든 경로는 `/api/v1`로 시작합니다. 요청 본문은 `Content-Type: application/json`, 계정이 필요한 요청은 `Authorization: Bearer <accessToken>`을 사용합니다. 오류 형식은 `{"error":{"code":"…","message":"…"}}`입니다. 204에는 본문이 없습니다.

| 요청 | 인증 | 요청 본문 | 성공 응답 |
| --- | --- | --- | --- |
| GET /health | 없음 | 없음 | 200 `{status, mode}` |
| GET /elevators | 없음 | 없음 | 200 `{buildingId, source, simulated, elevators}` |
| POST /auth/register | 없음 | `{username, password}` | 201 `{user:{id,username}}` |
| POST /auth/login | 없음 | `{username, password}` | 200 `{accessToken,tokenType,expiresIn,user}` |
| GET /me | 필요 | 없음 | 200 `{user:{id,username}}` |
| POST /auth/logout | 필요 | 없음 | 204. 현재 토큰만 폐기 |
| GET /favorites | 필요 | 없음 | 200 `{favorites:[{elevatorId,label}]}` |
| POST /favorites | 필요 | `{elevatorId,label?}` | 201 `{elevatorId,label}` |
| PATCH /favorites/{elevatorId} | 필요 | `{label}` (null이면 이름 제거) | 200 `{elevatorId,label}` |
| DELETE /favorites/{elevatorId} | 필요 | 없음 | 204 |

- 아이디는 영문·숫자·`_`·`.`·`-` 3–32자, 대소문자를 구분하지 않습니다. 비밀번호는 8–128자, 즐겨찾기 이름은 1–40자 또는 null입니다.
- 잘못된 JSON이나 필드는 400, 잘못된 로그인·만료·로그아웃 토큰은 401, 다른 계정의 즐겨찾기 또는 없는 항목은 404, 중복 아이디·즐겨찾기는 409입니다.
- 로그인 토큰은 24시간 유효합니다. 비밀번호는 무작위 salt와 scrypt 해시로, 토큰은 SHA-256 해시로 SQLite에 저장합니다. 운행 데이터 조회에 로그인은 필요하지 않습니다.
- 이 서버는 기본적으로 로컬에만 바인딩되는 수업 시연용입니다. 인터넷에 공개하지 마세요. 별도 배포 시 TLS, 요청 제한과 운영 서버 구성이 필요합니다. 비밀번호 초기화와 학교 SSO는 구현하지 않았습니다.

## Android 연결

프론트 PR #2의 Kotlin `Elevator`와 동일한 필드명·열거형을 사용합니다. 아래는 설명용 응답의 일부입니다.

```json
{
  "buildingId": "cau-310",
  "source": "simulation",
  "simulated": true,
  "elevators": [{
    "id": "mock-elevator-3",
    "currentFloor": -3,
    "direction": "IDLE",
    "doorStatus": "OPEN",
    "operationStatus": "NORMAL",
    "loadPercent": 24,
    "destinationFloors": [1, 3, 6],
    "servedFloors": [-6, -5, -4, -3, 1, 3, 6, 9],
    "observedAtMillis": 1795654500000
  }]
}
```

1. Android Studio 에뮬레이터에서 호스트 서버를 조회할 때 기본 주소는 `http://10.0.2.2:8000`입니다. 같은 컴퓨터에 USB 연결한 기기에서 테스트할 때는 `adb reverse tcp:8000 tcp:8000` 뒤 기기에서 `http://127.0.0.1:8000`을 사용합니다. Android의 INTERNET 권한을 추가하고, HTTP 허용은 개발용 빌드에만 적용하세요.
2. 기존 `MockElevatorRepository` 옆에 HTTP 데이터 소스를 추가하고 `GET /api/v1/elevators`의 `elevators` 배열을 변환합니다. 첫 값은 비어 있는 목록으로 두고, 이후 1초 정도 간격으로 IO에서 조회하세요. 실패 시 마지막 수신 값의 `observedAtMillis`를 갱신하지 않습니다. 앱의 10초 신선도 검사와 연결 실패 표시를 유지합니다.
3. `mock-elevator-<도면번호>`는 프론트와 연결하기 위한 ID입니다. 국가승강기번호가 아닙니다. A·B(1·7번)는 도면 관측에는 포함되지만 기존 추천 제외 규칙을 유지합니다. 정차층을 모르는 13번에는 운행 상태를 만들지 않았습니다. 4번의 7층 정차는 도면 메모 기반이며 현장 확인이 필요합니다. 0층은 없습니다.
4. 회원가입 후 로그인하고, 발급받은 토큰으로 즐겨찾기를 처리하세요. 토큰은 로그에 남기지 말고 로그아웃/401 시 제거하세요.
5. 여기서는 서버만 추가했습니다. Android 화면 및 기존 Mock 저장소의 기본 설정은 바꾸지 않았습니다. 연동 후에도 화면에 ‘모의 데이터’를 표시하세요.

## 시연 순서

`health` → `elevators` 연속 조회로 현재층·방향·문 변화 확인 → 회원가입 → 로그인 → 2번 호기 즐겨찾기 등록 → 이름 편집 → 새로고침해 목록 유지 확인 → 삭제 → 로그아웃 후 이전 토큰이 401인지 확인.

정차층과 운행 주기는 프론트 PR #2의 도면 데이터와 기존 모의 운행을 기준으로 맞췄습니다. B6→B3→12층의 2번·5번 환승은 앱 추천 시연 후보이며 실제 복도 접근성이나 이동 시간이 검증된 것은 아닙니다.
