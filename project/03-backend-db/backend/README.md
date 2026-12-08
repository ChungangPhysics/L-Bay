# L-Bay / CAU lift · 백엔드 시연판

중앙대 310관의 **모의 운행**과 앱 자체 계정, 계정별 호기 즐겨찾기 및 사용자가 입력한 시간표를 제공하는 JSON API입니다. 실제 MIRI 연결, 승강기 호출·제어, 학교 포털 로그인은 하지 않습니다. 모의 층·방향·문·적재율을 실측값으로 발표하지 않습니다.

## 실행

Python 3.10 이상과 기본 라이브러리만 필요합니다. 저장소 루트에서:

```bash
cd project/03-backend-db/backend
python3 server.py
```

Windows의 Python Launcher를 쓰면 `py -3 server.py`도 됩니다. 기본 주소는 `http://127.0.0.1:8000`, 저장 위치는 이 폴더의 `.data/lbay.sqlite3`입니다. 포트는 `--port`, DB 파일은 `--db`로 지정할 수 있습니다. 서버를 재시작해도 계정, 즐겨찾기, 시간표는 유지됩니다. 운행 시뮬레이션과 경과 시간은 다시 시작합니다.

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
| POST /auth/register | 없음 | `{username, password}` | 201 `{user:{id,username},recoveryCode}` |
| POST /auth/login | 없음 | `{username, password}` | 200 `{accessToken,tokenType,expiresIn,user}` |
| POST /auth/recovery-code | 필요 | `{password}` | 200 `{recoveryCode}` |
| POST /auth/password-reset | 없음 | `{username,recoveryCode,newPassword}` | 200 `{recoveryCode}` |
| GET /me | 필요 | 없음 | 200 `{user:{id,username}}` |
| POST /auth/logout | 필요 | 없음 | 204. 현재 토큰만 폐기 |
| GET /favorites | 필요 | 없음 | 200 `{favorites:[{elevatorId,label}]}` |
| POST /favorites | 필요 | `{elevatorId,label?}` | 201 `{elevatorId,label}` |
| PATCH /favorites/{elevatorId} | 필요 | `{label}` (null이면 이름 제거) | 200 `{elevatorId,label}` |
| DELETE /favorites/{elevatorId} | 필요 | 없음 | 204 |
| GET /courses | 필요 | 없음 | 200 `{courses:[{id,name,professor,meetings}]}` |
| PUT /courses/{id} | 필요 | `{name,professor?,meetings}` | 200 `{course:{id,name,professor,meetings}}` |
| DELETE /courses/{id} | 필요 | 없음 | 204. 이미 삭제한 과목에도 동일하게 응답 |

- 아이디는 영문·숫자·`_`·`.`·`-` 3–32자, 대소문자를 구분하지 않습니다. 비밀번호는 8–128자, 즐겨찾기 이름은 1–40자 또는 null입니다.
- 잘못된 JSON이나 필드는 400, 잘못된 로그인·만료·로그아웃 토큰은 401, 다른 계정의 즐겨찾기 또는 없는 항목은 404, 중복 아이디·즐겨찾기는 409입니다.
- 로그인 토큰은 24시간 유효합니다. 비밀번호는 무작위 salt와 scrypt 해시로, 토큰은 SHA-256 해시로 SQLite에 저장합니다. 운행 데이터 조회에 로그인은 필요하지 않습니다.
- 이 서버는 기본적으로 로컬에만 바인딩되는 수업 시연용입니다. 인터넷에 공개하지 마세요. 별도 배포 시 TLS, 요청 제한과 운영 서버 구성이 필요합니다.

### 비밀번호 찾기

가입 시 발급되는 일회용 복구 코드를 비밀번호 관리자 등 안전한 곳에 보관합니다. 서버는 무작위 128비트 코드의 SHA-256 해시만 저장합니다. 코드는 16진수 네 글자씩 여덟 묶음으로 표시하며, 입력 시 대소문자·공백·하이픈을 허용합니다.

기존 계정은 로그인 후 현재 비밀번호로 `POST /auth/recovery-code`를 호출해 처음 발급받을 수 있습니다. 재발급하면 이전 코드는 바로 만료됩니다. 계정에 유효한 복구 코드가 없고 비밀번호도 잊은 경우에는 본인을 확인할 수 없어 재설정할 수 없습니다.

비밀번호를 잊었을 때는 아이디, 보관한 코드, 새 비밀번호로 `POST /auth/password-reset`을 호출합니다. 성공하면 서버가 기존 코드를 소모하고 모든 기기의 로그인 세션을 종료합니다. 응답에 담긴 새 복구 코드를 보관한 뒤 새 비밀번호로 로그인합니다. 즐겨찾기와 시간표는 계정에 유지됩니다. 코드가 틀렸거나 이미 사용됐거나 해당 아이디가 없으면 동일한 400 `invalid_recovery_code`로 응답합니다.

### 시간표

앱에서 과목별로 소문자 하이픈 표기의 UUID를 생성합니다. 예를 들어 `PUT /api/v1/courses/533094ed-9dcc-4893-963b-e4a60c06def4`에 아래 본문을 보내면 로그인한 계정의 해당 과목을 저장하거나 교체합니다.

```json
{
  "name": "전자기학",
  "professor": "김교수",
  "meetings": [
    {"day": 1, "startMinute": 540, "endMinute": 615, "place": "310관 421호", "floor": 4},
    {"day": 3, "startMinute": 780, "endMinute": 855, "place": "온라인", "floor": null}
  ]
}
```

- 과목명은 공백을 다듬은 뒤 1~80자, 교수명은 최대 80자, 장소는 최대 120자입니다. 교수명과 장소를 생략하면 빈 문자열, 층을 생략하면 `null`로 반환합니다.
- 수업 시간은 과목당 1~16개입니다. 요일은 월요일 1부터 일요일 7까지, 시작·종료는 자정부터 센 정수 분입니다. 시작은 0~1439이고 종료는 시작 이후부터 1440까지입니다. 한 과목의 같은 요일에 두 시간이 겹치면 400이며, 종료와 다음 시작이 맞닿는 시간은 허용합니다.
- 새로 추가하거나 변경한 시간대가 같은 계정의 다른 과목과 겹치면 저장을 중단하고 HTTP 409 `course_time_conflict`를 반환합니다. `error.conflict` 객체에는 먼저 등록된 `courseName`, 요일 `day`, 실제로 겹치는 구간의 `startMinute`와 `endMinute`가 들어갑니다. 이미 등록된 시간표의 요일·시각을 그대로 두고 과목명이나 호수만 수정할 수 있습니다.
- 층은 310관의 B6~B1을 나타내는 -6~-1 또는 지상 1~12입니다. 장소만 입력하거나 층을 모를 때는 `null`을 사용합니다. 과목 PUT 본문의 최대 크기는 32 KiB입니다.
- 기기 시간표를 가져올 때는 `PUT /api/v1/courses/{id}?createOnly=true`를 사용합니다. 이미 해당 계정에 같은 ID가 있으면 409 `course_exists`로 응답합니다. 동시에 요청해도 먼저 저장된 내용이 유지됩니다.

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
