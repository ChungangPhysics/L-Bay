# CAU lift

CAU lift는 중앙대학교 310관에서 출발층과 목적층에 맞는 엘리베이터를 찾는 Android 앱입니다. B6~12층 도면에서 호기 위치를 확인하고, 다음 수업의 강의실 층을 목적층으로 설정할 수 있습니다. 시연판의 운행 정보는 Python 서버에서 생성한 모의 데이터입니다.

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-6750A4)
![Python](https://img.shields.io/badge/Python-3776AB?logo=python&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-003B57?logo=sqlite&logoColor=white)

## 주요 기능

- **층별 도면과 운행 정보** · 310관 도면 18장에서 호기 위치와 정차층을 확인하고, 모의 현재층·운행 방향·문 상태를 조회합니다.
- **직행·환승 추천** · 출발층과 목적층에 모두 정차하는 호기를 추천합니다. 직행이 어려우면 1회 환승 후보와 환승층 도면을 표시합니다.
- **주간 시간표** · 수업 시간과 강의실을 등록하고, 홈에서 다음 310관 수업으로 가는 경로를 엽니다. 게스트 시간표는 기기에 저장됩니다.
- **앱 계정과 즐겨찾기** · 로그인하면 계정별 시간표와 즐겨찾기 호기·메모를 저장할 수 있습니다. 기기에 등록한 수업을 계정으로 가져올 수 있습니다.

## 앱 화면

앱 스크린샷은 [docs/screenshots/](docs/screenshots/)에 추가합니다.

## 시스템 아키텍처

```mermaid
flowchart LR
    UI["Android · Compose / Material 3"] --> VM["ViewModel / StateFlow"]
    VM --> Repo["Repository"]
    Repo --> Local["기기 · 게스트 시간표"]
    Repo -->|"HTTP / JSON · adb reverse"| API["Python 시연 서버"]
    API --> Sim["310관 모의 운행"]
    API --> DB["SQLite · 계정 / 즐겨찾기 / 시간표"]
```

## 시연 서버 실행 및 APK 설치

1. Python 3.10 이상이 설치된 컴퓨터에서 저장소 루트를 열고 서버를 실행합니다. 기본 라이브러리만 사용하며, 서버는 컴퓨터의 `127.0.0.1:8000`에서 대기합니다.

   ```sh
   cd project/03-backend-db/backend
   python3 server.py
   ```

   Windows에서 Python Launcher를 사용하면 `py -3 server.py`를 실행합니다.

2. Android 8.0(API 26) 이상 기기에서 USB 디버깅을 켜고 컴퓨터에 연결하거나 에뮬레이터를 실행합니다. Android SDK Platform-Tools의 `adb`가 필요합니다. 서버를 켜 둔 채 새 터미널을 저장소 루트에서 열고 [시연용 APK](apk/CAU-lift-v1.0.apk)를 설치합니다.

   ```sh
   adb devices
   adb reverse tcp:8000 tcp:8000
   adb install -r apk/CAU-lift-v1.0.apk
   ```

3. 기기에서 **CAU lift**를 실행합니다. `adb reverse`는 앱이 사용하는 기기 측 `127.0.0.1:8000`을 컴퓨터의 서버에 연결합니다. 로컬 HTTP 연결은 Debug 빌드에서 허용됩니다.

[백엔드 실행 및 API 안내](project/03-backend-db/backend/README.md) · [Android 앱 개발 안내](project/04-app-frontend/README.md)

## 팀원 역할

저장소 Git 이력에 기록된 기여를 기준으로 정리했습니다.

| Git 작성자 | 주요 기여 |
| --- | --- |
| ChungangPhysics | 프로젝트 기획 및 구조 정리, 310관 도면과 직행·환승 추천, 시간표 및 계정 복구 |
| cjcj62532 | Android 앱 초기 구성, 도면 기반 UI, 운행 조회·계정·즐겨찾기 API 연동 |
| YSG110170 | 주요 앱 화면의 가독성과 디자인 개선, 앱 아이콘 적용 |
| anaconda | 310관 모의 운행과 계정·즐겨찾기 백엔드 구현 |

[프로젝트 기획 배경](docs/project-background.md) · [단계별 작업 문서](project/README.md)
