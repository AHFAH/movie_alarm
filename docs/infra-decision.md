# 클라우드·DB 결정 (확정: 2026-12-10)

## 결정

| 항목 | 결정 |
|---|---|
| 클라우드 | Oracle Cloud Always Free, 홈 리전 **서울** |
| VM | Ampere A1(Arm) 한 대, **1 OCPU / 6GB**로 시작 (무료 한도는 합계 2 OCPU / 12GB) |
| DB | 같은 VM에 **MySQL(Docker)**, JPA 유지 |
| 대안 | A1을 끝내 못 만들면 Oracle E2 Micro(1GB) + SQLite. SQLite 의존성은 그때 다시 확인받는다 |

서비스 의도 문서의 기준("RAM 2GB 이상이면 같은 VM에 MySQL, 1GB급이면 SQLite")에 따른 결과다.

## 비교 (2026-12-10 조사)

| 후보 | 사양 | 기간 | 리전 | 걸리는 점 |
|---|---|---|---|---|
| **Oracle A1** | 합계 2 OCPU / 12GB | 무기한 | 홈 리전(서울 가능) | 한가한 VM 회수 규칙, 홈 리전 자원 부족 |
| Oracle E2 Micro | 1GB, 1/8 OCPU, 2대 | 무기한 | 홈 리전 | 메모리 작음 |
| Google e2-micro | 1GB | 무기한 | 미국 3곳(us-west1, us-central1, us-east1) | 무료 범위에 외부 IP 언급 없음(블로그는 IPv4 월 약 3.65달러라고 함, 미확인) |
| AWS | 크레딧 최대 200달러 | 6개월 | 어디든 | 이후 과금 |
| Azure B1s | 1GB | 12개월 | 어디든 | 이후 과금 |

AWS·Azure는 기한이 있어 계속 운영하는 서비스에 맞지 않는다. Google은 1GB에 미국 리전뿐이다. Oracle A1은 무기한이고 메모리가 넉넉하며 국내 리전을 쓸 수 있다.

## 위험과 대응

### 한가한 VM 회수
Oracle 공식 문서: 7일 동안 다음이 **모두** 맞으면 한가한 것으로 보고 회수할 수 있다.
- CPU 사용률 95번째 백분위 < 20%
- 네트워크 사용률 < 20%
- 메모리 사용률 < 20% (A1만)

이 서비스는 CPU·네트워크를 거의 쓰지 않아 앞의 두 조건은 맞을 가능성이 높다.
→ VM을 1 OCPU / 6GB로 작게 잡는다. Spring + MySQL의 평소 메모리가 20%(1.2GB)를 넘으면 회수 조건에 들지 않는다. **배포 후 실제 메모리 사용률을 확인한다.**

Pay As You Go로 바꾸면 회수되지 않는다는 글이 있으나 공식 문서에는 그런 내용이 없어 근거로 삼지 않는다. (업그레이드해도 Always Free 한도 안은 과금하지 않는다는 점은 공식 문서에 있다.)

### 홈 리전 자원 부족
A1 생성 시 "out of host capacity"가 날 수 있다(공식 문서 안내). 다른 가용 도메인 시도, 시간 두고 재시도. 홈 리전은 가입 후 바꿀 수 없으므로 서울로 가입한다.

### 기타
- 가입 시 본인 확인용 카드 등록이 필요하다.
- Always Free 자원은 홈 리전에서만 만들 수 있다. 블록 스토리지는 부트 볼륨 포함 합계 200GB.

## 나중에 정할 것
- 테스트용 DB(실패 중인 `contextLoads` 해결): DB 코드를 쓸 때 정한다. 새 의존성이므로 확인 후 추가.

## 출처
- Oracle Always Free 공식 문서: https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm
- Google Cloud Free Tier 공식 문서: https://docs.cloud.google.com/free/docs/free-cloud-features
- Google E2 머신 유형: https://docs.cloud.google.com/compute/docs/general-purpose-machines
- AWS Free Tier 변경 공지(2025-07): https://aws.amazon.com/about-aws/whats-new/2025/07/aws-free-tier-credits-month-free-plan/
- Azure 무료 계정 VM: https://azure.microsoft.com/en-us/free/virtual-machines
- Oracle 무료 한도 축소(2026) 관련 글: https://unixgaming.org/oracle-cloud-free-tier-vs-aws-gcp-game-servers-2026/
- GCP 무료 VM 추가 비용 글: https://dev.to/controlcloud/gcps-free-vm-still-bills-usd-365-a-month-of-ipv4-usd-300-of-balanced-disk-and-the-wrong-region-iod
