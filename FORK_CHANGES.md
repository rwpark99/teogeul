# rwpark99 수정판 변경 사항 (1.2.0-rw13)

이 저장소는 [chaotic-ground/teogeul](https://github.com/chaotic-ground/teogeul) v1.2.0
(Apache License 2.0)을 기반으로 한 수정판입니다. 원저작자 표기와 LICENSE는 그대로 유지합니다.
수정: RW PARK (rwpark@mail.grokbot.com), 2026-12.

목적: 갤럭시 + 블루투스 물리 키보드에서 한/영 전환이 한 번만 되고 멈추거나,
영어로 두어도 한글로 되돌아가는 문제 수정.

## 변경 내용

1. 마지막 언어 저장·복원 (`IMEService.kt`, `config/Settings.kt`, `config/SettingsRepository.kt`)
   - 한/영 전환 시 마지막 언어를 DataStore(`last_language`)에 저장하고, 서비스가 다시 만들어질 때 복원.
   - 기존 "시작 언어 모드" 설정(기본: 마지막 언어 유지 / "입력 시작에 한글 모드로 초기화"는 선택)은 그대로 동작.
2. 한/영 키 직접 처리 (`input/KeyEventHandler.kt`, 새 파일 `input/LanguageToggle.kt`)
   - LANGUAGE_SWITCH(204), KANA(218), HENKAN(214), MUHENKAN(213), EISU(212), KATAKANA_HIRAGANA(215)를
     항상 한/영 전환으로 처리하고 키다운·키업을 모두 소비(시스템으로 새지 않음). 키 반복은 무시.
   - Shift+Space 한/영 전환(설정, 기본 켬), 오른쪽 Alt 한/영 전환(설정, 기본 끔).
   - 수식키(예: 오른쪽 Alt)에 사용자가 매핑한 동작도 이제 적용됨(이전에는 무시됨).
   - 디버그 옵션 "키 코드 표시": 키코드·스캔코드·메타 상태를 토스트로 표시.
3. 다른 입력기로 자동 전환 끄기 옵션 (`IMEService.kt`)
   - "물리 키보드가 없으면 다른 입력기로 자동 전환" 설정 추가, 기본 끔.
4. 기본 한글 배열을 세벌식 390으로 변경 (`config/Settings.kt`).
5. 버전 1.2.0-rw1 (versionCode 10201), 환경 변수로 릴리스 서명 키 지정 가능 (`app/build.gradle.kts`).
6. 단위 테스트 추가 (`app/src/test/.../input/LanguageToggleTest.kt`).


## 1.2.0-rw2

1. 입력 방법 선택 화면의 설정(톱니바퀴)이 열리도록 수정 (`res/xml/method.xml`)
   - 원인: `android:settingsActivity`가 존재하지 않는 클래스 `TeogeulSettingsActivity`를 가리키고 있었음.
   - 실제 설정 화면인 `io.github.lens0021.teogeul.ui.SettingsActivity`(이미 exported)로 수정.
2. `hideWindow()`에서 `directInputMode = true`를 강제하지 않음 (`IMEService.kt`)
   - 물리 키보드 사용 중 입력창이 숨겨져도 선택된 한글 배열(세벌식 390 등)을 유지.

## 1.2.0-rw3

1. 설정 화면 맨 위에 '버전 1.2.0-rw3' 표시 (`ui/SettingsActivity.kt`, `BuildConfig.VERSION_NAME`).
2. 설정 화면에 `android.view.inputmethod.action.IME_LANGUAGE_SETTINGS` 인텐트 필터 추가
   (Android 15/16 입력 방법 선택창의 설정 버튼용, `AndroidManifest.xml`).

## 1.2.0-rw4

물리 키보드가 없을 때 자동 전환이 "다음 입력기"(`switchToNextInputMethod`)로 되어 있어
Microsoft SwiftKey 등 목록의 다음 항목으로 넘어가던 문제를 고쳤습니다.

- `handleNoHardwareOnStart`와 `onWindowHidden` 모두 `switchAwayFromTeogeul()` 사용 (`IMEService.kt`)
  1. `switchToPreviousInputMethod()` (직전 입력기)
  2. 직전에 쓰던 비-터글 입력기(알 수 있고 활성화된 경우) 또는 삼성 키보드
     (`com.samsung.android.honeyboard` / `com.sec.android.inputmethod`)
  3. `switchToNextInputMethod(false)`
- 설정 "물리 키보드가 없으면 이전 입력기로 전환"은 기본 꺼짐. 이 기능을 쓰려면 켜야 합니다.
- 단위 테스트: `ImeSwitchHelperTest.kt`

## 1.2.0-rw5

설정 목록에서 항목을 누르지 않아도 현재 값이 보이게 했습니다 (`ui/Preferences.kt`).

- 목록/선택 항목(한글·영문 배열, 시작 언어 모드 등): 설명 아래에 강조색으로 "현재: 세벌식 390" 형식 표시, 바꾸면 바로 갱신
- 숫자 항목(모아치기 지연): "현재: 100"
- 하드웨어 키 매핑: 헤더에 "현재: KANA → 한영 키"처럼 매핑 요약 표시
- 체크박스 항목: 체크 표시와 함께 "현재: 켬/끔" 표시

## 1.2.0-rw6

설정 화면 표시를 바꿨습니다 (`ui/Preferences.kt`, `input/ImeStatusHelper.kt`).

- 입력 방식 활성화: `enabledInputMethodList`로 터글 활성 여부를 읽어 "터글 켜짐" / "터글 꺼짐 — 눌러서 켜 주세요" 표시
- 입력 방식 선택: `Settings.Secure.DEFAULT_INPUT_METHOD`을 `InputMethodInfo.loadLabel`로 풀어 "현재: 터글"처럼 표시
  시스템 설정/선택 창에서 돌아온 뒤(`onResume`, 창 포커스 복귀) 값을 다시 읽습니다.
- 나머지 항목은 설명 아래 "현재:" 줄을 없애고, 제목 오른쪽에 강조색으로 현재 값을 붙입니다(체크박스는 켬=강조, 끔=흐린 색).

## 1.2.0-rw7

- 체크박스 항목: 제목 옆의 켬/끔 표시를 제거(체크 표시만 사용)
- 나머지 값 항목(배열, 시작 언어, 모아치기 지연, 키 매핑, 입력 방식 활성/선택): 제목 옆에 강조색으로 "현재: …" 표시
  - 활성화: "현재: 켜짐" / "현재: 꺼짐 — 눌러서 켜 주세요"
  - 선택: "현재: 터글" 등

## 1.2.0-rw8

터글을 선택해도 다른 곳에 갔다 오면 삼성 키보드로 돌아가던 문제 수정.

- 원인: `onWindowHidden()`이 "물리 키보드 없음"으로 판단될 때마다 직전 입력기로 전환했음.
  입력창은 앱 전환/포커스 이동 때마다 숨겨지므로, 물리 키보드가 없거나(또는 설정값이 낡았을 때)
  터글이 계속 쫓겨났음. 판단도 서비스의 `resources.configuration` 하나에만 의존.
- `onWindowHidden` 전환 제거: 창이 숨겨졌다는 이유로는 절대 전환하지 않음 (`IMEService.kt`)
- 물리 키보드 판정(`input/ImeSwitchPolicy.kt`): 입력 장치 목록(가상 아님, 알파벳 키보드, 키보드 소스)
  또는 설정(keyboard != NOKEYS, hardKeyboardHidden == NO) 중 하나라도 있으면 "있음" → 전환 안 함
- 전환 조건: 옵션 켜짐 + 터글이 현재 입력기 + 물리 키보드 없음, 500ms 뒤 재확인(디바운스)
- 화면 키보드 요청(onStartInputView) 시, 그리고 `InputDeviceListener`로 키보드가 분리될 때 위 검사 예약. 다시 연결되면 취소.
- 단위 테스트: `ImeSwitchPolicyTest.kt`

## 1.2.0-rw9

Samsung DeX 확장 화면에서 터글 설정의 "입력 방식 선택 창 열기"를 누르면 삼성 키보드만 보이는 문제.

- 조사 결과: AOSP의 입력 방식 선택 창은 디스플레이별로 목록을 거르지 않습니다
  (`InputMethodSubtypeSwitchingController`에 디스플레이 조건 없음, 디스플레이는 창이 뜨는 위치만 결정).
  DeX에서 삼성 키보드만 허용하는 것은 One UI(DeX)의 동작으로 보이며, 삼성 커뮤니티/XDA/Reddit에서도
  Gboard·SwiftKey 등 다른 키보드가 DeX에서 막힌다는 보고가 있습니다. 터글 manifest/method.xml로 바꿀 수 있는 속성은 확인하지 못했습니다.
- 우회 버튼 추가: "휴대폰 화면에서 입력 방식 선택" (`ui/PickerOnPhoneActivity.kt`)
  투명 액티비티를 기본 디스플레이에 띄워 선택 창을 휴대폰 화면에서 호출합니다. 기기에서의 동작은 미확인(실험적).

## 1.2.0-rw10

rw9의 "휴대폰 화면에서 입력 방식 선택" 버튼은 세 번에 한 번 정도만 뜨고, 휴대폰 화면이 꺼져 있으면 반응이 없었습니다(기기 시험).

- 새 버튼 "휴대폰으로 선택 알림 보내기 (추천)" (설정 화면 맨 위, `ui/PickerNotification.kt`)
  - 중요도 높음 채널, 잠금화면 공개, 진동. Android 13+는 POST_NOTIFICATIONS 권한을 요청.
  - 알림을 누르면 `PendingIntent.getActivity`로 투명 액티비티를 직접 열어(트램펄린 없음) 선택 창을 띄움.
    기본 디스플레이(0)에서 열리도록 `ActivityOptions.setLaunchDisplayId(0)`를 지정. 누르면 알림은 사라짐.
- `PickerOnPhoneActivity` 개선: 화면 켜기, 잠금이면 해제(`requestDismissKeyguard`) 뒤에 실행,
  창이 포커스를 얻은 뒤 250ms 기다렸다가 호출, 아직 포커스가 남아 있으면 최대 3번까지 다시 시도(`input/PickerRetryPolicy.kt`).
- 기존 rw9 버튼은 그대로 둠.

## 1.2.0-rw11

rw10 기기 시험: 알림은 화면이 꺼져 있어도 잘 뜨지만, 위쪽 팝업(heads-up)이 금방 사라짐.

- 알림을 계속 남김: `setOngoing(true)`, `setAutoCancel(false)`. 2분 뒤 자동 삭제(`setTimeoutAfter(2분)`).
  선택 창이 뜬 것으로 보이면(투명 창에서 포커스가 빠져나가면) 알림을 지움.
- 팝업 오래 띄우기: 알림에 `setFullScreenIntent`를 달고 `USE_FULL_SCREEN_INTENT`를 선언.
  AOSP 기준 화면이 켜져 있고 잠금이 아니면 팝업이 계속 떠 있고(sticky), 화면이 꺼졌거나 잠겨 있으면 액티비티를 바로 띄움.
  권한이 거부되면 시스템은 팝업을 60초 동안 띄움(AOSP 문서).
- `PickerOnPhoneActivity`: 잠금화면 위에서도 뜨도록 `showWhenLocked` 추가.

## 1.2.0-rw12

rw10/rw11 기기 시험: '알림 보내기'를 눌러도 알림이 아니라 선택창이 바로 뜨고, 그 선택창이 금방 닫힘. 앱 알림 목록에 터글이 없음.

- **선택창이 금방 닫히던 원인(코드로 확인)**: rw10/rw11의 투명 액티비티가 선택 창을 부른 뒤 약 1.15초 뒤에 `finish()` 했음.
  AOSP(InputMethodManagerService)는 입력기 클라이언트가 바뀌거나(`unbindCurrentClientLocked`),
  IME 대상 창이 바뀌거나(`onImeParentChanged`), `ACTION_CLOSE_SYSTEM_DIALOGS`가 오면 선택 창을 같이 닫음.
  또 rw10의 재시도(포커스가 남아 있으면 다시 호출)는 이미 뜬 선택 창을 닫고 다시 여는 깜빡임을 만들 수 있었음(추측).
- **고침**: 선택 창은 한 번만 호출(포커스를 한 번도 잃지 않았을 때만 1회 재시도). 선택 창이 닫혀 포커스가 돌아오거나,
  기본 입력기가 바뀌거나(`Settings.Secure.DEFAULT_INPUT_METHOD` 관찰), 60초가 지날 때까지 투명 액티비티를 끝내지 않음.
  포커스가 빠졌다고 알림을 지우고 finish하던 rw11 로직 제거. 선택 창을 띄운 직후 알림을 지움.
- **추천 버튼** '휴대폰에서 입력 방식 선택 (추천)': 휴대폰 화면이 켜져 있고 잠금이 아니면 선택 창을 바로 띄우고,
  꺼져 있거나 잠겨 있으면 알림을 보냄(알림 권한이 없으면 선택 창을 직접 띄움). 알림 버튼은 '(대체)'로 이름 변경.
- **진단 토스트**: `[버전] 무엇을 했는지` 형태. 설정의 '선택 진단 메시지 표시'로 끌 수 있음(기본 켬).

## 1.2.0-rw13

rw12 기기 시험 성공: DeX에서 '휴대폰에서 입력 방식 선택 (추천)'을 누르면 화면이 꺼져 있어도 화면이 켜지고 휴대폰에 선택창이 떠서 터글을 고를 수 있었음.

- 설정 화면에서 '휴대폰으로 선택 알림 보내기 (대체)' 버튼과 rw9의 '휴대폰 화면에서 입력 방식 선택' 버튼을 없앰.
  추천 버튼의 이름에서 '(추천)'을 뺌 → '휴대폰에서 입력 방식 선택'. 동작은 rw12와 같음.
- 원래 있던 '입력 방식 선택 창 열기'는 그대로 둠. 진단 토스트 옵션도 그대로 둠.
- 지운 버튼에서만 쓰던 코드·문자열을 정리함. 알림(fullScreenIntent) 코드는 추천 버튼이 쓰므로 유지.
