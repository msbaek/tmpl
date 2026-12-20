# tmpl 좋은 구현 샘플 확장 — 설계

상태: 승인(2026-12-18). 첫 plan 대상은 Phase 1이다. `[제안]` 표시는 사용자가 정하지 않은 항목에 대한 작성자의 판단이다. 사용자 결정은 §7.1에 모았다.

갱신(2026-12-19): Phase 0 결과(msbaek-tdd 1.53.0)를 §5.2·§6·§7.1·§10에 반영했다. 반영 내용은 설치된 1.53.0의 `references/boundary-identification.md`, `skills/tdd-boundaries/`, `skills/tdd-plan-input/references/example-cart.md`와 대조했다. 이 문서의 '색인'은 `e653b08`에서 '기법 목록'(`docs/technique-catalog.md`, `scripts/verify-catalog.sh`)으로 이름이 변경됐다.

## 1. 의도

AI는 작업 중인 repo의 기존 구현을 모방한다. 기존 구현이 좋으면 좋은 구현이 증폭되고, 나쁘면 나쁜 구현이 증폭된다.
tmpl에 msbaek-tdd 플러그인의 절차·기법이 적용된 구현을 추가해, tmpl을 참고하는 프로젝트가 좋은 구현을 증폭하게 한다.

## 2. Goal / Non-goal / Anti-goal

**Goal**

- G1. `Member.md`가 비워 둔 절차(규칙·예제 검산표, 인수 테스트 셋업, RGB 사이클)가 실제 산출물로 채워진 두 번째 샘플 도메인이 존재한다. 문서 형식은 플러그인 현행 Web App 템플릿(8단계: 앵커 → 인수 셋업 → Walking Skeleton → RGB → JPA → DSL → 적대적 리뷰 → 하드닝 게이트)이다.
- G2. bounded context·aggregate·repository 식별 기준이 플러그인에 정본으로 존재하고, tmpl에 그 기준을 적용한 식별 기록과 코드가 존재한다.
- G3. 두 bounded context에 같은 이름으로 존재하는 model이 코드에 있고, 공유하지 않는 이유가 문서에 있다.
- G4. AI가 tmpl 안에서 기법별 샘플 위치를 찾는 진입 문서(`CLAUDE.md` + 색인)가 존재한다.
- G5. 샘플의 모방 효과를 판정하는 검증 절차가 존재하고 1회 실행 결과가 기록된다.

**Non-goal**

- 리팩토링 skill 19개 전체를 다루지 않는다. 장바구니 구현에서 필요해진 기법만 적용한다.
- 플러그인이 `example-cart.md`에서 제외한 운영 복잡도(수량 제한 3계층, dual-write, 게스트 카트, 세금)를 다루지 않는다.
- 기존 프로젝트의 코드를 수정하지 않는다. 기존 프로젝트는 플러그인과 tmpl GitHub URL로만 참조한다.

**Anti-goal**

- 리팩토링 before 코드를 HEAD의 컴파일 대상 소스에 두지 않는다. 변경 전 형태는 커밋 히스토리에만 존재한다.
- 기법을 보여주려고 요구사항에 없는 코드를 억지로 만들어내지 않는다.
- 플러그인 워크플로우를 실행하지 않고 산출물 형식만 흉내 낸 문서를 작성하지 않는다.

## 3. 사용 방식 (사용자 결정)

| 대상 | 방식 | tmpl이 제공하는 것 |
|---|---|---|
| 신규 프로젝트 | tmpl을 복사해 시작 | 샘플 코드, `CLAUDE.md`, 색인. 샘플 패키지는 실제 코드가 누적된 뒤 삭제 |
| 기존 프로젝트 | 외부 참조 | 플러그인 references가 인용하는 GitHub URL의 정본 코드 |

기존 프로젝트에서는 그 repo의 기존 코드가 모방에 더 크게 작용한다. 주 수단은 플러그인 skill이고 tmpl은 보조 예시다.

복사 방법에 따라 커밋 히스토리가 유지되지 않는다(GitHub template·파일 복사는 커밋이 하나로 합쳐진다). 그래서 다음과 같이 한다 `[제안]`.

