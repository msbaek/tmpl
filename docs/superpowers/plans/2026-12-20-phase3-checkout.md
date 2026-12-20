# Phase 3 — 주문 전환(체크아웃)과 stock BC Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking. Phase 2 plan(`2026-12-19-phase2-cart-total.md`)의 "실행 기록"과 같은 방식으로 진행한다.

**Goal:** `./gradlew test`가 통과하고, 주문 전환 시나리오(예제 6a·6b·7·C1~C4)에 `@pending`이 없다. aggregate root `Cart`·`Order`·`Product`마다 repository가 하나다. 재고 차감은 stock BC가 주문 생성 커밋 후 Spring application event로 처리하고, 차감이 거절되면 주문이 취소된다.

**Architecture:** ordering BC(`pe.msbaek.tmpl.ordering`: `Cart`, `Order`)와 stock BC(`pe.msbaek.tmpl.stock`: `Product`)로 나눈다. 주문 전환은 ordering 트랜잭션 하나에서 `Cart`를 `ORDER_CREATED`로 바꾸고 `Order`를 생성한다. 커밋 직후 같은 요청 안에서 stock이 별도 트랜잭션으로 주문의 모든 상품을 차감하거나 전부 거절한다. 거절되면 ordering이 `Order`를 `CANCELLED`로 바꾼다. 두 BC는 서로의 클래스를 공유하지 않는다.

**Tech Stack:** Spring Boot 3.5.16, Java 25, Gradle, docker MySQL, Cucumber 7.20.1, ApprovalTests 24.17.0, msbaek-tdd 1.53.0.

**Spec:** `docs/superpowers/specs/2026-12-18-good-implementation-samples-design.md` (§5.1, §5.2, §6 Phase 3, §7.1의 8~18번). 규칙과 예제: `docs/cart-plan-input.md` §2b. 경계 결정: `docs/cart-boundaries.md` D1~D15.

## Global Constraints

- 기대값은 `docs/cart-plan-input.md` §2b의 예제 6a·6b·7·C1~C4만 사용한다. 예제가 없는 결과는 사용자가 확인한 뒤 추가한다.
- 경계 결정 D1~D15를 따른다. 결정과 다른 구현이 필요하면 기록 문서의 "기준과의 차이"를 먼저 갱신한다.
- stock BC는 ordering의 클래스(`Cart`, `Order`, `CartLine`)를 import하지 않는다. ordering은 stock의 `Product`를 import하지 않는다. BC 사이의 계약(재고 조회, 차감 요청과 결과)은 이름과 위치를 Red 단계에서 정하고 앵커 문서에 기록한다.
- 주문은 금액을 기록하지 않는다. 주문 전환 요청은 쿠폰·마일리지를 받지 않는다.
- 장바구니에 담는 API, 주문 조회 API, 재고 변경 API는 인수 조건에 없다. 억지로 만들어내지 않는다. 시나리오의 Given과 Then은 Protocol Driver가 repository 포트 또는 테스트 인프라(`JdbcTemplate`)로 처리한다.
- `/tdd-plan`은 `--full`, `/tdd-rgb`는 `--gear=mid`다. 테스트 1개의 Red·Green·Blue가 커밋 1개다.
- 상태 전이와 재고 차감은 데이터 변경이다(폭발 반경 high-stakes). 완료 시 적대적 리뷰 1회를 실행한다.
- 도메인 규칙은 도메인 객체에 둔다(`CLAUDE.md`). Controller는 요청 값 검증, 조회, 도메인 객체 호출, 응답 매핑만 한다. 둘 이상의 aggregate를 조율하는 흐름을 어디에 둘지는 RGB의 첫 사이클에서 정하고 근거를 기록한다.
- Walking Skeleton은 수행하지 않는다. 프로젝트에서 한 번만 수행하고 이미 수행했다(사용자 지시, 2026-12-20).
- 모든 Gradle 실행에 `APPROVAL_TESTS_USE_REPORTER=QuietReporter`를 붙인다. docker 없는 실행은 `-PwithoutSuites`를 추가한다.
- 문서를 스크립트로 편집할 때 절 제목은 라인 시작(`\n## 제목\n`)으로만 찾는다. 본문 문장 안에 같은 문자열이 있다.
- subagent의 보고를 받은 뒤 diff와 테스트를 메인 세션이 직접 확인한다.
- 사용자 질문을 최소화한다. 권장안을 적용한 항목은 문서에 "권장안 적용"으로 표시한다. 수치와 결과의 정본 확인만 묻는다.
- 작업 브랜치는 `samples/phase3-checkout`이다. merge는 사용자 확인 후, push는 사용자가 수행한다.
- 커밋 메시지는 temp 파일 → `git commit -F`. heredoc과 `git add -A`를 사용하지 않는다. `.claude/`와 `*.received.txt`를 커밋하지 않는다.

