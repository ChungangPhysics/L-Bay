<p align="center">
  <img src="project/04-app-frontend/app/src/main/res/drawable-nodpi/cau_lift_launcher_art.png" width="112" alt="CAU lift 앱 아이콘">
</p>
<h1 align="center">CAU lift</h1>
<p align="center"><strong>Team L-BAY</strong><br>
중앙대학교 310관 엘리베이터 경로 안내 Android 앱</p>
<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&amp;logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-4285F4?logo=jetpackcompose&amp;logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Material%203-6750A4" alt="Material 3">
  <img src="https://img.shields.io/badge/Python-3776AB?logo=python&amp;logoColor=white" alt="Python">
  <img src="https://img.shields.io/badge/SQLite-003B57?logo=sqlite&amp;logoColor=white" alt="SQLite">
</p>

## APK 다운로드

**[CAU lift v1.0.5 APK 다운로드](https://github.com/ChungangPhysics/L-Bay/releases/download/v1.0.5/CAU-lift-release.apk)** · Android 8.0 이상 · [저장소 내 동일 파일](apk/CAU-lift-release.apk?raw=true)

CAU lift는 중앙대학교 310관 도면에서 출발층과 목적층에 맞는 엘리베이터를 추천합니다. **APK 하나로 두 가지 모드**를 사용할 수 있습니다. 두 모드 모두 시뮬레이션 데이터를 사용하며 실제 승강기·MIRI·학교 포털에 연결하지 않습니다.

### 서버 없이 바로 체험하기

1. `CAU-lift-release.apk`를 설치하고 **CAU lift**를 엽니다. 첫 실행은 서버 연결 모드입니다. PC에 서버가 없으면 하단에 ‘서버 연결 실패’가 표시됩니다.
2. 홈 오른쪽 위 **⋮ → 서버 설정 → 오프라인 데모 → 저장**을 누릅니다. 하단에 **모의 데이터 · 오프라인 데모**가 표시됩니다.
3. 로그인 없이 **B6 → B2**를 선택하고 도면 아래 2번 호기 카드를 누르면 운행 정보를 볼 수 있습니다. 홈으로 돌아와 목적층을 **12층**으로 바꾸면 [환승 경로](docs/screenshots/v1.0.5/offline-transfer.png)가 표시됩니다. 환승층과 호기는 모의 운행 상태에 따라 달라집니다.

### 서버 연동 확인하기

[Python 서버 실행 및 연결 방법](#서버-연결)에 따라 PC와 연결한 뒤 **⋮ → 서버 설정 → 서버 연결 → 연결 테스트**를 누릅니다. **연결 성공 · 모의 운행 12대**와 홈 하단의 **모의 데이터 · 서버 연결됨**을 확인하세요. 오프라인에서 전환할 때는 **저장**을 누릅니다.

| 모드 | 운행 정보 | 계정·시간표·즐겨찾기 |
| --- | --- | --- |
| [서버 연결](#서버-연결) · 기본 | Python 시뮬레이터에서 수신 | 해당 서버의 SQLite에 저장 |
| [오프라인 데모](#오프라인-데모) | 기기에서 직접 생성 | 기기 내부에 암호화해 저장 |

[앱 화면](#앱-화면) · [시연 순서](#시연-순서) · [서버 IP 설정](#서버-ip-설정) · [테스트 결과](project/05-qa/README.md) · [Android 소스](project/04-app-frontend/) · [서버 소스](project/03-backend-db/backend/)

## 주요 기능

- **직행·환승 추천** · 출발층과 목적층에 정차하는 호기를 추천합니다. 직행 추천은 별표(★), 배경, 테두리로 강조합니다. 환승이 필요하면 탑승 순서와 환승층을 안내하며, 환승층에 도착했다고 확인하면 새 출발층을 적용하고 다음 호기를 다시 추천합니다.
- **층별 도면과 운행 정보** · 출발층·환승층·목적층 도면에서 호기 위치를 확인할 수 있습니다. 운행 카드를 누르면 현재층, 방향, 문 상태, 적재율과 모의 하중(kg), 엘리베이터 애니메이션 및 예정 정차층을 확인할 수 있습니다.
- **예정 정차층** · 오프라인 데모의 시뮬레이션은 호기별 정차 가능 층 중 3~5개(가능 층이 더 적으면 그 범위 내)를 무작위 선택해 왕복하며, 실제 왕복 순서의 모든 예정 정차층을 표시합니다. 정차 가능 층 정보와 예정 정차층은 구분합니다.
- **주간 시간표와 수업 경로** · 로그인한 사용자가 수업 시간·호수를 등록하고 요일별 첫 수업 출발층을 지정할 수 있습니다. 당일 오전 8시부터 마지막 수업 종료 전까지 수업 경로를 안내합니다. 이전 수업 종료 후 40분 이내의 연강은 이전 강의실 층을 출발층으로 제안하고, 40분을 초과하면 현재층을 직접 선택합니다. 홈에서 '수업 경로 적용'을 누르면 해당 경로로 추천합니다.
- **앱 계정과 즐겨찾기** · 시간표와 즐겨찾기는 로그인 후 이용합니다. 오프라인 데모의 계정별 시간표·즐겨찾기·메모는 기기 내부에 암호화해 저장하며 앱을 종료한 후에도 재로그인하면 유지됩니다. 회원가입 중 비밀번호 길이와 확인 비밀번호 일치 여부를 바로 검증합니다. 오프라인 계정은 서버 계정과 별개입니다.
- **앱 아이콘과 시작 화면** · 기존 1254×1254 원본 아이콘을 적응형 아이콘과 Android 12 이상 시작 화면에 사용합니다.
- **홈 더보기(⋮)** · 로그인·로그아웃을 이용할 수 있습니다. [서버 설정](project/04-app-frontend/README.md#서버-설정)을 열어 모드를 전환하거나 서버 주소를 변경하고 연결을 테스트할 수 있습니다.

[2026-12-16 변경 내역](docs/2026-12-16-APP-CHANGELOG.md)

## 앱 화면

v1.0.5 제출용 APK를 Android 에뮬레이터에서 실행했습니다. 첫 줄은 서버 연결 상태의 운행 화면입니다. 오프라인에서도 [환승 경로](docs/screenshots/v1.0.5/offline-transfer.png)와 [하중 정보](docs/screenshots/v1.0.5/offline-load.png)를 볼 수 있습니다.

| B6 → B2 직행 추천 | B6 → 12층 환승 안내 | 적재율과 모의 하중 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/v1.0.5/direct.png" width="235" alt="B6 → B2 직행 추천"> | <img src="docs/screenshots/v1.0.5/transfer.png" width="235" alt="B6 → 12층 환승 안내"> | <img src="docs/screenshots/v1.0.5/server-load.png" width="235" alt="적재율과 모의 하중"> |

| 서버 연결 테스트 | 서버 IP 직접 입력 | 오프라인 데모 선택 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/v1.0.5/server-settings.png" width="235" alt="서버 연결 테스트"> | <img src="docs/screenshots/v1.0.5/ip-probe.png" width="235" alt="서버 IP 직접 입력"> | <img src="docs/screenshots/v1.0.5/offline-settings.png" width="235" alt="오프라인 데모 선택"> |

[서버 연결이 끊겼을 때](docs/screenshots/v1.0.5/disconnected.png) · [오프라인 홈](docs/screenshots/v1.0.5/offline-home.png) · [전체 화면 목록](docs/screenshots/README.md)

<details>
<summary>이전 버전 화면 모음 · 일반용과 서버 시연용</summary>

### 일반용 · CAU lift (`release`)

출발층과 목적층을 고르면 추천 호기가 표시됩니다. 환승이 필요한 경우에는 환승층 도면에서 갈아탈 엘리베이터까지의 이동 경로를 확인할 수 있습니다.

| 홈 화면 | B6 → 12층 환승 안내 | 1층 환승 동선 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/release/home.webp" width="225" alt="홈 화면"> | <img src="docs/screenshots/release/transfer-route.webp" width="225" alt="B6 → 12층 환승 안내"> | <img src="docs/screenshots/release/transfer-map.webp" width="225" alt="1층 환승 동선"> |

<details>
<summary>일반용 화면 더 보기 (16장)</summary>

**층 선택과 직행 추천**

| 출발층 선택 | 호기별 운행 현황 | 2번 직행 추천 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/release/floor-selection.webp" width="225" alt="출발층 선택"> | <img src="docs/screenshots/release/elevator-status-list.webp" width="225" alt="호기별 운행 현황"> | <img src="docs/screenshots/release/direct-recommendation.webp" width="225" alt="2번 직행 추천"> |

**출발층·목적층 도면**

| 출발층 B6 | 목적층 2층 |
| :---: | :---: |
| <img src="docs/screenshots/release/departure-b6.webp" width="225" alt="출발층 B6"> | <img src="docs/screenshots/release/destination-2f.webp" width="225" alt="목적층 2층"> |

**환승 후 경로와 운행 상세**

| 환승 후 1층 → 12층 | 5번 엘리베이터 상세 | 적재율과 예정 정차층 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/release/after-transfer.webp" width="225" alt="환승 후 1층 → 12층"> | <img src="docs/screenshots/release/elevator-detail.webp" width="225" alt="5번 엘리베이터 상세"> | <img src="docs/screenshots/release/scheduled-stops.webp" width="225" alt="적재율과 예정 정차층"> |

**로그인과 회원가입**

| 로그인과 게스트 입장 | 회원가입 |
| :---: | :---: |
| <img src="docs/screenshots/release/login.webp" width="225" alt="로그인과 게스트 입장"> | <img src="docs/screenshots/release/registration.webp" width="225" alt="회원가입"> |

**시간표와 수업 관리**

| 주간 시간표 | 수업 수정과 첫 수업 출발층 | 수업 수정·삭제 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/release/timetable.webp" width="225" alt="주간 시간표"> | <img src="docs/screenshots/release/edit-course.webp" width="225" alt="수업 수정과 첫 수업 출발층"> | <img src="docs/screenshots/release/manage-course.webp" width="225" alt="수업 수정·삭제"> |

**즐겨찾기와 메모**

| 즐겨찾기 목록 | 메모 추가 | 메모 저장 결과 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/release/favorites.webp" width="225" alt="즐겨찾기 목록"> | <img src="docs/screenshots/release/add-memo.webp" width="225" alt="메모 추가"> | <img src="docs/screenshots/release/saved-memo.webp" width="225" alt="메모 저장 결과"> |

</details>

### 서버 시연용 · CAU lift 시연 (`serverDemo`)

이전 서버 시연용 앱은 Python 시연 서버에서 운행 정보를 받아 표시합니다. 계정별 시간표와 즐겨찾기는 서버의 SQLite 데이터베이스에 저장됩니다.

<details>
<summary>서버 시연용 화면 보기 (17장)</summary>

| 홈 화면 | 운행 현황 | 층 선택 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/server-demo/home.webp" width="225" alt="홈 화면"> | <img src="docs/screenshots/server-demo/elevator-status-list.webp" width="225" alt="운행 현황"> | <img src="docs/screenshots/server-demo/route-floor-selection.webp" width="225" alt="층 선택"> |

| 직행 추천 | 출발층 도면 | 목적층 도면 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/server-demo/direct-recommendation.webp" width="225" alt="직행 추천"> | <img src="docs/screenshots/server-demo/floor-plan-departure.webp" width="225" alt="출발층 도면"> | <img src="docs/screenshots/server-demo/floor-plan-destination.webp" width="225" alt="목적층 도면"> |

| 층별 호기 목록 | 문 열림 | 운행 상세 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/server-demo/floor-elevator-list.webp" width="225" alt="층별 호기 목록"> | <img src="docs/screenshots/server-demo/elevator-door-open.webp" width="225" alt="문 열림"> | <img src="docs/screenshots/server-demo/elevator-operation-details.webp" width="225" alt="운행 상세"> |

| 수업 등록 | 주간 시간표 | 수업 경로 추천 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/server-demo/course-registration.webp" width="225" alt="수업 등록"> | <img src="docs/screenshots/server-demo/timetable.webp" width="225" alt="주간 시간표"> | <img src="docs/screenshots/server-demo/class-route-recommendation.webp" width="225" alt="수업 경로 추천"> |

| 빈 시간표 | 다음 수업 |
| :---: | :---: |
| <img src="docs/screenshots/server-demo/timetable-empty.webp" width="225" alt="빈 시간표"> | <img src="docs/screenshots/server-demo/next-class.webp" width="225" alt="다음 수업"> |

| 로그인 | 회원가입 | 즐겨찾기 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/server-demo/login.webp" width="225" alt="로그인"> | <img src="docs/screenshots/server-demo/registration.webp" width="225" alt="회원가입"> | <img src="docs/screenshots/server-demo/favorites.webp" width="225" alt="즐겨찾기"> |

</details>

</details>

## 시스템 아키텍처 (최신 소스 기준)

```mermaid
flowchart LR
    UI["Android · Compose / Material 3"] --> VM["ViewModel / StateFlow"]
    VM --> Repo["Repository"]
    Repo -->|"오프라인 데모"| Local["기기 내부 암호화 계정 / 즐겨찾기 / 시간표"]
    Repo -->|"오프라인 데모"| Mock["앱 내부 모의 운행"]
    Repo -->|"서버 연결 · HTTP / JSON"| API["Python 시연 서버"]
    API --> Sim["310관 모의 운행"]
    API --> DB["SQLite · 계정 / 즐겨찾기 / 시간표"]
```

## 기술 스택

| 영역 | 사용 기술 |
| --- | --- |
| Android UI | Kotlin, Jetpack Compose, Material 3 |
| 앱 구조와 상태 관리 | MVVM, ViewModel, StateFlow, Repository |
| 시연 서버와 운행 시뮬레이션 | Python 3.10 이상, 표준 라이브러리 |
| 통신과 저장소 | HTTP/JSON, SQLite, 오프라인 계정별 기기 저장(Android Keystore) |

## 실행 및 설치 방법

### 서버 연결

1. Python 3.10 이상이 설치된 PC에서 저장소 루트를 열고 아래 명령을 실행합니다. Windows에서는 `python3` 대신 `py -3`을 사용할 수 있습니다. 추가 패키지는 필요 없습니다.

   ```sh
   cd project/03-backend-db/backend
   python3 server.py
   ```

2. 서버를 켜 둔 채 Android 에뮬레이터를 실행하거나 USB 디버깅이 허용된 기기를 연결합니다. Android SDK Platform-Tools의 `adb`를 사용할 수 있는 새 터미널에서 저장소 루트를 열고 실행합니다.

   ```sh
   adb devices
   adb reverse tcp:8000 tcp:8000
   adb install -r apk/CAU-lift-release.apk
   adb shell am start -W -n com.cau.lift/com.cau.lift.MainActivity
   ```

3. 앱 하단의 **모의 데이터 · 서버 연결됨**을 확인합니다. 이전에 설정을 바꿨다면 **⋮ → 서버 설정 → 서버 연결 → 기본값 복원 → 저장**을 누릅니다. 기본 주소 `http://127.0.0.1:8000`은 `adb reverse`로 PC의 서버에 연결됩니다. **연결 테스트**를 누르면 모의 운행 12대를 확인할 수 있습니다.

연결 실패 시 PC에서 `http://127.0.0.1:8000/api/v1/health`와 `adb reverse --list`를 확인하세요. 기기를 다시 연결했다면 포트 연결 명령을 다시 실행합니다. 앱은 연결 실패를 표시하며 관측 후 10초가 지나면 해당 추천을 숨깁니다. 연결이 복구되면 자동으로 갱신합니다. 서버는 실행한 터미널에서 Ctrl+C로 종료합니다. `adb reverse`는 그대로 두어도 됩니다. 포트 연결을 해제할 때만 `adb reverse --remove tcp:8000`을 실행하세요.

### 오프라인 데모

[제출용 APK](apk/CAU-lift-release.apk?raw=true)를 설치하고 **⋮ → 서버 설정 → 오프라인 데모 → 저장**을 누릅니다. 하단에 **모의 데이터 · 오프라인 데모**가 뜨면 PC와 네트워크 없이 사용할 수 있습니다. 마지막 선택은 앱을 다시 열어도 유지됩니다. 서버 연결이 끊겨도 모드는 자동으로 바뀌지 않습니다.

이전 일반용 앱의 기기 내 계정은 오프라인 데모에서 로그인하세요. 두 모드의 계정과 저장 데이터는 자동으로 동기화되지 않습니다. 서버 연결로 돌아갈 때는 **서버 연결**을 선택하고, 직접 입력한 주소라면 **연결 테스트**를 한 뒤 저장하세요.

### 서버 IP 설정

- **Android 에뮬레이터**에서는 PC에서 기본 서버를 실행하고 `10.0.2.2:8000`을 입력하면 `adb reverse` 없이 연결할 수 있습니다.
- **같은 내부망의 휴대폰**에서는 PC의 사설 IPv4를 확인합니다. 예를 들어 주소가 `192.168.0.5`라면 백엔드 폴더에서 `python3 server.py --host 192.168.0.5 --port 8000`을 실행하고 앱에는 `192.168.0.5:8000`을 입력합니다. PC 방화벽과 무선망에서 기기 간 통신이 허용돼야 합니다.
- 홈 **⋮ → 서버 설정 → 서버 연결**에서 주소를 입력하고 **연결 테스트 → 연결 성공 확인 → 저장**을 누릅니다. 내부망 접근 권한이 요청될 수 있습니다. IP만 입력하면 8000번 포트를 사용합니다. HTTPS 서버는 기본 주소만 입력하세요. `/api/v1`은 앱에서 붙입니다.
- HTTP에서는 비밀번호와 토큰도 평문으로 전송됩니다. 신뢰하는 내부망에서 테스트 계정만 사용하고 서버를 인터넷에 공개하지 마세요. 직접 입력한 HTTP 주소에서는 로그인 시 **HTTP 데모 로그인 → 이번만 허용**이 필요합니다.

### 시연 순서

1. 게스트로 **B6 → B2**를 선택하고 도면 아래에서 **★ 추천 2번** 카드를 누릅니다. 층·방향·문 상태와 함께 적재율 및 현재 하중을 확인하세요.
2. 홈으로 돌아와 목적층을 **12층**으로 바꿉니다. **환승층 도면 보기**로 갈아탈 위치를 확인하고 **다음 호기 추천**으로 남은 구간을 조회합니다. 환승층과 호기는 모의 운행 상태에 따라 달라질 수 있습니다.
3. 시간표와 즐겨찾기는 **⋮ → 로그인 → 회원가입**에서 테스트 계정을 만든 뒤 이용합니다. 시간표에서 첫 수업 출발층을 B6, 강의실을 1203호로 등록하고 해당 수업이 홈에 표시될 때 **수업 경로 적용**을 누르면 목적층은 12층입니다.

**하중 표시 기준** · 모의 정격하중은 1,500kg으로 가정합니다. 적재율이 15%일 때 현재 하중은 225kg입니다. 실제 설비의 정격이나 측정값으로 사용할 수 없습니다. 적재율만 보이면 이 저장소의 최신 `server.py`와 `simulator.py`로 서버를 다시 시작하세요.

[백엔드 실행·API·테스트](project/03-backend-db/backend/README.md) · [Android 빌드·테스트](project/04-app-frontend/README.md#apk-빌드)

<details>
<summary>추가 APK와 이전 버전 안내</summary>

별도 설치가 필요할 때만 [CAU lift 시연](apk/CAU-lift-server-demo.apk?raw=true)을 사용하세요. v1.0.5부터 두 APK는 같은 화면과 모드를 제공하며, 앱 ID(`com.cau.lift` / `com.cau.lift.demo`)가 달라 함께 설치할 수 있습니다. 각 앱의 기기 내 데이터와 설정은 별개입니다. `CAU-lift-v1.0.apk`는 이전 디버그 빌드입니다.

</details>

## 저장소 구조

| 경로 | 내용 |
| --- | --- |
| [apk/](apk/) | 제출용·병행 설치용 APK와 이전 디버그 빌드 |
| [docs/](docs/) | 프로젝트 기획 배경, 변경 내역과 [빌드별 스크린샷](docs/screenshots/README.md) |
| [project/01-planning/](project/01-planning/) | 프로젝트 기획 |
| [project/02-uiux/](project/02-uiux/) | 화면 설계와 UI/UX |
| [project/03-backend-db/](project/03-backend-db/) | Python 시연 서버와 데이터베이스 |
| [project/04-app-frontend/](project/04-app-frontend/) | Android 앱과 테스트 |
| [project/05-qa/](project/05-qa/) | 품질 검증 |
| [project/06-presentation/](project/06-presentation/) | 발표 자료 |

## 팀원 역할

저장소 Git 이력에 기록된 기여를 기준으로 정리했습니다.

| Git 작성자 | 주요 기여 |
| --- | --- |
| ChungangPhysics | 프로젝트 기획 및 구조 정리, 310관 도면과 직행·환승 추천, 시간표 및 계정 복구 |
| cjcj62532 | Android 앱 초기 구성, 도면 기반 UI, 운행 조회·계정·즐겨찾기 API 연동 |
| YSG110170 | 주요 앱 화면의 가독성과 디자인 개선, 앱 아이콘 적용 |
| anaconda | 310관 모의 운행과 계정·즐겨찾기 백엔드 구현 |

[프로젝트 기획 배경](docs/project-background.md) · [단계별 작업 문서](project/README.md)