- 색인과 샘플 문서의 커밋 참조는 `https://github.com/msbaek/tmpl/commit/<hash>` URL로 작성한다. 복사본에서도 URL은 유효하다. 색인은 `origin/main`에 push된 커밋만 참조한다. `main`의 히스토리는 rebase·squash로 재작성하지 않는다.
- 복사본에는 절차(Red→Green→Blue 순서, `@pending` 해제)가 문서와 URL로만 전달된다. 복사본 자체의 히스토리에는 존재하지 않는다.

## 4. 접근안

| 안 | 내용 | 판정 |
|---|---|---|
| A | 장바구니 도메인을 플러그인 워크플로우(`/tdd web-app` → `/tdd-plan` → `/tdd-rgb`)로 실제 구축 | **채택(사용자 결정)** |
| B | 기법마다 독립된 작은 예제를 두는 카탈로그 | 기각. 적용 맥락과 경계 식별 과정이 전달되지 않는다. 복사 사용 시 삭제할 코드가 증가한다 |
| C | `CLAUDE.md`와 색인만 작성 | 기각. 모방할 코드가 증가하지 않는다. 색인은 A의 Phase 1로 포함한다 |

추가 결정(사용자):

- 경계 식별 기준의 정본은 **플러그인에 먼저** 추가한다. tmpl은 그 기준의 샘플이다.

사용자 요청(형태는 `[제안]`, §5.1):

- 두 bounded context에 공통으로 존재하는 model을 포함해 설명에 사용한다.

## 5. 샘플 도메인

원천: 플러그인 `skills/tdd-plan-input/references/example-cart.md`. 예제 1~7의 수치는 사용자가 확인한 정본이다. `[제안]` 플러그인 repo의 `docs/domain-model-basket-ddp-order.md`(구간 할인·DDP)는 초안 상태이므로 원천으로 사용하지 않는다.

- 합계 계산: 상품 합계 → 쿠폰 할인 → 마일리지 차감 → 배송비 합산. 순수 계산.
- 주문 전환(체크아웃): 주문 생성, 장바구니 상태 전이(`ACTIVE` → `ORDER_CREATED`), 재고 차감이 함께 발생한다. 실패 시 변경이 없다.

### 5.1 경계 후보 `[제안]`

확정은 Phase 2의 식별 기록에서 수행한다. 아래는 출발점이다.

```text
ordering BC                               stock BC
  Cart   (aggregate root)                   Product (aggregate root)
    라인 = (상품 ID, 단가, 수량)                 재고 수량
  Order  (aggregate root)                     isAvailable(quantity)
                                              deduct(quantity)
```

- 공통 model은 "상품"이다. 보여주는 수준은 **표현 차이**다(사용자 결정). ordering에서 상품은 식별자와 라인에 복사된 단가로만 존재하고 행위가 없다. stock에서 상품은 재고를 확인하고 차감하는 aggregate다.
- 작업 근거는 vault `bounded-context-separation-principles.md` 원칙 2다("각 BC는 자신에게 필요한 Product 표현만 가짐"). 원칙 3(같은 이름, 겹치지 않는 메서드)은 다루지 않는다. ordering 쪽 상품에 규칙이 요구하는 행위가 없다.
- `Cart`와 `Order`는 서로를 ID로 참조한다. repository는 aggregate root마다 하나다.
- `member` 패키지는 skeleton 샘플로 유지한다.

### 5.2 체크아웃의 트랜잭션 범위

사용자 결정: **같은 BC 안의 변경은 단일 트랜잭션, BC를 넘는 변경은 eventual consistency.**

§5.1의 경계에 적용한 결과(2026-12-19 갱신). `D<n>`은 플러그인 1.53.0 `skills/tdd-boundaries/references/example-cart-boundaries.md`의 결정 번호다.

```text
POST checkout
  1. stock BC에 재고 조회(읽기)                      -- 부족하면 거부, 변경 없음 (D5)
  2. ordering 트랜잭션 1개:                          -- (D4)
       Cart  ACTIVE -> ORDER_CREATED
       Order 생성
  3. 커밋 후 Spring application event 전달           -- eventual consistency (D6, D10)
       stock 트랜잭션 1개: 주문의 모든 상품을 차감     -- 하나라도 부족하면 전부 차감하지 않는다 (D7)
  4. 차감이 거절되면 Order 취소(보상)                 -- Cart는 ORDER_CREATED 유지 (D8)
```

