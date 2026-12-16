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

> **배포 상태 (2026-12-16):** 아래 다운로드는 기존 공식 릴리스 APK입니다. 오늘 수정한 추천·환승·시간표·계정·아이콘 기능은 이 브랜치의 소스에 반영되어 있으며, 공식 APK로 재빌드·배포되기 전까지 기존 APK에는 포함되지 않습니다. 일반용 APK의 임시 계정 설명도 기존 배포본에 해당합니다. 최신 소스의 상세 변경 사항은 [2026-12-16 변경 내역](docs/2026-12-16-APP-CHANGELOG.md)을 확인하세요.

| 용도 | APK 다운로드 | 앱 이름 | 운행 정보와 계정 |
| --- | --- | --- | --- |
| **일반 실행·평가용** | [CAU-lift-release.apk](https://github.com/ChungangPhysics/L-Bay/releases/latest/download/CAU-lift-release.apk) | CAU lift | 앱 내부 모의 운행 · 임시 데모 계정 |
| **서버 연동 시연용** | [CAU-lift-server-demo.apk](https://github.com/ChungangPhysics/L-Bay/releases/latest/download/CAU-lift-server-demo.apk) | CAU lift 시연 | Python 서버 모의 운행 · SQLite에 계정별 데이터 저장 |

[일반용 실행 방법](#일반용) · [서버 시연용 연결 방법](#서버-시연용) · [최신 릴리스](https://github.com/ChungangPhysics/L-Bay/releases/latest)

`apk/CAU-lift-v1.0.apk`는 이전 디버그 빌드입니다.

## 프로젝트 소개

CAU lift는 중앙대학교 310관에서 출발층과 목적층에 맞는 엘리베이터를 찾는 Android 앱입니다. B6~12층 도면에서 호기 위치를 확인하고, 다음 수업의 강의실 층을 목적층으로 설정할 수 있습니다.

## 주요 기능 (2026-12-16 최신 소스 기준)

- **직행·환승 추천** · 출발층과 목적층에 정차하는 호기를 추천합니다. 직행 추천은 별표(★), 배경, 테두리로 강조합니다. 환승이 필요하면 탑승 순서와 환승층을 안내하며, 환승층에 도착했다고 확인하면 새 출발층을 적용하고 다음 호기를 다시 추천합니다.
- **층별 도면과 운행 정보** · 출발층·환승층·목적층 도면은 원본 색상을 유지하며, 호기 위치를 적정 배율로 확인할 수 있습니다. 운행 카드 높이를 통일하고 카드를 누르면 위치, 방향, 문 상태, 적재율, 엘리베이터 애니메이션 및 예정 정차층을 확인할 수 있습니다.
- **예정 정차층** · 일반용의 앱 내부 시뮬레이션은 호기별 정차 가능 층 중 3~5개(가능 층이 더 적으면 그 범위 내)를 무작위 선택해 왕복하며, 실제 왕복 순서의 모든 예정 정차층을 표시합니다. 정차 가능 층 정보와 예정 정차층은 구분합니다.
- **주간 시간표와 수업 경로** · 로그인한 사용자가 수업 시간·호수를 등록하고 요일별 첫 수업 출발층을 지정할 수 있습니다. 당일 오전 8시부터 마지막 수업 종료 전까지 수업 경로를 안내합니다. 이전 수업 종료 후 40분 이내의 연강은 이전 강의실 층을 출발층으로 제안하고, 40분을 초과하면 현재층을 직접 선택합니다. 홈에서 '수업 경로 적용'을 누르면 해당 경로로 추천합니다.
- **앱 계정과 즐겨찾기** · 시간표와 즐겨찾기는 로그인 후 이용합니다. 일반용 앱의 계정별 시간표·즐겨찾기·메모는 기기 내부에 암호화해 저장하며 앱을 종료한 후에도 재로그인하면 유지됩니다. 회원가입 중 비밀번호 길이와 확인 비밀번호 일치 여부를 바로 검증합니다. 일반용 계정은 서버 계정과 별개입니다.
- **앱 아이콘과 시작 화면** · 기존 1254×1254 원본 아이콘을 적응형 아이콘과 Android 12 이상 시작 화면에 사용합니다.
- **홈 더보기(⋮)** · 로그인·로그아웃을 이용할 수 있습니다. 서버 시연용 앱과 디버그 빌드에서는 [서버 설정](project/04-app-frontend/README.md#서버-설정)을 열어 시연 서버 주소를 변경하고 연결을 테스트할 수 있습니다.

## 앱 화면

> **아래 이미지는 이전 릴리스에서 사용했던 화면 이미지입니다.** 2026-12-16 최신 소스 변경 후의 화면은 실행 검증 후 새로 촬영해야 합니다. 기존 이미지를 최신 버전으로 오인하지 않도록 구분합니다. [스크린샷 상태와 교체 항목](docs/screenshots/README.md)

<details>
<summary>이전 릴리스 스크린샷 보기 (17개)</summary>

### 홈과 층 선택

<table align="center">
  <tr>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/home.webp" width="240" alt="홈에서 출발층과 목적층 선택 화면"><br>
      홈에서 출발층과 목적층 선택
    </td>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/elevator-status-list.webp" width="240" alt="호기별 운행 상태 확인 화면"><br>
      호기별 운행 상태 확인
    </td>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/route-floor-selection.webp" width="240" alt="경로 검색을 위한 층 선택 화면"><br>
      경로 검색을 위한 층 선택
    </td>
  </tr>
</table>

### 경로 추천과 층별 도면

<table align="center">
  <tr>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/direct-recommendation.webp" width="240" alt="직행 가능한 호기 확인 화면"><br>
      직행 가능한 호기 확인
    </td>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/floor-plan-departure.webp" width="240" alt="출발층 도면에서 탑승 위치 확인 화면"><br>
      출발층 도면에서 탑승 위치 확인
    </td>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/floor-plan-destination.webp" width="240" alt="목적층 도면에서 하차 위치 확인 화면"><br>
      목적층 도면에서 하차 위치 확인
    </td>
  </tr>
</table>

### 엘리베이터 상세 정보

<table align="center">
  <tr>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/floor-elevator-list.webp" width="240" alt="선택한 층에 정차하는 호기 목록 화면"><br>
      선택한 층에 정차하는 호기 목록
    </td>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/elevator-door-open.webp" width="240" alt="엘리베이터 문 열림 상태 화면"><br>
      엘리베이터 문 열림 상태
    </td>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/elevator-operation-details.webp" width="240" alt="호기별 운행 정보와 정차층 화면"><br>
      호기별 운행 정보와 정차층
    </td>
  </tr>
</table>

### 시간표와 수업 경로

<table align="center">
  <tr>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/course-registration.webp" width="240" alt="수업 시간과 강의실 등록 화면"><br>
      수업 시간과 강의실 등록
    </td>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/timetable.webp" width="240" alt="주간 시간표 확인 화면"><br>
      주간 시간표 확인
    </td>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/class-route-recommendation.webp" width="240" alt="다음 수업 강의실까지 경로 추천 화면"><br>
      다음 수업 강의실까지 경로 추천
    </td>
  </tr>
  <tr>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/timetable-empty.webp" width="240" alt="수업을 등록하기 전의 빈 시간표 화면"><br>
      수업 등록 전 시간표
    </td>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/next-class.webp" width="240" alt="다음 수업 정보 화면"><br>
      다음 수업 확인
    </td>
    <td width="33%"></td>
  </tr>
</table>

### 계정과 즐겨찾기

<table align="center">
  <tr>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/login.webp" width="240" alt="아이디와 비밀번호로 로그인 화면"><br>
      아이디와 비밀번호로 로그인
    </td>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/registration.webp" width="240" alt="앱 계정 만들기 화면"><br>
      앱 계정 만들기
    </td>
    <td align="center" valign="top" width="33%">
      <img src="docs/screenshots/favorites.webp" width="240" alt="즐겨찾는 호기와 메모 확인 화면"><br>
      즐겨찾는 호기와 메모 확인
    </td>
  </tr>
</table>

[이전 릴리스 스크린샷 폴더](docs/screenshots/)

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

[일반용 APK](apk/CAU-lift-release.apk)를 설치하고 **CAU lift**를 엽니다. 서버 실행이나 `adb reverse`가 필요 없습니다. 로그인 없이 **B6 → 12층**을 선택하면 B3에서 갈아타는 경로와 두 구간의 추천 호기를 확인할 수 있습니다.

최신 소스를 빌드한 일반용 앱에서는 **⋮ → 로그인 → 회원가입**에서 기기 내 계정을 생성합니다. 로그인 정보는 서버에 전송되지 않으며 계정과 즐겨찾기·시간표는 앱 종료 후에도 유지됩니다. 시간표와 즐겨찾기는 로그인한 상태에서 이용합니다. 기존 공식 릴리스 APK의 임시 계정 동작과는 구분됩니다.

최신 변경 소스의 빌드 명령은 [Android 앱 개발 안내](project/04-app-frontend/README.md#apk-빌드)를 참고하세요. 공식 서명키로 재빌드하고 기기에서 테스트한 후 배포해야 합니다.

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
| [docs/](docs/) | 프로젝트 기획 배경, 변경 내역과 버전별 스크린샷 |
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
