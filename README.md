# ARK-0 v2.0 — Off-Grid Survival Lab (Android APK 프로젝트)

100% 오프라인(인터넷 권한 없음)으로 작동하는 생존·과학 백과사전 50선 및 v4.2 폐루프 전력 제어 안드로이드 앱 프로젝트입니다.

## 주요 네이티브 연동 기능
- **실제 카메라 플래시 SOS 모스부호 발신:** `AndroidBridge.setTorch(on)` 연동 (`CameraManager`)
- **실시간 배터리·태양광 불안정 감지:** `BatteryManager`에서 잔여 에너지(`Wh`), 순전류(`uA`), 전압(`mV`), 60초 내 충전 단속 횟수를 감지해 웹 엔진(`onAndroidPowerUpdate`)으로 5초마다 전달
- **초경량 무의존성 구조:** 외부 라이브러리 없이 순수 Android SDK만으로 빌드되어 APK 용량이 극소화됨

## GitHub Actions로 3분 만에 APK 빌드하는 법
1. GitHub에 새 저장소(Repository)를 생성합니다.
2. 이 압축 파일의 내용물 전체(`.github`, `app`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`)를 저장소 최상단에 업로드(Push)합니다.
3. 저장소 상단 **Actions** 탭 → **Build ARK-0 Offline APK** 워크플로우가 자동 실행됩니다.
4. 약 1~2분 후 빌드가 완료되면 하단 **Artifacts**에서 `ARK0-Survival-v2.0-APK`를 다운로드해 압축을 풀고 `app-debug.apk`를 스마트폰에 설치합니다.

## App Naming (Google Play & Launcher)
- **Korean Store Title:** `ARK-0 : 오프라인 생존백과사전`
- **Korean Home Icon (`values-ko/strings.xml`):** `ARK-0 생존백과`
- **English Store Title:** `ARK-0: Offline Survival Guide`
- **English Home Icon (`values/strings.xml`):** `ARK-0 Guide`