- 2단계는 한 트랜잭션에서 aggregate 둘(`Cart`, `Order`)을 변경한다. 플러그인 기준 AG-4·AG-5와 다르고 BC-4를 적용한 결과다. 플러그인 기록 예 D4는 이유(같은 BC, "한 장바구니는 한 번만 전환" 불변식)와 버린 대안을 적었다. tmpl의 식별 기록도 "기준과의 차이"에 같은 항목을 적는다.
- 3단계의 stock 트랜잭션은 `Product` 여럿을 변경한다. AG-4·AG-5와 다르다. 플러그인 기록 예 D7의 이유는 "이유 미기록"이다. tmpl의 식별 기록에서 사용자에게 이유를 질문한다.
- `example-cart.md`의 정본 규칙은 1.53.0에서 변경됐다.
  - "성공 시 주문 생성·상태 전이·재고 차감이 함께 발생한다"가 "주문 생성과 상태 전이가 함께, 재고 차감은 주문 생성 후"로 변경됐다.
  - 예제 6은 6a(전환 직후: 주문 생성, `ORDER_CREATED`, 재고 10 유지)와 6b(차감 처리 후 재고 8)로 분리됐다.
  - 불변식 "재고는 음수가 되지 않는다"와 규칙 "전부 차감 또는 전부 거절", "전환 후 차감 시점에 재고가 부족하면 주문을 취소한다"가 추가됐다.
- 사용자 결정(2026-12-19, 플러그인 세션). §7.1의 8~11번이다.
  - 조회 후 차감 시점에 재고가 부족하면 주문을 취소한다. 장바구니는 `ORDER_CREATED`를 유지한다.
  - stock의 `Product`는 재고가 부족하면 차감을 거절한다. 재고는 음수가 되지 않는다.
  - 상품이 둘 이상인 주문에서 일부만 부족하면 전부 차감하지 않는다.
  - 전달 수단은 Spring application event다. 버린 대안은 outbox이고 이유는 기록되지 않았다(D10). 리스너 구성은 Phase 3 plan에서 정한다. 요구사항에 없는 인프라를 추가하지 않는다.
- 남은 미확정과 결정 시점 `[제안]`. 출처는 플러그인 기록 예의 `## 미확정`과 `example-cart.md` §6이다.

  | 미확정 | 결정 시점 | 이유 |
  |---|---|---|
  | 각 BC의 패키지 이름 | Phase 2 | `Cart` Walking Skeleton이 패키지를 필요로 한다 |
  | 같은 상품의 복수 라인 허용 여부, 합계 계산의 HTTP 요청 형상 | Phase 2 | `Cart`의 구조와 합계 계산 API를 정한다(§6 보충) |
  | 재고 차감 이벤트의 허용 지연 | Phase 3 | 예제 6b의 단언 시점이 이 값에 의존한다 |
  | 주문의 상태 이름(생성 직후, 취소, 차감 완료 상태의 존재 여부) | Phase 3 | `Order`는 Phase 3에서 구현한다 |
  | 차감 시점 재고 부족의 예제 수치 3건(차감 거절, 상품 둘 중 하나만 부족, 동시 전환 두 건) | Phase 3 | 사용자가 계산한다(§8) |
  | `Cart`·`Order`의 참조 방향, `Order`의 라인 보유 여부 | Phase 3 | 재고 차감이 한 주문의 모든 상품 수량을 필요로 한다 |
  | D7이 AG-4·AG-5와 다른 이유 | Phase 3 | 위 항목 |
  | 전환 시점의 금액 재계산 여부 | Phase 3 | §6 보충 |

