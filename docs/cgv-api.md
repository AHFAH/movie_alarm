# CGV 조회 경로 조사 (1단계, 2026-12-09)

CGV 웹사이트(cgv.co.kr, Next.js 기반 신규 사이트)의 예매 화면을 브라우저로 직접 조작하며, 화면이 호출하는 내부 API를 관찰했다. 공개 문서가 있는 공식 API는 아니다.

## 결론 먼저

| 확인 항목 | 결과 |
|---|---|
| 영화 + 극장 + IMAX 기준 날짜 목록을 한 번에 조회 | **가능.** `searchSiteScnscYmdListByMov` |
| 로그인 필요 여부 | 브라우저에서는 로그인 없이 동작 |
| 서버에서 직접 호출 | **막힘.** 쿠키 없이 curl로 호출하면 JSON 대신 CGV 오류 페이지(HTML)가 돌아옴 |
| robots.txt | **`User-agent: *` → `Disallow: /`.** 검색엔진 등 지정된 봇만 허용하고, 그 밖의 자동 접근은 전부 금지 |
| 이용약관 | 원문 확인 못 함(약관 버튼이 새 창으로 열려 확인되지 않음). 미확인 |
| Android 딥링크 | 공개된 스킴 없음. `https://cgv.co.kr/.well-known/assetlinks.json`은 404, 즉 cgv.co.kr 링크로 앱을 여는 App Links도 확인되지 않음 |
| 웹 예매 화면 URL에 영화·극장 상태 반영 | 안 됨. 선택해도 URL은 `/cnm/movieBook/movie` 그대로 |
| 개봉 예정작이 예매 오픈 전 목록에 오르는지 | 미확인(아래 걸림돌 때문에 보류) |

## 걸림돌: 서버 폴링 방식이 CGV 정책과 충돌한다

- robots.txt가 지정 봇 외 모든 자동 접근을 금지한다.
- 서버에서 직접 부르면 오류 페이지가 돌아온다. 봇 차단(Cloudflare 경유 정황: `/cdn-cgi/rum` 요청)일 가능성이 높다.
- 이 차단을 헤더 위장, 헤드리스 브라우저 등으로 피해 가는 것은 봇 탐지 우회에 해당하므로 하지 않는다(CLAUDE.md "인증 우회 금지"와 같은 취지).
- 조사 중 쿠키 없이 서버에서 호출한 것은 robots.txt를 보기 전 2회이며, 이후 추가 탐색은 하지 않았다.

→ "서버가 60초마다 CGV를 조회한다"는 현재 설계의 전제를 다시 정해야 한다.

## 관찰한 API (참고용)

공통: `https://cgv.co.kr/api/v1/booking/...`, GET, `coCd=A420`(CGV 회사 코드). 응답은 `{statusCode: 0, statusMessage, data}` 형태.

| 엔드포인트 | 파라미터 | 용도 |
|---|---|---|
| `/api/v1/content/site/searchAllRegionAndSite` | `coCd` | 지역·극장 목록. 용산아이파크몰 = `siteNo=0013` |
| `searchAtktTopPostrList` | `coCd, movNm, div, attrCd` | 예매 가능한 영화 목록(조사 시점 82편). IMAX만: `div=CUST_EXPO_MOVTYP_CD&attrCd=04` |
| `searchAtktTopPostrAttrList` | `coCd` | 상영 속성 코드 목록 (IMAX = `CUST_EXPO_MOVTYP_CD` / `04`) |
| `searchSiteScnscYmdListBySite` | `coCd, siteNo` | 극장의 상영 날짜 목록(전체 영화) |
| **`searchSiteScnscYmdListByMov`** | `coCd, siteNo, movNo, div, attrCd` | **영화 + 극장 (+ IMAX) 상영 날짜 목록.** `[{scnYmd: "20261216", hldyYn: "N"}, ...]` |
| `searchSchByMov` | `coCd, siteNo, scnYmd, movNo, rtctlScopCd=08` | 영화 + 극장 + 날짜의 회차. 모든 포맷이 섞여 오므로 IMAX는 응답에서 거른다 |
| `searchMovScnInfo` | `coCd, siteNo, scnYmd, rtctlScopCd=08` | 극장 + 날짜의 전체 회차 |
| `searchSscnsSchdExistList` | `coCd, siteNo, scnYmd` | 특별관별 회차 수 (아이맥스 `03` 등) |
| `searchLastScnDay` | `coCd` | 전체 마지막 상영일 |

### 회차 응답의 주요 필드

| 필드 | 의미 | 예 |
|---|---|---|
| `movNo`, `movNm` | 영화 번호, 이름 | `30001790`, `듄-파트 3` |
| `scnYmd` | 상영일 | `20261219` |
| `scnsNo`, `scnsNm` | 상영관 번호, 이름 | `018`, `IMAX관` |
| `tcscnsGradCd`, `tcscnsGradNm` | 특별관 등급 | `03`, `아이맥스` |
| `movkndDsplNm` | 상영 포맷 | `IMAX LASER 2D` |
| `scnSseq` | 회차 순번 | `1`~`7` |
| `scnsrtTm`, `scnendTm` | 시작·종료 시각(24시 넘으면 `2530`처럼 표기) | `0700` |
| `stcnt`, `frSeatCnt` | 총 좌석, 잔여 좌석 | `624`, `6` |

용산 IMAX 회차 식별: `siteNo=0013` + (`tcscnsGradCd=03` 또는 `scnsNo=018`). 회차 고유 키: `movNo + scnYmd + scnsNo + scnsrtTm`. `scnSseq`는 상영관의 하루 전체 순번이라 키로 쓰지 않는다(근거: `docs/fixtures.md`).

### 감지 방식 초안 (조회가 허용된다는 전제에서만 유효)

1. 영화마다 `searchSiteScnscYmdListByMov`(IMAX 필터)로 날짜 목록을 조회한다. 새 날짜가 생기면 오픈.
2. 이미 열린 날짜의 추가 회차는 날짜 목록이 바뀌지 않으므로 `searchSchByMov`를 날짜별로 따로 조회해야 한다. 요청 수가 날짜 수에 비례한다.
