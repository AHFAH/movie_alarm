# CGV 응답 fixture 수집 기록 (2026-12-10)

테스트에서 실제 CGV를 부르지 않기 위해, 브라우저로 CGV 예매 화면을 직접 조작하면서 화면이 부른 API 응답을 저장했다. 저장 위치: `src/test/resources/fixtures/cgv/`

## 정보를 가져오는 원리 (크롤링이 처음일 때)

요즘 웹사이트는 HTML에 데이터를 박아 두지 않고, 화면이 뜬 뒤 JavaScript가 내부 API를 불러 JSON을 받아 그린다. CGV 새 사이트도 그렇다. 그래서 HTML을 파싱할 필요 없이 그 JSON을 보면 된다.

1. 브라우저에서 `https://cgv.co.kr/cnm/movieBook/movie`(영화별 예매)를 연다.
2. 개발자 도구(F12) → Network 탭 → 필터에 `api/v1` 입력.
3. 화면에서 IMAX 필터 → 영화 → 극장(용산아이파크몰) → 날짜를 차례로 고른다.
4. 고를 때마다 Network 탭에 요청이 하나씩 생긴다. 요청을 누르고 Response 탭을 보면 JSON이 있다. 이걸 그대로 파일로 저장하면 fixture가 된다.

화면 조작 → 어떤 요청이 나가는지 관찰 → 응답 저장. 이번 수집도 이 순서로 했다.

## 저장한 파일

| 파일 | API | 내용 | 원본 그대로? |
|---|---|---|---|
| `movies-imax.json` | `searchAtktTopPostrList?div=CUST_EXPO_MOVTYP_CD&attrCd=04` | IMAX 예매 가능 영화 4편 | 그대로 |
| `dates-30001790.json` | `searchSiteScnscYmdListByMov?siteNo=0013&movNo=30001790&div=...&attrCd=04` | 듄-파트 3 용산 IMAX 상영 날짜 14일(12/16~12/29) | 그대로 |
| `schedule-30001790-20261216.json` | `searchSchByMov?siteNo=0013&scnYmd=20261216&movNo=30001790` | 12/16 듄-파트 3 전체 회차 16개(IMAX 7, 4DX 2, 일반 7) | **필드를 줄임** (아래) |
| `schedule-30001790-20261210-empty.json` | 같은 API, 12/10 | 개봉 전 날짜 → `data: []` | 그대로 |
| `schedule-item-full-sample.json` | 같은 API | 회차 1건의 전체 필드(76개) | 그대로 |
| `site-dates-0013.json` | `searchSiteScnscYmdListBySite?siteNo=0013` | 용산 극장 전체 상영 날짜 | 그대로 |
| `special-hall-counts-0013-20261215.json` | `searchSscnsSchdExistList?siteNo=0013&scnYmd=20261215` | 특별관별 회차 수(아이맥스 3 등) | 그대로 |

`schedule-30001790-20261216.json`은 원본이 회차당 76개 필드라 감지에 쓰는 20개만 남겼다: `coCd siteNo siteNm scnsNo scnsNm scnYmd scnSseq prodNo prodNm movkndCd movkndDsplNm scnsrtTm scnendTm tcscnsGradCd tcscnsGradNm stcnt frSeatCnt movNo movNm rlMovStartTm`. 값은 바꾸지 않았다. 전체 필드 모양은 `schedule-item-full-sample.json`을 본다. 파서는 모르는 필드를 무시하도록 만든다.

봇 차단 시 돌아오는 HTML 오류 페이지는 이번에 확보하지 않았다(서버 직접 호출을 하지 않음). 차단 응답 테스트용 fixture는 실제 응답을 얻었을 때 추가하고, 그전까지는 "JSON이 아님"으로만 테스트한다.

## 확인한 것

### IMAX 회차 거르기 — 확인됨
12/16 응답에서 IMAX 7개는 모두 `scnsNo=018`, `tcscnsGradCd=03`(아이맥스), `movkndCd=48`(IMAX LASER 2D)로 일치했다. 다른 회차(4DX관 `003`/`02`, 12관 `010`/`01`)와는 겹치지 않는다. 필터는 `tcscnsGradCd == "03"`를 기본으로 쓴다.

### `scnSseq`는 회차 키로 쓰면 안 된다 — 근거 확보
4DX관의 듄-파트 3 회차 순번이 `2`, `4`였다. 1, 3번은 같은 관의 다른 영화 회차다. 즉 `scnSseq`는 **영화별이 아니라 상영관의 하루 전체 순번**이다. 같은 관에 다른 영화 회차가 끼어들거나 빠지면 순번이 바뀔 수 있다.
→ 회차 키는 `movNo + scnYmd + scnsNo + scnsrtTm`(시작 시각)으로 한다. 순번이 실제로 다시 매겨지는지는 한 번의 스냅샷으로는 확인할 수 없어, 시작 시각 키가 안전한 선택이다.

### 그 밖에
- 자정을 넘긴 회차는 `scnsrtTm=2530`처럼 24시를 넘겨 표기하고 `scnYmd`는 전날로 남는다. 시각 파싱 시 주의.
- 듄-파트 3은 12/16 개봉인데 12/10에 이미 IMAX 영화 목록과 날짜 목록에 올라 있다. 다만 "예매 오픈 **전에도** 목록에 오르는지"는 이미 열린 상태라 이번에도 확인하지 못했다.
- `searchSscnsSchdExistList`는 극장 + 날짜 요청 한 번으로 **용산 IMAX 회차 수**(`comCdval=03`의 `schdCnt`)를 준다. 영화와 상관없이 날짜당 한 번이면 되므로, 이미 열린 날짜의 추가 회차를 싸게 감시하는 신호로 쓸 수 있다(수가 늘면 그 날짜만 상세 조회).

### 이상한 점 — `searchMovScnInfo`
극장별 예매 화면에서 용산아이파크몰을 고른 상태로 12/15를 눌렀더니, `searchMovScnInfo?siteNo=0013` 응답이 `siteNo=P013`(씨네드쉐프 용산) 회차 11개만 담고 있었다. 같은 날 아이맥스 회차 3개(`searchSscnsSchdExistList` 기준)는 없었다. 수집 중 화면을 사용자도 함께 조작하고 있어 원인을 확정하지 못했다. **이 API는 감지에 쓰지 않고**, 회차 상세는 검증된 `searchSchByMov`(영화 + 날짜)를 쓴다. 이 응답은 fixture로 저장하지 않았다.

## 감지 설계에 주는 영향

- 새 날짜 감지: `searchSiteScnscYmdListByMov`(영화당 1회) — fixture `dates-30001790.json`
- 추가 회차 감지 후보: 날짜별 `searchSscnsSchdExistList`의 아이맥스 `schdCnt` 변화 → 변한 날짜만 `searchSchByMov`
- 회차 키: `movNo + scnYmd + scnsNo + scnsrtTm`