- Phase 2의 경계 식별 기록은 `/tdd-boundaries`의 질의응답으로 작성한다. 플러그인 기록 예의 결정은 출발점이고 tmpl의 기록에서 사용자가 다시 확인한다. Phase 2의 plan은 합계 계산만 다룬다. Phase 3에서 결정할 항목은 기록의 `## 미확정`에 남긴다.
- 경계가 Phase 2 식별 기록에서 달라지면(예: stock을 ordering에 포함) 위 사용자 규칙을 다시 적용한다.
- 같은 단순 이름의 `@Entity` 두 개는 JPA entity name이 충돌할 수 있다. 공통 model을 양쪽에서 클래스로 둘 경우 entity name 지정 방식을 실측해 기록한다.

## 6. 작업 분해

각 Phase는 독립된 plan을 갖는다. 앞 Phase가 완료된 뒤 다음 Phase의 plan을 작성한다.

| Phase | repo | 산출물 | 완료 판정 |
|---|---|---|---|
| 0 (완료, 2026-12-19) | msbaek-claude-plugins | 경계 식별 reference(BC·aggregate·repository 기준). 식별 기록을 생성하는 주체(skill·agent)와 절차. `example-cart.md` 적용 예. 버전 증가 | 기존 Python 테스트 통과. plugin 구조 검증 통과. reference의 각 기준에 공개 출처(저자·제목)가 표기되고 사용자가 출처를 확인. 릴리스 후 로컬 설치본의 버전이 증가한 버전과 일치 |
| 1 | tmpl | `CLAUDE.md`, 기법→파일·커밋 색인, 색인 검증 스크립트, README에 사용 방식·색인 링크 추가(범위 서술은 Phase 2에서 수정, 판정 기준은 유지), `Member.md`를 현행 템플릿 형식으로 이관 | 색인의 모든 경로·커밋 URL이 실제로 존재(스크립트로 확인). 이 시점의 색인은 `member` 샘플만 다룬다 |
| 2 | tmpl | plan-input(합계 계산 범위의 미확정 해소), 경계 식별 기록(`/tdd-boundaries`가 작성하는 `<topic>-boundaries.md`), 합계 계산의 `--full` plan 산출물(도메인 규칙·User Story·Gherkin·unit test 목록·critic 검증), `.feature` + Four Layer, `Cart` Walking Skeleton(실제 DB), 합계 계산 구현(mid 기어) | `./gradlew test` 통과. 합계 계산 시나리오에 `@pending` 없음. `docs/cart-plan-input.md` §2a의 예제 1~5와 P1·P2 수치가 Examples와 일치 |
| 3 | tmpl | plan-input(체크아웃 미확정 해소, 1.53.0 `example-cart.md`의 변경된 규칙 기준), 경계 식별 기록 갱신(§5.2의 Phase 3 미확정), 체크아웃의 `--full` plan 산출물, 체크아웃 구현(mid 기어), stock BC, Spring application event를 사용한 재고 차감과 주문 취소(보상), JPA 완성, 계약 테스트, 적대적 리뷰, 하드닝 게이트 제안 | `./gradlew test` 통과. 예제 6a·6b·7과 차감 실패 규칙(주문 취소, 전부 차감 또는 전부 거절)의 시나리오가 `.feature`에서 green. aggregate root마다 repository 하나(`CartRepository`, `OrderRepository`, `ProductRepository`) |
| 4 | tmpl | 모방 효과 검증 절차와 1회 결과 | 아래 §7 |
| 5 | msbaek-claude-plugins | references에 tmpl 장바구니 코드의 GitHub URL 인용 추가. 실측으로 확인된 차이 반영 | 인용 URL이 모두 존재 |

Phase별 보충 `[제안]`:

