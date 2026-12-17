# 토끼는 달에 가고 싶어

Android 8.0 이상 세로형 Compose 게임. Android Studio에서 이 폴더를 열고 Gradle JDK를 17로 선택한다. Android SDK 36이 필요하다.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

APK는 `app/build/outputs/apk/debug/app-debug.apk`에 생성된다.

## 조작

게임 시작 후 토끼가 자동으로 점프한다. ◀ 또는 ▶를 누르는 동안 이동하고 손을 떼면 멈춘다. 처음에는 오른쪽 별을 향해 움직인다. 구름은 좌우로 이동하고 스프링이 있는 발판은 전체가 높은 점프를 제공한다. 별 개수와 높이는 따로 집계한다. 현재 실행 중의 최고 높이는 다시하기와 처음으로를 눌러도 유지되며 프로세스가 종료되면 사라진다.

## 교재와 연결하기

- 5.1절과 5.4절. GameCanvas.kt에서 실제 화면을 360 × 720 가상 좌표에 맞추고 PNG 토끼와 사각형으로 만든 발판을 그린다. 속도에 따라 토끼의 기울기와 높이가 바뀐다.
- 5.3절. MainActivity.kt의 LaunchedEffect는 상태가 PLAYING일 때만 16ms 간격으로 갱신을 요청한다. 실제 간격은 부하에 따라 길어질 수 있다. 앱이 포커스를 잃어 onPause가 호출되면 일시정지한다. Logcat에서 GameLoop를 검색해 시작과 종료 tick을 확인할 수 있다.
- 6.2절. GameViewModel.kt의 StateFlow가 상태를 전달한다. GameUiState.kt의 step은 한 번의 물리 계산을 맡는다. 화면 위로 올라간 거리만큼 발판을 아래로 옮기고 화면 밖 발판을 교체한다.
- GameTest.kt에서 정지, 착지 방향, 낙하, 연속 등반을 검사한다. 단위 테스트의 정지 검사는 상태 불변을 검사하므로 실제 코루틴 취소는 별도로 Logcat에서 확인한다.

하늘과 토끼 PNG는 이 프로젝트용으로 AI로 생성했다. 발판과 별은 Canvas 코드로 그린다.
