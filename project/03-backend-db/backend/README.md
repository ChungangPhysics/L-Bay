# L-Bay / CAU lift · 백엔드 시연판

Python 서버가 중앙대학교 310관 도면과 정차층 목록을 바탕으로 **모의 운행 데이터**를 생성합니다. SQLite에는 앱 계정, 계정별 시간표, 즐겨찾기와 메모를 저장합니다. 실제 승강기·MIRI·학교 포털에는 연결하지 않습니다.

## 인증 요청 제한

회원가입, 로그인, 비밀번호 재설정, 복구 코드 발급 요청을 합산합니다. 최근 60초 동안 접속 IP당 20건, 서버 프로세스 전체 120건까지 허용하며 초과 시 HTTP 429와 `Retry-After: 60`을 반환합니다. 로그아웃과 운행 조회는 이 제한에 포함되지 않습니다. USB 연결이나 프록시에서 같은 IP를 공유하면 한도도 공유합니다. 서버 재시작 시 기록은 초기화됩니다.

## 실행

Python 3.10 이상과 표준 라이브러리만 필요합니다. 저장소 루트에서 터미널 두 개를 엽니다. Windows에서 Python Launcher를 사용한다면 아래 명령의 `python3`를 `py -3`으로 바꾸세요.

**첫 번째 터미널**에서 서버를 실행하고 시연이 끝날 때까지 켜 둡니다.

```sh
cd project/03-backend-db/backend
python3 server.py
```

기본 주소는 `http://127.0.0.1:8000`입니다. 기본 DB는 서버 폴더의 `.data/lbay.sqlite3`입니다. 시연 데이터를 분리하려면 `python3 server.py --db .data/demo.sqlite3`로 시작하세요. 같은 DB로 다시 실행하면 저장한 계정과 시간표, 즐겨찾기는 유지되고 모의 운행은 처음부터 시작합니다.

**두 번째 터미널**에서 서버 응답을 확인합니다. Windows PowerShell에서는 `curl.exe`를 사용하세요.

```sh
curl http://127.0.0.1:8000/api/v1/health
curl http://127.0.0.1:8000/api/v1/elevators
```

- `/health`에서 `status=ok`, `mode=simulation`을 확인합니다.
- `/elevators`에서 `simulated=true`와 12대의 운행 정보를 확인합니다. 다시 조회하면 `observedAtMillis`가 증가합니다. 정차 중에는 층이 그대로여도 문 상태와 적재율이 바뀔 수 있습니다.

## Android 연결