- **Phase 0은 별도 설계를 갖는다.** 플러그인 skill·agent 변경을 포함하므로 플러그인 repo에서 따로 brainstorming한다. 이 문서는 Phase 2가 요구하는 것만 정한다: 식별 기준 reference와 식별 기록을 생성하는 절차가 플러그인에 존재해야 한다.
- **Phase 0의 결과(1.53.0)**:
  - 기준의 정본은 `references/boundary-identification.md`다. 기준 ID는 `BC-1`~`BC-4`, `AG-1`~`AG-5`, `RP-1`~`RP-3`다. 식별 기록은 결정마다 기준 ID를 적는다.
  - 식별 기록은 `/tdd-boundaries [plan-input 경로 | 앵커 문서 경로]`가 작성한다. 메인 컨텍스트의 질의응답이고 서브에이전트에 위임하지 않는다. 결정마다 다섯 항목(대상, 적용한 기준, 근거가 된 사실, 버린 대안, 기준과의 차이)을 적는다.
  - 기록 문서의 기본 경로는 plan-input과 같은 폴더의 `<topic>-boundaries.md`다. plan-input과 앵커 문서에는 기록 문서를 가리키는 한 줄만 둔다.
  - `/tdd-plan`은 `web-app` 작업에 repository가 없는 새 aggregate가 필요하고 기록 문서가 없으면 앵커 작성 전(`--full`은 단계 1 전)에 `/tdd-boundaries`를 제안할 수 있다. E-2에서 기록 문서 경로를 `tdd-skeleton-builder`에 전달한다.
  - 완성 예는 `skills/tdd-boundaries/references/example-cart-boundaries.md`(D1~D10)다.
- **식별 기록의 저장 위치**는 앵커 문서가 아닌 별도 문서다. 앵커 문서는 산문 계층을 금지하고, 식별 기록은 버린 대안을 서술해야 한다.
- **출처 표기**: 플러그인과 tmpl은 공개 repo다. 기준의 출처는 공개 원전(저자·제목)으로 표기하고 vault 경로는 표기하지 않는다. vault 노트는 작업 근거로만 사용한다. 원전 확인은 Phase 0에서 수행한다. 이 설계 문서의 vault 노트 이름은 작업 근거 표시다.
- **repository 기준의 작업 근거**는 vault `DAO vs Repository.md`("AGGREGATE 별로 하나의 REPOSITORY")와 `How I write production-ready Spring Boot applications.md`(3계층)다.
- **Phase 2는 `/tdd-plan-input`으로 시작한다.** 순서는 `/tdd-plan-input` → `/tdd-boundaries` → `/tdd-plan --full` → 구현(mid 기어)이다. `example-cart.md` §6의 미확정 중 `Cart`의 구조를 정하는 것(같은 상품의 복수 라인 허용 여부)과 합계 계산의 HTTP 요청 형상(쿠폰·마일리지의 입력 위치)을 사용자가 정한다. 체크아웃에 속하는 미확정(주문 전환 시 금액 기록 여부)은 Phase 3의 plan-input에서 정한다. 예제가 없는 경계의 수치는 사용자가 계산한다.
- **Walking Skeleton은 Phase 2에 포함한다.** 플러그인 web-app 절차가 RGB 전에 실제 HTTP → 실제 DB 관통을 요구한다. Phase 3의 "JPA 완성"은 확장이다.
- **Phase 4의 요청 기능**은 새 aggregate와 repository가 필요한 기능으로 정한다. 기존 aggregate에 필드만 추가하는 기능은 체크리스트 다수를 판정하지 못한다. 구체 기능은 Phase 4 plan에서 정한다.

Phase 2와 Phase 3은 완료 시 색인에 장바구니 항목을 추가하고 Phase 1의 검증 스크립트를 다시 실행한다. 이 재검증은 두 Phase의 완료 판정에 포함한다.

Phase 0과 Phase 1은 서로 의존하지 않는다. Phase 2는 Phase 0의 reference를 사용한다.

Phase 0 → Phase 2 반영 경로:

- tmpl에서 `/tdd-plan`은 설치된 플러그인 cache로 실행된다. 1.53.0이 릴리스됐고(플러그인 repo `origin/main` `7d2e42a`) 로컬 cache에 설치됐다(2026-12-19 확인).
- 플러그인 repo는 공개 repo다. push와 릴리스는 사용자 확인을 받은 뒤 수행한다.
- Phase 0의 산출물 형태는 확정됐다: reference 파일(`references/boundary-identification.md`), skill(`skills/tdd-boundaries/`, 기록 템플릿과 장바구니 적용 예 포함), `example-cart.md` 규칙 변경. 초기 제안의 "`tdd-plan-input` 템플릿 절"은 별도 skill로 변경됐다.

## 7. 승인 조건과 검증 수단

