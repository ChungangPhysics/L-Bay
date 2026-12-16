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

Android 8.0 이상에서 바로 실행하려면 **일반용**을 설치하세요. 별도 서버가 필요 없습니다. 두 앱 모두 **시뮬레이션 데이터**를 사용하며 실제 승강기에는 연결하지 않습니다.

| 용도 | APK 다운로드 | 앱 이름 | 운행 정보와 계정 |
| --- | --- | --- | --- |
| **일반 실행·평가용** | [CAU-lift-release.apk](apk/CAU-lift-release.apk?raw=true) | CAU lift | 앱 내부 모의 운행 · 기기에 계정별 데이터 저장 |
| **서버 연동 시연용** | [CAU-lift-server-demo.apk](apk/CAU-lift-server-demo.apk?raw=true) | CAU lift 시연 | Python 서버 모의 운행 · SQLite에 계정별 데이터 저장 |

[일반용 실행 방법](#일반용) · [서버 시연용 연결 방법](#서버-시연용) · [앱 화면](#앱-화면) · [GitHub Releases](https://github.com/ChungangPhysics/L-Bay/releases/latest)

`apk/CAU-lift-v1.0.apk`는 이전 디버그 빌드입니다.

## 프로젝트 소개

CAU lift는 중앙대학교 310관에서 출발층과 목적층에 맞는 엘리베이터를 찾는 Android 앱입니다. B6~12층 도면에서 호기 위치를 확인하고, 다음 수업의 강의실 층을 목적층으로 설정할 수 있습니다.

## 주요 기능

- **직행·환승 추천** · 출발층과 목적층에 정차하는 호기를 추천합니다. 직행 추천은 별표(★), 배경, 테두리로 강조합니다. 환승이 필요하면 탑승 순서와 환승층을 안내하며, 환승층에 도착했다고 확인하면 새 출발층을 적용하고 다음 호기를 다시 추천합니다.
- **층별 도면과 운행 정보** · 출발층·환승층·목적층 도면에서 호기 위치를 확인할 수 있습니다. 운행 카드를 누르면 현재층, 방향, 문 상태, 적재율, 엘리베이터 애니메이션 및 예정 정차층을 확인할 수 있습니다.
- **예정 정차층** · 일반용의 앱 내부 시뮬레이션은 호기별 정차 가능 층 중 3~5개(가능 층이 더 적으면 그 범위 내)를 무작위 선택해 왕복하며, 실제 왕복 순서의 모든 예정 정차층을 표시합니다. 정차 가능 층 정보와 예정 정차층은 구분합니다.
- **주간 시간표와 수업 경로** · 로그인한 사용자가 수업 시간·호수를 등록하고 요일별 첫 수업 출발층을 지정할 수 있습니다. 당일 오전 8시부터 마지막 수업 종료 전까지 수업 경로를 안내합니다. 이전 수업 종료 후 40분 이내의 연강은 이전 강의실 층을 출발층으로 제안하고, 40분을 초과하면 현재층을 직접 선택합니다. 홈에서 '수업 경로 적용'을 누르면 해당 경로로 추천합니다.
- **앱 계정과 즐겨찾기** · 시간표와 즐겨찾기는 로그인 후 이용합니다. 일반용 앱의 계정별 시간표·즐겨찾기·메모는 기기 내부에 암호화해 저장하며 앱을 종료한 후에도 재로그인하면 유지됩니다. 회원가입 중 비밀번호 길이와 확인 비밀번호 일치 여부를 바로 검증합니다. 일반용 계정은 서버 계정과 별개입니다.
- **앱 아이콘과 시작 화면** · 기존 1254×1254 원본 아이콘을 적응형 아이콘과 Android 12 이상 시작 화면에 사용합니다.
- **홈 더보기(⋮)** · 로그인·로그아웃을 이용할 수 있습니다. 서버 시연용 앱과 디버그 빌드에서는 [서버 설정](project/04-app-frontend/README.md#서버-설정)을 열어 시연 서버 주소를 변경하고 연결을 테스트할 수 있습니다.

[2026-12-16 변경 내역](docs/2026-12-16-APP-CHANGELOG.md)

## 앱 화면

### 일반용 · CAU lift (`release`)

[CAU-lift-release.apk](apk/CAU-lift-release.apk) · 2026년 12월 17일 촬영 · 총 19장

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

[CAU-lift-server-demo.apk](apk/CAU-lift-server-demo.apk)는 Python 시연 서버에서 운행 정보를 받아 표시합니다. 계정별 시간표와 즐겨찾기는 서버의 SQLite 데이터베이스에 저장됩니다.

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

## 시스템 아키텍처 (최신 소스 기준)

```mermaid
flowchart LR
    UI["Android · Compose / Material 3"] --> VM["ViewModel / StateFlow"]
    VM --> Repo["Repository"]
    Repo -->|"일반용"| Local["기기 내부 암호화 계정 / 즐겨찾기 / 시간표"]
    Repo -->|"일반용"| Mock["앱 내부 모의 운행"]
    Repo -->|"서버 시연용 · HTTP / JSON"| API["Python 시연 서버"]
    API --> Sim["310관 모의 운행"]
    API --> DB["SQLite · 계정 / 즐겨찾기 / 시간표"]
```

## 기술 스택

| 영역 | 사용 기술 |
| --- | --- |
| Android UI | Kotlin, Jetpack Compose, Material 3 |
| 앱 구조와 상태 관리 | MVVM, ViewModel, StateFlow, Repository |
| 시연 서버와 운행 시뮬레이션 | Python 3.10 이상, 표준 라이브러리 |
| 통신과 저장소 | HTTP/JSON, SQLite, 일반용 계정별 기기 저장(Android Keystore) |

## 실행 및 설치 방법

### 일반용

[일반용 APK](apk/CAU-lift-release.apk)를 설치하고 **CAU lift**를 엽니다. 서버 실행이나 `adb reverse`가 필요 없습니다. 로그인 없이 **B6 → 12층**을 선택하면 환승 경로를 확인할 수 있습니다. 위 화면에서는 1층에서 환승합니다. 환승층에 도착하면 **다음 호기 추천**을 눌러 남은 구간의 추천을 받으세요.

**로그인 → 회원가입**에서 기기 내 계정을 생성합니다. 로그인 정보는 서버에 전송되지 않으며 계정과 즐겨찾기·시간표는 앱 종료 후에도 유지됩니다. 시간표와 즐겨찾기는 로그인한 상태에서 이용합니다.

빌드 명령은 [Android 앱 개발 안내](project/04-app-frontend/README.md#apk-빌드)를 참고하세요. 공식 서명키로 재빌드하고 기기에서 테스트한 후 배포해야 합니다.

저장소 루트에서 ADB로 설치하고 실행할 수도 있습니다.

```sh
adb install -r apk/CAU-lift-release.apk
adb shell am start -W -n com.cau.lift/com.cau.lift.MainActivity
```

### 서버 시연용

1. Python 3.10 이상이 설치된 컴퓨터에서 저장소 루트를 열고 서버를 실행합니다. 기본 라이브러리만 사용하며, 서버는 컴퓨터의 `127.0.0.1:8000`에서 대기합니다.

   ```sh
   cd project/03-backend-db/backend
   python3 server.py
   ```

   Windows에서 Python Launcher를 사용하면 `py -3 server.py`를 실행합니다.

2. Android 8.0(API 26) 이상 기기에서 USB 디버깅을 켜고 컴퓨터에 연결하거나 에뮬레이터를 실행합니다. Android SDK Platform-Tools의 `adb`가 필요합니다. 서버를 켜 둔 채 새 터미널을 저장소 루트에서 열고 [시연용 APK](apk/CAU-lift-server-demo.apk)를 설치합니다.

   ```sh
   adb devices
   adb reverse tcp:8000 tcp:8000
   adb install -r apk/CAU-lift-server-demo.apk
   adb shell am start -W -n com.cau.lift.demo/com.cau.lift.MainActivity
   ```

3. **CAU lift 시연** 하단에 **모의 데이터 · 서버 연결됨**이 표시되는지 확인합니다. `adb reverse`는 기기의 `127.0.0.1:8000`을 컴퓨터의 서버에 연결합니다. 계정 기능은 테스트용 정보로만 시연하세요. 계정별 시간표와 즐겨찾기는 서버의 SQLite DB에 저장됩니다.

시연을 마치면 `adb reverse --remove tcp:8000`을 실행하고 서버 터미널에서 Ctrl+C를 누릅니다.

[백엔드 실행 및 API 안내](project/03-backend-db/backend/README.md) · [Android 앱 개발 안내](project/04-app-frontend/README.md)

## 저장소 구조

| 경로 | 내용 |
| --- | --- |
| [apk/](apk/) | 일반용·서버 시연용 APK와 이전 디버그 빌드 |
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
