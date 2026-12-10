# FCM 알림 발송 (2026-12-10)

감지 결과(`OpenAlert`)와 관리자 알림을 FCM으로 안드로이드 기기에 보낸다. 코드: `src/main/kotlin/com/alarm/notification/`

## 범위

| 이번에 한 것 | 이번 범위 밖 |
|---|---|
| 메시지 만들기(우선순위, 채널, 문구, 데이터), 500개 단위 멀티캐스트, 토큰별 실패 분류, Firebase 연결 설정 | 실제 기기 수신 확인, 기기 등록·토큰 저장, 영화별 받을 기기 고르기, 스케줄러 연결, 안드로이드 앱 |

의존성: `com.google.firebase:firebase-admin:9.12.0` (2026-12-10 사용자 승인)

## 구조

```
PushNotifier            ← OpenAlert / 관리자 문구 → PushMessage, 토큰 정리·500개 단위로 나누기, SendReport
  └ FcmClient (경계)     ← 테스트는 가짜 구현
      └ FirebaseFcmClient ← Firebase Admin SDK 호출, 오류 코드 변환
FirebaseConfig          ← GOOGLE_APPLICATION_CREDENTIALS가 있을 때만 빈 생성
```

## 메시지

| 항목 | 오픈 알림 | 관리자 알림 |
|---|---|---|
| 채널 ID | `imax_open` | `admin` |
| FCM 우선순위 | HIGH | NORMAL |
| 제목 | 용산 IMAX 회차 오픈 | 감지 서버 알림 |
| 본문 | `OpenAlert.message()` (예: 듄-파트 3 용산 IMAX 회차가 새로 열렸어요: 12/29(화) 7회) | 전달받은 문구 |
| data | `type=OPEN`, `movieNo`, `movieName`, `siteNo=0013`, `dates=20261229,...` | `type=ADMIN` |

공통: 기본 소리·진동, 잠금화면에 내용 표시(PUBLIC).

### 앱이 맞춰야 할 것
- 채널 `imax_open`을 `IMPORTANCE_HIGH`로 만들어야 헤즈업으로 뜬다. 채널은 앱이 만들고, 서버는 ID만 보낸다.
- `notification` 메시지라 앱이 백그라운드면 OS가 바로 띄운다. 누르면 앱 실행 화면이 열리고 `data` 값이 인텐트 extras로 온다. 앱은 그 값으로 CGV 앱을 연다.

## 결과 처리

- `SendReport.invalidTokens`: `UNREGISTERED`(앱 삭제·토큰 만료). 기기 등록 쪽에서 지운다.
- `SendReport.failures`: 그 밖의 실패(일시 장애, 할당량 등). 토큰은 남겨 둔다.
- `INVALID_ARGUMENT`는 토큰이 아니라 메시지 문제일 수도 있어 토큰을 지우지 않는다(잘못하면 모든 토큰이 지워짐).
- 요청 자체가 실패하면(인증 등) `PushSendException`.

## 설정

| 환경변수 | 값 |
|---|---|
| `GOOGLE_APPLICATION_CREDENTIALS` | Firebase 서비스 계정 키 JSON 파일 경로. 없거나 비어 있으면 Firebase 빈을 만들지 않는다. |

키 파일은 저장소에 넣지 않는다.

## 알려진 한계

- 감지는 알림을 만드는 순간 회차를 "본 것"으로 기록한다. 발송이 실패하면 그 알림은 다시 보내지 않는다. 재시도는 스케줄러를 연결할 때 정한다.
- SDK 메시지 객체는 필드를 읽을 수 없어, 우선순위·채널이 FCM 메시지에 실제로 들어갔는지는 테스트하지 못했다. 다음 단계의 실제 기기 확인에서 본다.

## 테스트

```
./gradlew test --tests 'com.alarm.notification.*'
```
