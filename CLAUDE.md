## 프로젝트 개요
CGV IMAX 오픈 알리미

CGV 용산아이파크몰 IMAX에서 사용자가 지정한 영화의 회차가 새로 열리면 FCM으로 안드로이드 앱에 알리는 서버.
목적·범위·결정 사항: @docs/service-intent.md

## 절대 규칙
- 이 서비스는 "감지 + 알림"까지만 한다. 예매 과정(로그인, 회차·좌석 선택, 결제) 자동화 코드는 작성하지 않는다.
- CGV 조회 간격은 최소 60초.

## 명령어
- 실행: `./gradlew bootRun` / 테스트: `./gradlew test`

## 도메인
- "오픈" = 감시 대상(영화)에 이전 조회에 없던 IMAX 회차가 생기는 것 (새 날짜, 기존 날짜의 추가 회차 모두 포함)

## 규칙
- CGV API 상세: @docs/cgv-api.md
- 테스트는 실제 CGV를 호출하지 않고 `src/test/resources/fixtures`의 JSON을 사용
- 비밀값(Firebase 키 등)은 환경변수로만 다룬다
- 새 의존성은 추가 전에 확인받는다
- IMPORTANT : WHY or 완료 기준 누락 시, 작업 전 반드시 /interview-me 먼저 실행
- 프로젝트를 진행하면서 만들게 되는 문서들은 .md 형태로 /docs 에 저장