| 승인 조건 | 검증 수단 |
|---|---|
| 샘플이 동작한다 | `./gradlew test` (docker MySQL 필요). 결과를 완료 보고에 포함 |
| 색인이 실제 코드를 가리킨다 | 스크립트로 확인한다. 파일 경로는 working tree에 존재하는지, 커밋 해시는 `git merge-base --is-ancestor <hash> origin/main`이 성공하는지 판정한다 |
| 절차가 tmpl 커밋 히스토리에 존재한다(복사본은 대상 아님) | `git log`에서 unit test 목록의 순서대로 테스트 1개당 커밋 1개가 존재하는지 확인. mid 기어이므로 한 테스트의 Red·Green·Blue는 한 커밋에 포함되고, 단계별 분리는 히스토리에 남지 않는다 |
| 샘플이 모방된다 | tmpl 복사본에서 플러그인 없이 새 subagent에게 기능 1건 추가를 요청한다. 결과를 아래 체크리스트로 판정한다 |

모방 효과 검증의 절차와 한계:

- 기준선(baseline)을 둔다. 같은 요청을 현재 HEAD(`085b8ca`) 복사본과 샘플 추가 후 복사본에 각각 실행해 체크리스트 결과를 비교한다.
- 체크리스트는 두 묶음이다.
  - 기존 항목(`member` 샘플이 이미 보여주는 것): Protocol Driver, Test Data Builder, 포트 + 3계층 repository, 계약 테스트, Controller 트랜잭션 경계, DTO 반환. 기준선에서도 충족될 수 있으므로 효과 판정에 사용하지 않는다. 퇴행 여부만 확인한다.
  - 신규 항목(이번 작업이 추가하는 것): `.feature` + Steps → Protocol Driver 위임, 현행 템플릿 형식의 앵커 문서, aggregate 간 ID 참조, aggregate root마다 repository 하나, BC별 패키지 분리.
- 판정 `[제안]`: 신규 항목의 충족 수가 기준선보다 많으면 "효과 관찰", 같거나 적으면 "효과 미확인"으로 기록한다. 기존 항목이 기준선보다 줄면 퇴행으로 기록한다.
- 1회 실행이므로 통계적 근거가 되지 않는다.
- 이 환경의 subagent는 전역 `CLAUDE.md`와 msbaek-tdd skill 목록을 함께 받는다. "플러그인 없이"를 보장하지 못한다. 기준선 비교로 이 영향을 양쪽에 동일하게 둔다.
- 체크리스트에서 미달한 항목은 색인 또는 샘플의 보완 대상으로 기록한다.

## 7.1 사용자 결정 기록 (2026-12-18)

| # | 결정 | 내용 |
|---|---|---|
| 1 | 사용 방식 | 신규 프로젝트는 복사, 기존 프로젝트는 외부 참조 |
| 2 | 접근안 | A. 장바구니를 플러그인 워크플로우로 실제 구축 |
| 3 | 경계 식별 기준의 정본 | 플러그인에 먼저 추가 |
| 4 | 트랜잭션 범위 | 같은 BC 안은 단일 트랜잭션, BC를 넘으면 eventual consistency (§5.2) |
| 5 | 공통 model | 표현 차이만 보여준다 (§5.1) |
| 6 | `/tdd-plan` 플로우 | `--full` |
| 7 | `/tdd-rgb` 기어 | mid (high에서 변경, 2026-12-18) |
| 8 | 차감 시점 재고 부족 | 주문을 취소한다(보상). 장바구니는 `ORDER_CREATED`를 유지한다 (2026-12-19, §5.2) |
| 9 | 차감 거절 | stock의 `Product`는 재고가 부족하면 차감을 거절한다. 재고는 음수가 되지 않는다 (2026-12-19) |
| 10 | 부분 부족 | 상품이 둘 이상인 주문에서 일부만 부족하면 전부 차감하지 않는다 (2026-12-19) |
| 11 | 이벤트 전달 수단 | Spring application event (2026-12-19, 플러그인 기록 예 D10) |
| 12 | 경계 | ordering(`Cart`, `Order`) + stock(`Product`), repository 3개. BC가 다르면 기본은 이벤트 처리다 (2026-12-19) |