## Review Focus

1. 주문 생성은 커밋됐는데 재고 차감 처리 중 예외가 발생한다 → 주문이 `CREATED`로 남는지, 요청의 응답이 무엇인지를 Task 3이 규칙으로 정하고 Task 5가 테스트한다.
2. 같은 장바구니에 전환 요청이 두 번 온다 → 두 번째는 거부되고 주문이 하나만 존재한다(예제 C4). Task 5.
3. 일부 상품만 차감된다 → 예제 C3이 모든 상품의 재고 유지를 단언한다. Task 5.
4. stock이 ordering의 타입에 의존한다 → Task 7 Step 3이 import를 점검한다.
5. 6a의 중간 상태(전환 직후 재고 유지)를 검증하지 않고 넘어간다 → Task 3이 검증 방법(재고 차감 처리를 분리 실행하는 시나리오)을 정한다.

---

## File Structure

| 파일 | 책임 | 생성 주체 |
|---|---|---|
| `docs/cart-plan-input.md` §2b, `docs/cart-boundaries.md` | 규칙·예제·경계 결정 (2026-12-20 갱신 완료) | 완료 |
| `src/test/java/pe/msbaek/tmpl/ordering/<Class>.md` | 주문 전환의 앵커 문서 | Task 1, 2 |
| `src/test/resources/pe/msbaek/tmpl/ordering/<name>.feature`, Steps, Protocol Driver | 주문 전환 인수 테스트 | Task 3 |
| `src/main/java/pe/msbaek/tmpl/ordering/**` | `Cart`의 상태, `Order`, `OrderRepository` 세 타입, 전환 Controller | Task 4, 5 |
| `src/main/java/pe/msbaek/tmpl/stock/**` | `Product`, `ProductRepository` 세 타입, 차감 처리 | Task 4, 5 |
| `README.md`, `CLAUDE.md`, `docs/technique-catalog.md` | 진입 문서와 기법 목록 | Task 8 |

---

### Task 1: 템플릿 문서 생성

- [x] **Step 1: `/tdd web-app pe.msbaek.tmpl.ordering.CheckOutCart`를 실행한다** (클래스 이름은 권장안 적용)

템플릿 문서 상단에 `경계 기록: docs/cart-boundaries.md`와 `요구사항 원천: docs/cart-plan-input.md (§2b 주문 전환)`을 적는다. 기어는 mid다. 빈 테스트 클래스는 만들지 않는다(Phase 2에서 빈 클래스를 삭제했다).

- [x] **Step 2: 커밋한다**

### Task 2: `/tdd-plan --full`

- [x] **Step 1: 단계 1(tdd-domain-modeler)** — 규칙과 예제는 plan-input §2b에서 옮긴다. 새 수치를 만들지 않는다. HTTP 형태, 거부 응답의 상태 코드처럼 원천에 없는 것은 "확인 필요"로 받는다.
- [x] **Step 2: 메인이 "확인 필요"를 처리한다** — 원천의 용어와 기존 샘플로 정할 수 있는 것은 권장안을 적용한다. 결과의 정본만 사용자에게 확인한다. 커밋한다.
- [x] **Step 3: 단계 2(tdd-example-designer)** — 6a의 중간 상태와 C2·C3을 검증하는 시나리오의 형태를 정한다. 커밋한다.
- [x] **Step 4: gate — Examples를 예제 6a·6b·7·C1~C4와 대조한다**
- [x] **Step 5: 단계 3(tdd-test-list)** — RGB 순서(Degenerate → General)와 Red 예상·Green 예상 표시. 커밋한다.
- [x] **Step 6: tdd-plan-critic** — critical·major가 0건이 될 때까지 반영하고 재검증한다.

### Task 3: 인수 테스트 셋업

- [x] **Step 1: `/cucumber-acceptance`** — 모든 시나리오는 `@pending`. 승인 Step은 `NamerWrapper`를 사용한다(Phase 2의 `CartTotalSteps`와 같은 방식).
- [x] **Step 2: 검증** — `APPROVAL_TESTS_USE_REPORTER=QuietReporter ./gradlew test --rerun-tasks` 통과, 기존 68건 유지. dry-run으로 undefined step이 없음을 확인한다. 승인 Step은 실행해 본 적이 없다는 사실을 진행 기록에 적는다.

### Task 4: Walking Skeleton — 수행하지 않는다

Walking Skeleton은 프로젝트에서 한 번만 수행한다(사용자 지시, 2026-12-20). 이 저장소는 `member`와 `ordering`(합계 계산)에서 이미 수행했다. HTTP → 앱 → 실제 DB의 관통 경로, profile 구조, 영속성 경계는 확정돼 있다.