[제출용 CAU lift v1.0.5](../../../apk/CAU-lift-release.apk?raw=true)의 기본 모드는 **서버 연결**입니다. [설치·실행 안내](../../../README.md#실행-및-설치-방법)에서 같은 APK로 전환 가능한 오프라인 데모와 병행 설치용 앱도 확인할 수 있습니다.

1. Android 8.0(API 26) 이상 에뮬레이터를 실행하거나 USB 디버깅을 허용한 기기를 연결합니다. 두 번째 터미널에서 Android SDK Platform-Tools의 `adb`를 사용합니다. 기기가 여러 대라면 이후 명령에 `adb -s <일련번호>`를 사용하세요.

   ```sh
   adb devices
   adb reverse tcp:8000 tcp:8000
   ```

2. 저장소 루트에서 제출용 앱을 설치하고 실행합니다.

   ```sh
   adb install -r apk/CAU-lift-release.apk
   adb shell am start -W -n com.cau.lift/com.cau.lift.MainActivity
   ```

   개발용 디버그 앱으로 연결할 경우에는 JDK 25와 Android SDK 37을 준비하고 저장소 루트에서 다음 명령으로 빌드해 설치합니다. Windows에서는 `sh gradlew` 대신 `.\gradlew.bat`을 사용하세요.

   ```sh
   cd project/04-app-frontend
   sh gradlew :app:assembleDebug
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

3. **CAU lift**에서 하단의 **모의 데이터 · 서버 연결됨**과 운행 정보 갱신을 확인합니다. [기본 접속 주소](../../04-app-frontend/app/src/main/java/com/cau/lift/data/repository/BackendConfig.kt)는 `http://127.0.0.1:8000`입니다. 에뮬레이터와 USB 기기 모두 `adb reverse`로 이 주소를 컴퓨터의 서버에 연결할 수 있습니다.

[홈 ⋮ → 서버 설정](../../04-app-frontend/README.md#서버-설정)을 열고 **연결 테스트**를 누르면 로그인 없이 `GET /api/v1/elevators`로 모의 운행 정보를 확인합니다.

- **Android 에뮬레이터**에서는 `10.0.2.2:8000`으로 컴퓨터의 시연 서버에 직접 연결할 수 있습니다. Android 17 이상에서 내부망 접속 시 주변 기기 권한을 요청할 수 있습니다.
- **같은 내부망의 휴대폰**과 연결하려면 PC의 사설 IPv4 주소를 지정합니다. 예를 들어 서버 폴더에서 `python3 server.py --host 192.168.0.5 --port 8000`으로 시작했다면 앱에서 `192.168.0.5:8000`을 입력하고 **연결 테스트 → 저장**을 누릅니다. 예시 주소는 PC의 실제 주소로 교체하세요. 이때 상태 확인에도 해당 IP를 사용합니다.
- `--host`는 `127.0.0.1`과 사설 IPv4(`10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`)만 허용합니다. 기본값은 루프백입니다. HTTP는 비밀번호와 토큰까지 평문으로 전송하므로 신뢰하는 환경에서 테스트 계정만 사용하세요.

연결이 실패하면 `/health`와 `adb reverse --list`를 확인하고 기기를 다시 연결한 경우 포트 연결 명령을 다시 실행합니다. 서버를 `--port 8001`로 실행했다면 `adb reverse tcp:8000 tcp:8001`을 사용합니다. 서버는 실행한 터미널에서 Ctrl+C로 종료합니다. `adb reverse`는 그대로 두어도 됩니다. 포트 연결을 해제할 때만 `adb reverse --remove tcp:8000`을 실행하세요.

## 시연 순서

1. 게스트로 현재층 **B6**를 선택하고 **호기 목록 → 2번 엘리베이터**에서 현재층, 방향, 문 상태와 적재율 및 하중 변화를 봅니다.
2. 목적층을 **B2**로 설정해 **2번 직행** 추천을 확인합니다.
3. 목적층을 **12층**으로 변경하면 환승 경로가 표시됩니다. **환승층 도면 보기**에서 갈아탈 위치를 확인하세요. 환승층과 호기는 모의 운행 상태에 따라 달라집니다.
4. 테스트 계정으로 로그인한 뒤 다음 수업의 강의실을 **1203호**로, 해당 요일의 첫 수업 출발층을 **B6**로 등록합니다. 당일 첫 수업 안내에서 **수업 경로 적용**을 누르면 B6 → 12층으로 설정됩니다. 시간표와 즐겨찾기는 로그인 후 사용할 수 있습니다.

## 모의 운행 규칙

[simulator.py](simulator.py)는 호기별 정차층을 따라 왕복 운행을 재현합니다. 아래 수치는 시연용 가정입니다. 혼잡층은 **정차 후 출발 방향**으로 구분합니다.

| 출발 방향 | 승차 수요가 높은 층 | 한 번 정차할 때 승차로 늘어나는 적재율 |
| --- | --- | --- |
| 상승 | B3, 1층, 5층 | 최대 60%p |
| 하강 | 6층, 7층, 9층 | 최대 60%p |
| 그 외 층·방향 조합 | 일반 수요 | 최대 15%p |

- **하중**은 모의 정격하중 `ratedLoadKg` 1,500kg을 기준으로 계산합니다. `loadKg = ratedLoadKg × loadPercent ÷ 100`으로 한 명당 75kg에 해당합니다. 실제 승강기의 사양이나 센서 측정값으로 사용할 수 없습니다.
- 문이 완전히 열리면 먼저 내리고 그다음 탑니다. 0.4초마다 한 명씩, 1명당 5%p를 반영합니다. 전체 적재율 상한은 95%입니다.
- 60%p는 하차 후부터 승차가 끝날 때까지의 **누적 증가폭 상한**입니다. 예를 들어 45%로 도착해 2명이 내리면 35%가 되고, 11명이 타면 90%로 출발합니다.
- 기본 정차 시간은 6초입니다. 내리고 타는 인원이 합계 4명을 넘으면 초과 인원당 0.4초씩 문을 더 오래 엽니다. 이동 중에는 문이 닫히고 적재율이 유지됩니다.
- 호기별로 세 번의 왕복에 서로 다른 승하차 계획을 적용한 뒤 반복합니다. 같은 시점의 값은 조회 횟수와 무관합니다.

## 검증

저장소 루트에서 아래 명령을 실행합니다. 테스트가 임시 DB와 서버를 직접 준비하므로 시연 서버를 먼저 켤 필요가 없습니다.

```sh
cd project/03-backend-db/backend
python3 -B -m unittest -v
```

v1.0.5의 [백엔드 테스트](test_backend.py) **25개가 통과했습니다**. 승하차 순서, 적재율과 kg 환산, 서버 주소 제한, 계정·즐겨찾기·시간표 저장, 시간 중복 및 동시 요청 처리를 확인했습니다.

API 37 에뮬레이터에서 제출용 APK를 실행해 USB 포트 연결과 `10.0.2.2:8000` 직접 입력, B6 → B2 직행과 B6 → 12층 환승, 모의 하중 표시를 확인했습니다. 연결이 끊기면 실패 상태가 표시되고 마지막 관측이 10초를 넘으면 홈의 추천이 사라집니다. 다시 연결하면 최신 관측으로 추천이 복구됩니다.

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
- 로그인 토큰은 24시간 유효합니다. 클라이언트에서 토큰을 로그에 남기지 마세요. 로그아웃하거나 인증 실패(401) 응답을 받으면 저장한 토큰을 삭제하세요. 비밀번호는 무작위 salt와 scrypt 해시로, 토큰은 SHA-256 해시로 SQLite에 저장합니다. 운행 데이터 조회에 로그인은 필요하지 않습니다.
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

- 과목명은 공백을 다듬은 뒤 1–80자, 교수명은 최대 80자, 장소는 최대 120자입니다. 교수명과 장소를 생략하면 빈 문자열, 층을 생략하면 `null`로 반환합니다.
- 수업 시간은 과목당 1–16개입니다. 요일은 월요일 1부터 일요일 7까지, 시작·종료는 자정부터 센 정수 분입니다. 시작은 0–1439이고 종료는 시작 이후부터 1440까지입니다. 한 과목의 같은 요일에 두 시간이 겹치면 400이며, 종료와 다음 시작이 맞닿는 시간은 허용합니다.
- 새로 추가하거나 변경한 시간대가 같은 계정의 다른 과목과 겹치면 저장을 중단하고 HTTP 409 `course_time_conflict`를 반환합니다. `error.conflict` 객체에는 먼저 등록된 `courseName`, 요일 `day`, 실제로 겹치는 구간의 `startMinute`와 `endMinute`가 들어갑니다. 이미 등록된 시간표의 요일·시각을 그대로 두고 과목명이나 호수만 수정할 수 있습니다.
- 층은 310관의 B6–B1을 나타내는 `-6`부터 `-1`까지 또는 지상 1–12입니다. 장소만 입력하거나 층을 모를 때는 `null`을 사용합니다. 과목 PUT 본문의 최대 크기는 32 KiB입니다.
- 기기 시간표를 가져올 때는 `PUT /api/v1/courses/{id}?createOnly=true`를 사용합니다. 이미 해당 계정에 같은 ID가 있으면 409 `course_exists`로 응답합니다. 동시에 요청해도 먼저 저장된 내용이 유지됩니다.

### 운행 정보 응답 예시

`GET /api/v1/elevators` 응답 중 2번 호기만 표시한 예입니다. `mock-elevator-<도면번호>`는 앱에서 사용하는 모의 호기 ID입니다.

```json
{
  "buildingId": "cau-310",
  "source": "simulation",
  "simulated": true,
  "elevators": [{
    "id": "mock-elevator-2",
    "currentFloor": 1,
    "direction": "IDLE",
    "doorStatus": "OPEN",
    "operationStatus": "NORMAL",
    "loadPercent": 70,
    "loadKg": 1050,
    "ratedLoadKg": 1500,
    "destinationFloors": [2, 3, 4],
    "servedFloors": [-6, -5, -4, -3, -2, -1, 1, 2, 3, 4, 5, 6, 7, 8, 9],
    "observedAtMillis": 1795654500000
  }]
}
```

앱은 A·B(1·7번)를 추천에서 제외합니다. 정차층이 확인되지 않은 13번의 운행 정보는 생성하지 않습니다. 0층은 없으며 4번의 7층 정차는 도면 메모에 근거합니다. 실제 정차층과 환승 동선은 현장 확인이 필요합니다.