| 13 | Phase 2의 합계 계산 범위 | 쿠폰·마일리지를 포함한다. 같은 날 "loop10과의 비교" 전제로 제외했다가 철회했다. tmpl의 목적은 msbaek-tdd 기법을 보여주는 boilerplate이고 loop10 비교와 무관하다. 쿠폰·마일리지 금액은 합계 계산 요청의 입력값이다 (2026-12-19) |
| 15 | 진행 방식 | 기법을 예시로 보여주는 데 집중한다. 사용자 질문을 최소화하고, skill의 질의응답은 권장안을 적용한 뒤 문서에 "권장안 적용"으로 기록한다 (2026-12-19) |
| 14 | 장바구니 구조와 합계 계산 요청 | 장바구니 안에서 상품은 유일하다. 합계 계산은 저장된 장바구니를 식별자로 조회한다. 결과는 상품 합계·배송비·최종 결제 금액이다. 없는 장바구니는 404, 숫자가 아닌 식별자는 400이다 (2026-12-19, `docs/cart-plan-input.md` §2a) |

| 16 | Phase 3의 이벤트 처리 시점 | 주문 트랜잭션의 커밋 직후 같은 요청 안에서 처리한다. 차감은 별도 트랜잭션이다 (2026-12-20) |
| 17 | 주문의 구성과 상태 | 장바구니 ID, 라인 사본, 상태 `CREATED`·`CONFIRMED`·`CANCELLED`. 금액은 기록하지 않는다 (2026-12-20) |
| 18 | 주문 전환의 경계 예제 | C1~C4 (`docs/cart-plan-input.md` §2b, 2026-12-20) |

8~12번은 플러그인 세션에서 결정됐다. 원문은 플러그인 1.53.0 `example-cart-boundaries.md`의 "사용자 답변"이다.

결정 6·7의 결과:

- `--full`은 tdd-domain-modeler → tdd-example-designer → tdd-test-list → tdd-plan-critic 순서로 진행하고 단계마다 사용자 승인을 받는다.
- mid 기어는 테스트 1개의 Red→Green→Blue가 커밋 1개이고, 사이클마다 사용자 검토가 1회 발생한다. 금액 계산은 폭발 반경(blast radius) high-stakes이므로 기어와 무관하게 적대적 리뷰 대상이다.
- 테스트 순서(Degenerate → General)는 커밋 히스토리와 unit test 목록 문서 양쪽으로 전달된다. Phase 2·3은 사이클마다 검토가 필요하므로 사용자가 참여하는 세션으로 진행한다.

## 8. Constraints

- 플러그인이 폐기한 규약(주석 토글 Fake 스위칭, printer-only 승인, JUnit High Level Test)은 넣지 않는다.
- Spring Boot 3.5.16, Java 25, Gradle을 유지한다. Java는 2026-12-18에 21에서 25로 변경했다(사용자 결정, 개발 기기에 JDK 21이 없다).
- 기대값 수치는 `example-cart.md`의 예제만 사용한다. 예제가 없는 경계 조건은 사용자에게 계산을 요청한다.
- vault 인용은 원문 대조를 마친 문장만 사용한다.
- R/G/B agent가 수행하는 커밋은 플러그인 `references/commit-style.md`를 따른다. 그 외 커밋(문서·설정)은 작은 단위로 하고 body에 Why를 기록한다.

## 9. Failure Conditions

- 샘플 코드가 플러그인 references와 어긋나는데 그 차이가 문서에 기록되지 않았다.
- 식별 기록이 결과만 적고 버린 대안을 적지 않았다.
- `Member.md` 형식 문서의 체크박스가 실제 상태와 다르다.
- 검증 없이 "모방 효과가 있다"고 보고했다.

## 10. Builder에게 남기는 것

- 패키지 이름(`ordering`, `stock`)의 최종 확정. 플러그인 `naming-process`의 패키지 명명 규칙을 적용한다.
- ~~플러그인 reference 파일의 위치와 이름.~~ 확정: `references/boundary-identification.md` (Phase 0).
- 색인 문서의 위치와 형식.
- 적용할 리팩토링 기법의 선택. RGB의 Blue 단계와 `/tdd-tidy` 제안에서 발생한 것만 적용한다.
