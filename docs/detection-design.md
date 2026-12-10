# 감지 로직 설계 (2026-12-10)

"오픈" = 감시 중인 영화에 이전 조회에 없던 용산 IMAX 회차가 생기는 것. 이 문서는 그 판정을 어떻게 하는지 정리한다. 코드: `src/main/kotlin/com/alarm/detection/`

## 범위

| 이번에 한 것 | 이번 범위 밖 |
|---|---|
| CGV 응답 해석·형식 검사, 새 회차 판정, 중복 방지, 영화별 알림 묶기, 실패 시 간격 늘리기 | DB 저장(지금은 메모리), FCM 발송, 60초 스케줄러 연결, 실제 CGV 조회 구현체 |

## 구조

```
CgvRawSource (fun interface)  ← 실제 조회 구현체가 들어올 자리. 응답 본문 문자열만 돌려준다
  └ CgvApi                    ← JSON 해석, 형식 검사, IMAX·용산 회차 거르기
      └ OpenDetector          ← 한 사이클: 이전 상태와 비교해 새 회차 계산
          ├ DetectionStateStore (InMemory)
          └ OpenAlert         ← 영화별 묶음, 알림 문구
DetectionRunner               ← 사이클 + PollingBackoff(다음 조회까지 대기 시간, 관리자 알림)
```

해석과 검사를 `CgvApi`에 두어, 실제 조회 구현체는 요청을 보내고 본문만 돌려주면 된다. 응답 형식이 바뀌어도 감지 쪽에서 잡힌다.

## 한 사이클

| 순서 | 요청 | 하는 일 |
|---|---|---|
| 1 | 영화마다 `searchSiteScnscYmdListByMov` | IMAX 날짜 목록. 이전에 없던 날짜는 `searchSchByMov`로 상세 조회 → 새 회차 |
| 2 | 날짜마다 `searchSscnsSchdExistList` | 용산 IMAX 회차 수(모든 영화 합계) |
| 3 | 수가 바뀐 날짜만 `searchSchByMov` | 추가 회차 |

- 평소 요청 수: 영화 수 + 감시 날짜 수 (듄-파트 3 하나, 14일이면 15회/분)
- 처음 보는 영화: 모든 날짜를 상세 조회해 기준으로만 저장하고 알리지 않는다(등록 직후 한 번, 날짜 수만큼 요청).

## 판정 규칙

- **회차 키:** `movNo + scnYmd + scnsNo + scnsrtTm`. `scnSseq`는 상영관의 하루 전체 순번이라 쓰지 않는다(`docs/fixtures.md`).
- **중복 방지:** 지금까지 본 회차 키(`seenKeys`)에 없는 회차만 알린다. 회차가 빠졌다 다시 생겨도 다시 알리지 않는다. 지난 날짜와 감시를 끈 영화의 키는 지운다.
- **실패:** 사이클 중 하나라도 실패하면(예외, JSON 아님, `statusCode != 0`, 필수 필드 없음) 상태를 저장하지 않는다. 실패를 "회차 0개"로 저장하면 다음 성공 때 모든 회차가 새 회차로 보이기 때문이다.
- **대기 시간:** 성공 60초. 실패가 이어지면 2 → 4 → 8 → 16분(최대). 연속 3번째 실패에 관리자 알림 한 번. 60초보다 짧은 간격은 설정할 수 없다.
- **재시작:** 메모리 저장소라 재시작하면 기준을 다시 잡는다(첫 사이클은 알림 없음). 그동안 열린 회차는 놓친다. DB를 정하면 해결된다.

## 알려진 한계

- 같은 날짜에서 한 회차가 빠지고 다른 회차가 생겨 IMAX 회차 수가 그대로면 추가 회차를 놓친다. 드문 경우로 보고 받아들였다.
- `searchSscnsSchdExistList`의 회차 수는 영화를 가리지 않는다. 다른 영화 회차가 바뀌어도 상세 조회가 일어나지만, 판정은 회차 키로 하므로 오탐은 없다.

## 테스트

`src/test/kotlin/com/alarm/detection/` — 실제 fixture(`src/test/resources/fixtures/cgv/`)를 바탕으로 날짜·회차를 바꿔 가며 시나리오를 재현한다(`FakeCgvSource`, `CgvFixtures`).

```
./gradlew test --tests 'com.alarm.detection.*'
```
