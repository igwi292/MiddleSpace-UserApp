# Middle Space 사용자 앱

카페의 QR을 스캔해 해당 공간에 입장하고, 실제 장소에 연결된 AR 게시글을 보거나 남기는 Android 앱입니다. 기존 커피 앱의 편안한 인상을 살린 밝은 오트밀 테마와 카페 사진 중심 UI를 사용합니다.

![Middle Space 사용자 앱 UI 디자인](docs/images/user-app-ui.png)

> 위 이미지는 현재 Jetpack Compose 구현의 기준이 되는 UI 디자인 시안입니다. 실제 실행 화면은 카메라 권한, 기기 비율, 서버 데이터에 따라 일부 달라질 수 있습니다.

## 현재 개발 상태

| 영역 | 상태 | 내용 |
| --- | --- | --- |
| 기본 사용자 흐름 | 구현 | 시작 화면, 홈, QR 스캔/직접 입력, 카페 안내, 내 게시글 |
| 카페 정보 연동 | 구현 | 카페명, 대표 이미지, 공개 게시글 수, 활성 마커 정보 표시 |
| 게시글 작성/조회 | 구현 | 닉네임·내용 작성, 서버 승인 상태 보관, 기기 내 작성 목록 |
| 카메라/QR | 구현 | CameraX + ML Kit 바코드 인식 |
| AR 공간 | 실험 단계 | ARCore 이미지 마커 추적과 공간 게시글 UI가 있으며 실제 카페·복수 기기 검증 필요 |
| 운영 배포 | 준비 중 | 릴리스 서명, 운영 API/도메인, 스토어 배포 미완료 |

## 주요 화면

- 약 2초간 표시되는 브랜드 시작 화면
- `QR 입력`, `내 게시글 보기`를 제공하는 사용자 홈
- 카페 QR 카메라 스캔 및 코드 직접 입력
- 카페 이름, 공개 게시글 수, 활성 마커를 보여 주는 공간 안내
- 진입점 마커 추적 상태와 공간 게시글을 표시하는 AR 카메라
- 닉네임과 게시글 내용을 입력하는 작성 다이얼로그
- 이 기기에서 작성한 게시글과 승인 상태를 보여 주는 목록

## 기술 스택

- Kotlin, Jetpack Compose, Material 3
- CameraX, Google ML Kit Barcode Scanning
- Google ARCore
- Kotlin Coroutines
- Android 7.0(API 24) 이상

## 로컬 실행

1. 백엔드를 `http://localhost:8000`에서 실행합니다.
2. Android Studio에서 이 프로젝트를 엽니다.
3. Android 에뮬레이터 또는 실제 기기에서 `app`을 실행합니다.

디버그 빌드는 에뮬레이터에서 호스트 PC를 가리키는 다음 주소를 기본으로 사용합니다.

```text
http://10.0.2.2:8000/api
```

다른 서버를 사용하려면 사용자 전용 `gradle.properties` 또는 명령행에 주소를 지정합니다. 비밀값이 포함된 로컬 설정 파일은 커밋하지 마세요.

```properties
MIDDLESPACE_API_BASE_URL=http://192.168.0.10:8000/api
MIDDLESPACE_RELEASE_API_BASE_URL=https://api.example.com/api
```

실제 Android 기기에서는 `10.0.2.2` 대신 같은 네트워크에 있는 개발 PC의 IP를 사용해야 합니다. 릴리스 빌드는 HTTPS 주소만 사용하는 것을 전제로 합니다.

## 빌드와 검사

Windows PowerShell 기준:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

디버그 APK는 `app/build/outputs/apk/debug/app-debug.apk`에 생성됩니다.

## 데이터와 보안 메모

- 작성한 게시글의 기기 내 목록은 로컬 저장소에 보관됩니다.
- 로컬 게시글 데이터는 Android 클라우드 백업 및 기기 이전 대상에서 제외했습니다.
- 승인 대기 게시글은 공개 게시글 목록에 바로 노출하지 않습니다.
- 카메라 권한이 필요하며 AR 화면은 ARCore 지원 기기에서 검증해야 합니다.

## 관련 저장소

- [관리자 앱](https://github.com/igwi292/bokbukjeongundaesa-admin)
- [백엔드](https://github.com/karl21-02/bokbukjeongundaesa-backend)