- 앵커 문서의 절차 3번은 "수행하지 않음(프로젝트에서 이미 수행)"으로 표시한다.
- skeleton이 정하던 것 중 이 기능에 새로 필요한 결정(`Order`와 stock의 영속성 매핑, BC 사이의 호출 위치, aggregate 둘을 조율하는 흐름의 위치)은 RGB의 첫 사이클이 실패하는 테스트와 함께 정하고 진행 기록에 적는다. 영속성 경계 규칙은 `CalculateCartTotal.md`의 "3. Walking Skeleton" 표를 따른다.

### Task 5: RGB 사이클 (mid 기어)

- [x] **Step 1: 테스트 목록의 항목마다 Red → Green → Blue → 커밋 → 메인의 diff 검토를 반복한다**
- [x] **Step 2: 검증** — `.feature`에 `@pending` 0건. 전체 테스트 통과. 테스트 목록의 항목 수만큼 커밋이 목록 순서로 존재한다.

### Task 6: 계약 테스트와 DSL

- [x] **Step 1: `OrderRepository`와 `ProductRepository`의 계약 테스트를 JPA와 in-memory 양쪽에서 실행한다** — `CartRepositoryContractTest`와 같은 형태. 실패 주입으로 각 테스트가 공허하지 않음을 확인한다.
- [x] **Step 2: Test Data Builder와 `inMemory` profile의 API 테스트를 추가한다**
- [x] **Step 3: 검증** — 전체 테스트 통과. docker 없는 실행 통과.

### Task 7: 적대적 리뷰와 범위 점검

- [x] **Step 1: `adversarial-reviewer`에 Phase 3의 diff 리뷰를 요청한다** — 지적은 실행으로 재현한다. Major 이상은 실패하는 테스트를 먼저 작성하고 수정한다. 수용은 사용자가 결정한다.
- [x] **Step 2: Examples를 예제 6a·6b·7·C1~C4와 다시 대조한다**
- [x] **Step 3: BC 의존을 점검한다**

Run: `grep -rn "import pe.msbaek.tmpl.ordering" src/main/java/pe/msbaek/tmpl/stock; grep -rn "import pe.msbaek.tmpl.stock.Product" src/main/java/pe/msbaek/tmpl/ordering`
Expected: stock이 ordering의 aggregate 타입을 import하지 않는다. ordering이 `Product`를 import하지 않는다. BC 사이의 계약 타입만 예외이고 앵커 문서에 기록돼 있다.

- [x] **Step 4: 앵커 문서의 체크박스를 `git log`와 대조한다**
- [x] **Step 5: 하드닝 제안** — CRAP·DRY, 가장 복잡한 파일 1개의 mutation(도구가 timeout으로만 판정하면 직접 주입으로 확인한다).

### Task 8: 진입 문서와 기법 목록

- [x] **Step 1: `README.md`와 `CLAUDE.md`에 주문 전환과 stock BC를 반영한다** — BC 사이의 의존 규칙, 이벤트 처리 규칙, 샘플 패키지 삭제 시 함께 삭제할 것.
- [ ] **Step 2: 사용자에게 `main` merge 확인과 push를 요청한다**
- [ ] **Step 3: push 뒤 기법 목록을 갱신한다** — "아직 샘플이 없는 것"의 "둘 이상의 aggregate에 걸친 상태 전이와 BC 사이의 이벤트 처리"를 삭제하고 행을 추가한다. `bash scripts/verify-catalog.sh`.
- [ ] **Step 4: 인계 문서(`INDEX.md`)와 저널을 갱신한다**

## 실행 기록 (2026-12-20)

- Task 1~7과 Task 8의 Step 1을 수행했다. 상세는 앵커 문서 `src/test/java/pe/msbaek/tmpl/ordering/CheckOutCart.md`의 `## 진행 기록`에 있다.
- 테스트 목록은 28항목으로 확정했고(critic 3회), 적대적 리뷰에서 4항목을 추가해 32항목이다.
- plan과 달라진 것: (1) enum 매핑을 `AttributeConverter`로 정했다(사용자 결정). (2) 적대적 리뷰 뒤 이벤트 처리 구조를 "전환 커밋 뒤 Controller가 발행"으로 바꿨다(사용자 결정). (3) Task 7 Step 5의 하드닝 도구는 실행하지 않고 제안만 했다.
- 마지막 검증: 전체 134건 통과, docker 없는 실행 44건 통과.
- 남은 것: Task 8의 Step 2~4(`main` merge 확인, push, 기법 목록 갱신, 인계 문서).
