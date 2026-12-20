# Phase 2 — 장바구니 합계 계산 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking. 이 plan의 Task는 사용자 질의응답과 단계별 승인을 포함한다. subagent에 Task 전체를 위임하지 않는다.

**Goal:** `./gradlew test`가 통과하고, 합계 계산 시나리오에 `@pending`이 없으며, `.feature` Examples의 수치가 `docs/cart-plan-input.md` §2a의 예제 1~5·P1·P2와 일치한다. 경계 식별 기록 문서가 존재하고 모든 결정의 다섯 항목이 채워져 있다.

**Architecture:** msbaek-tdd 1.53.0의 skill을 `/tdd-plan-input` → `/tdd-boundaries` → `/tdd web-app` → `/tdd-plan --full` → `/tdd-rgb --gear=mid` 순서로 실행한다. 클래스 이름, 패키지 이름, HTTP 형상, unit test 목록은 그 skill의 산출물이 정한다. 이 plan은 실행 순서, 산출물 경로, 단계 사이의 통과 조건(gate), 검증 명령을 정한다.

**Tech Stack:** Spring Boot 3.5.16, Java 25, Gradle, docker MySQL(OrbStack), Cucumber(`/cucumber-acceptance`가 의존성을 추가한다), ApprovalTests 24.17.0, msbaek-tdd 1.53.0.

**Spec:** `docs/superpowers/specs/2026-12-18-good-implementation-samples-design.md` (§5, §6 Phase 2, §7, §7.1, §8, §9)

## Global Constraints

- 기대값 수치는 `docs/cart-plan-input.md` §2a의 예제 1~5·P1·P2·B1~B3만 사용한다. 정본은 앵커 문서 `src/test/java/pe/msbaek/tmpl/ordering/CalculateCartTotal.md`의 `## 예제 (검산표)`다.
- 진행 방식(2026-12-19 사용자 지시): 사용자 질문을 최소화한다. skill의 질의응답과 단계별 승인은 권장안을 적용하고 문서에 "권장안 적용"으로 기록한다. 수치 정본은 사용자가 확인한 예제만 사용한다.
- 원천은 설치된 플러그인의 `~/.claude/plugins/cache/msbaek-claude-plugins/msbaek-tdd/1.53.0/skills/tdd-plan-input/references/example-cart.md`다.
- 이 Phase의 구현 범위는 합계 계산이다. 주문 전환, `Order`, stock BC, 이벤트는 구현하지 않는다(Phase 3).
- 요구사항에 없는 API·클래스·인프라를 억지로 만들어내지 않는다(spec §2 Anti-goal, `CLAUDE.md` 규칙).
- `/tdd-plan`은 `--full`, `/tdd-rgb`는 `--gear=mid`다(spec §7.1의 6·7번). mid 기어는 테스트 1개의 Red→Green→Blue가 커밋 1개다.
- 금액 계산은 폭발 반경(blast radius) high-stakes다. 기어와 무관하게 적대적 리뷰 1회를 수행한다(spec §7.1).
- 리팩토링 이전 버전의 코드를 HEAD에 별도 파일이나 주석 처리된 블록으로 남기지 않는다.
- 플러그인이 폐기한 규약(주석 토글 Fake 스위칭, printer-only 승인, JUnit High Level Test)을 넣지 않는다(spec §8).
- 패키지는 기능 단위다. repository는 포트 + `Impl` + Spring Data 인터페이스의 세 타입이다. Controller가 트랜잭션 경계이고 DTO를 반환한다(`CLAUDE.md` 규칙).
- 실제 DB 테스트는 `@ActiveProfiles("local")`을 사용한다.
- 작업 브랜치는 `samples/phase2-cart-total`이다. `main`에 직접 커밋하지 않는다. merge는 사용자 확인 후 수행한다. push는 사용자가 수행한다.
- R/G/B agent의 커밋은 플러그인 `references/commit-style.md`를 따른다. 그 외 커밋은 temp 파일 → `git commit -F <file>` → 삭제로 수행한다. heredoc과 `git add -A`를 사용하지 않는다.
- 기법 목록에는 `origin/main`에 반영된 커밋만 적는다.
- 생성 markdown 문체: 전문 용어, 한 문장에 사실 하나. '억지로 만들어내다', '사용하다'를 사용한다. vault 경로를 표기하지 않는다(공개 repo).

## Review Focus

1. 플러그인 workflow를 실행하지 않고 산출물 형식만 흉내 낸 문서가 생성된다(spec §2 Anti-goal) → Task 1~4의 각 gate가 skill의 자체 점검 통과와 사용자 승인을 요구한다.
2. AI가 계산한 수치가 `.feature` 또는 unit test의 기대값이 된다 → Task 4 Step 4와 Task 7 Step 2가 Examples의 수치를 원천 예제 번호와 대조한다.
3. 경계 식별 기록에 사용자가 말하지 않은 버린 이유가 채워진다(spec §9) → Task 2 Step 3이 "버린 대안"의 각 이유를 사용자 답변과 대조한다.
4. 합계 계산 Phase에서 `Order`·stock 코드가 생성된다 → Task 7 Step 3이 패키지와 클래스 목록을 범위와 대조한다.
5. 앵커 문서의 체크박스가 실제 상태와 다르다(spec §9) → Task 7 Step 4가 체크박스와 `git log`를 대조한다.

---

## File Structure

| 파일 | 책임 | 생성 주체 |
|---|---|---|
| `docs/cart-plan-input.md` | 요구사항 원천 문서. 합계 계산과 주문 전환의 규칙·예제·미확정 | `/tdd-plan-input` (Task 1) |
| `docs/cart-boundaries.md` | 경계 식별 기록. 결정, 버린 대안, 기준과의 차이 | `/tdd-boundaries` (Task 2) |
| `src/test/java/pe/msbaek/tmpl/<package>/<Class>.md` | 앵커(템플릿) 문서. 8단계 체크박스 | `/tdd web-app` (Task 3), `/tdd-plan --full` (Task 4) |
| `src/test/resources/**/<name>.feature`, Runner, Steps, Protocol Driver | 인수 테스트 Four Layer | `/cucumber-acceptance` (Task 5) |
| `src/main/java/pe/msbaek/tmpl/<package>/**` | `Cart` aggregate, Controller, repository 세 타입, 합계 계산 | `tdd-skeleton-builder` (Task 5), R/G/B agent (Task 6) |
| `build.gradle` | Cucumber 의존성 추가 | `/cucumber-acceptance` (Task 5) |
| `README.md`, `CLAUDE.md`, `docs/technique-catalog.md` | 범위 서술과 기법 목록 갱신 | Task 8 |

`<package>`는 Task 2에서, `<Class>`는 Task 3에서 사용자가 확정한다. 이후 Task는 확정된 값을 사용한다.

---

### Task 1: plan-input 작성

**Files:**
- Create: `docs/cart-plan-input.md`

**Interfaces:**
- Consumes: 플러그인 `example-cart.md`(1.53.0)
- Produces: `docs/cart-plan-input.md`. §1 TDD 유형 = `web-app`. §6에서 합계 계산의 미확정이 해소된 상태

- [x] **Step 1: 브랜치를 생성한다**

Run: `git switch -c samples/phase2-cart-total main`
Expected: `Switched to a new branch 'samples/phase2-cart-total'`

- [x] **Step 2: `/tdd-plan-input`을 실행한다**

인자는 플러그인 `example-cart.md`의 절대 경로다. 저장 경로는 `docs/cart-plan-input.md`를 제안한다.
문서는 합계 계산과 주문 전환을 모두 포함한다(경계 식별이 §2b를 필요로 한다).
플러그인 문서의 템플릿 설명(인용 블록, "tdd-plan 소비 매핑", 용어집의 일반 설명)을 옮길지는 skill 절차를 따른다.

- [x] **Step 3: 합계 계산의 미확정을 사용자가 결정한다**

이 Phase에서 결정할 항목(spec §5.2 표):

| 항목 | 원천 위치 |
|---|---|
| TDD 유형 = `web-app` (spec §6 Phase 2가 Walking Skeleton을 요구한다. 확인만 받는다) | §6-3 |
| 같은 상품의 복수 라인 허용 여부 | §6-1 |
| 합계 계산의 HTTP 요청 형상(쿠폰·마일리지의 입력 위치, 장바구니 식별 방법) | spec §6 보충 |
| 예제가 없는 합계 계산 경계 조건의 처리(예제 추가 또는 제외). 수치는 사용자가 계산한다 | §4 |

주문 전환의 미확정(§6-2, §6-4, §6-5, §6-6)은 §6에 남긴다. 결정 시점은 Phase 3이다.

- [x] **Step 4: gate — skill의 자체 점검이 통과했는지 확인한다**

Run: `grep -c "예제 [1-5] " docs/cart-plan-input.md; grep -n "20,000\|2,000\|3,000" docs/cart-plan-input.md | head`
Expected: 예제 1~5(원천)와 예제 P1·P2(Phase 2)가 존재한다. 사용자가 확인하지 않은 수치가 없다.

- [x] **Step 5: 커밋한다**

`git add docs/cart-plan-input.md` → 메시지 `docs(cart): plan-input을 작성한다`. body에 이 Phase에서 결정한 항목과 Phase 3으로 넘긴 항목을 적는다.

### Task 2: 경계 식별 기록 작성

**Files:**
- Create: `docs/cart-boundaries.md`
- Modify: `docs/cart-plan-input.md` (상단의 기록 문서 경로 한 줄, 승인된 규칙 변경)

**Interfaces:**
- Consumes: `docs/cart-plan-input.md`, 플러그인 `references/boundary-identification.md`
- Produces: `docs/cart-boundaries.md`의 `## 결과` 표. `Cart`가 속한 BC의 **패키지 이름**(이후 Task의 `<package>`)

- [x] **Step 1: `/tdd-boundaries docs/cart-plan-input.md`를 실행한다**

메인 컨텍스트에서 질의응답으로 진행한다. 서브에이전트에 위임하지 않는다.
플러그인 기록 예(`example-cart-boundaries.md` D1~D10)의 결정을 선택지의 출발점으로 제시하고 사용자가 다시 확인한다(spec §5.2).
기존 `member` 패키지는 결과 표에 `(기존)`으로 표시한다.

- [x] **Step 2: Phase 2에서 확정할 항목을 확인한다**

- 각 BC의 패키지 이름. 플러그인 `/naming-process`의 패키지 명명 규칙을 적용한다(spec §10).
- D4(한 트랜잭션에서 `Cart`·`Order` 변경)의 AG-4·AG-5와의 차이 기록.
- D7이 AG-4·AG-5와 다른 이유. 사용자가 답하지 않으면 "이유 미기록"으로 두고 `## 미확정`에 남긴다.

Phase 3 항목(허용 지연, 주문 상태 이름, 차감 실패 예제 수치, 참조 방향, `Order`의 라인 보유)은 `## 미확정`에 남긴다.

- [x] **Step 3: gate — 기록을 점검한다**

Run: `grep -c "^### D" docs/cart-boundaries.md; grep -c "버린 대안:" docs/cart-boundaries.md; grep -c "기준과의 차이:" docs/cart-boundaries.md`
Expected: 세 값이 같다.

추가 확인(읽어서 판정):
- "버린 대안"의 각 이유가 이 세션의 사용자 답변 또는 원천 문서에 있다.
- `## 결과` 표의 aggregate root 수와 repository 수가 같다.
- `Cart`의 패키지 칸이 `미확정`이 아니다.

- [x] **Step 4: 커밋한다**

`git add docs/cart-boundaries.md docs/cart-plan-input.md` → 메시지 `docs(cart): 경계 식별 기록을 작성한다`.

### Task 3: 템플릿 문서 생성

**Files:**
- Create: `src/test/java/pe/msbaek/tmpl/<package>/<Class>.md`, `<Class>Test.java`

**Interfaces:**
- Consumes: Task 2의 `<package>`
- Produces: 앵커(템플릿) 문서 경로. 이후 Task의 `<anchor>`

- [x] **Step 1: 대상 클래스 이름을 사용자가 확정한다**

`/tdd web-app`의 FQCN은 use case 이름이다(플러그인 예: `com.example.basket.CreateShoppingBasket`). 합계 계산 use case의 클래스 이름을 `AskUserQuestion`으로 묻는다. 후보는 plan-input §3의 용어로 구성한다.

- [x] **Step 2: `/tdd web-app pe.msbaek.tmpl.<package>.<Class>`를 실행한다**

Expected: 템플릿 문서와 빈 테스트 클래스가 생성된다. 문서 형식이 `member/Member.md`와 같은 8단계다.

- [x] **Step 3: 컴파일을 확인한다**

Run: `./gradlew compileTestJava`
Expected: `BUILD SUCCESSFUL`

커밋은 Task 4의 첫 단계 커밋에 포함한다.

### Task 4: `/tdd-plan --full`

**Files:**
- Modify: `<anchor>`

**Interfaces:**
- Consumes: `docs/cart-plan-input.md`, `docs/cart-boundaries.md`, `<anchor>`
- Produces: 승인된 도메인 규칙·User Story, Gherkin 초안, unit test 목록(Degenerate → General 순서)

- [x] **Step 1: `/tdd-plan <anchor> --full`을 실행한다. 요구사항 원천으로 `docs/cart-plan-input.md`를 제시한다**

범위는 합계 계산이다. 주문 전환은 이 plan의 User Story에 포함하지 않는다.
`<anchor>` 상단에 `경계 기록: docs/cart-boundaries.md` 줄이 있는지 확인한다.

- [x] **Step 2: 단계 1(tdd-domain-modeler) → 사용자 승인 → 커밋**
- [x] **Step 3: 단계 2(tdd-example-designer) → 사용자 승인 → 커밋**

- [x] **Step 4: gate — Gherkin Examples의 수치를 원천과 대조한다**

Examples의 각 행에 대해 (입력, 기대 최종 금액)을 `docs/cart-plan-input.md` §2a의 예제와 대조한 표를 사용자에게 제시한다.
Expected: 모든 행이 예제 번호 또는 Task 1 Step 3에서 사용자가 계산한 예제를 가리킨다. 출처 없는 행이 0건이다.

- [x] **Step 5: 단계 3(tdd-test-list) → 사용자 승인 → 커밋**
- [x] **Step 6: tdd-plan-critic 검증. critical·major 발견은 해당 단계 agent를 다시 호출해 반영하고 재검증한다**

Expected: critic 결과에 critical·major가 0건이다. 수용한 minor는 `<anchor>`에 기록한다.

### Task 5: 인수 테스트 셋업과 Walking Skeleton

**Files:**
- Create: `.feature`, Runner, Steps, Protocol Driver, `Cart` entity, Controller, repository 세 타입, in-memory 어댑터
- Modify: `build.gradle`, `<anchor>`

**Interfaces:**
- Consumes: Task 4의 승인된 Gherkin 초안 전문, `docs/cart-boundaries.md`
- Produces: `@pending` 시나리오가 있는 `.feature`. 실제 HTTP → 실제 DB를 관통하는 슬라이스 1개

- [x] **Step 1: E-1 — `/cucumber-acceptance`에 승인된 Gherkin 초안 전문을 전달한다**

Expected: 합계 계산 시나리오가 `@pending`으로 등록된다. `./gradlew test`가 통과한다(pending은 실패로 집계되지 않는다).

- [x] **Step 2: E-2 — `tdd-skeleton-builder`에 위임한다. prompt에 `docs/cart-boundaries.md` 경로를 포함한다**

슬라이스는 Gherkin 시나리오 중 가장 단순한 것(빈 장바구니, 예제 4)을 기본 후보로 사용자에게 확인받는다.
repository 이름은 기록의 `CartRepository`를 사용한다. 타입 구성은 `member`의 `MemberRepository`·`MemberRepositoryImpl`·`MemberRepositoryJpa`·`InMemoryMemberRepository`와 같다.

- [x] **Step 3: 인수 조건에 쓰기 API가 없으면 `@Sql`로 데이터를 시드한다**

장바구니에 라인을 담는 API는 plan-input에 있을 때만 구현한다. 없으면 `src/test/resources/sql/`의 스크립트로 시드한다(`CLAUDE.md` 규칙).

- [x] **Step 4: 검증한다**

Run: `./gradlew test --rerun-tasks`
Expected: `BUILD SUCCESSFUL`. 기존 28건이 통과한다. skeleton 시나리오 1건이 실제 DB(`local` profile)에서 통과한다.

### Task 6: RGB 사이클 (mid 기어)

**Files:**
- Modify: Task 5가 생성한 파일, `<anchor>`

**Interfaces:**
- Consumes: Task 4의 unit test 목록
- Produces: unit test 목록의 모든 항목이 통과하는 구현. 테스트 1개당 커밋 1개

- [x] **Step 1: `/tdd-rgb <anchor> --gear=mid`를 실행한다**

- [x] **Step 2: unit test 목록의 항목마다 Red → Green → Blue → 커밋 → 사용자 검토를 반복한다**

목록의 순서를 변경하지 않는다. 사이클 중 발견한 새 테스트는 목록에 추가한 뒤 진행한다.
Blue 단계와 `/tdd-tidy`가 제안한 리팩토링 기법만 적용한다(spec §10).

- [x] **Step 3: 시나리오가 green이 되면 그 시나리오의 `@pending`을 해제한다**

- [x] **Step 4: 검증한다**

Run: `./gradlew test --rerun-tasks && grep -rn "@pending" src/test/resources | grep -v "^$" ; git log --oneline main..HEAD`
Expected: `BUILD SUCCESSFUL`. 합계 계산 `.feature`에 `@pending`이 0건이다. unit test 목록의 항목 수만큼 RGB 커밋이 목록 순서로 존재한다.

### Task 7: 적대적 리뷰와 범위 점검

**Files:**
- Modify: 리뷰 발견에 따라 결정

**Interfaces:**
- Consumes: `git diff main...HEAD`
- Produces: 리뷰 발견 목록과 각 발견의 처리(수정 / 수용 + 이유)가 `<anchor>`에 기록된 상태

- [x] **Step 1: `adversarial-reviewer` agent에 `git diff main...HEAD`의 리뷰를 요청한다**

발견은 실행으로 확인한 뒤 문서에 적는다. Major 이상은 실패하는 테스트를 먼저 작성하고 수정한다. 수용하는 발견은 사용자가 결정한다.

- [x] **Step 2: `.feature` Examples를 예제 1~5·P1·P2와 다시 대조한다**

Expected: Examples의 모든 최종 결제 금액이 예제 1~5·P1·P2의 값이고 green이다.

- [x] **Step 3: 범위를 점검한다**

Run: `git diff --stat main...HEAD -- src/main; grep -rln "Order\|stock\|Stock\|ApplicationEvent" src/main || true`
Expected: `Order` class, stock 패키지, 이벤트 코드가 없다. plan-input에 없는 endpoint가 없다.

- [x] **Step 4: `<anchor>`의 체크박스를 `git log`와 대조한다**

Expected: 체크된 항목마다 대응하는 커밋이 있다. 수행하지 않은 단계(JPA 완성, 계약 테스트, 하드닝 게이트)는 체크되지 않았고 "Phase 3"으로 표시됐다.

### Task 8: 진입 문서와 기법 목록 갱신

**Files:**
- Modify: `README.md`, `CLAUDE.md`, `docs/technique-catalog.md`, `.claude/plans/2026-12-19-good-implementation-samples/INDEX.md`

**Interfaces:**
- Consumes: `origin/main`에 반영된 Task 1~7의 커밋 hash

- [x] **Step 1: `README.md`의 범위 서술과 `CLAUDE.md`의 규칙·샘플 패키지 서술에 장바구니를 추가한다**

`CLAUDE.md`의 "샘플 패키지(`member`)" 문장들에 새 패키지를 추가한다. 커밋한다.

- [ ] **Step 2: 사용자에게 검토와 `main` merge 확인, push를 요청한다**

- [ ] **Step 3: push 후 기법 목록을 갱신한다**

"아직 샘플이 없는 것"에서 인수 테스트, 도메인 규칙이 있는 RGB 사이클, 경계 식별 기록을 삭제하고 표에 행을 추가한다. 경계 식별 기록 행의 플러그인 정본은 `boundary-identification.md`다.

Run: `bash scripts/verify-catalog.sh`
Expected: `0 failed`

- [ ] **Step 4: `INDEX.md`의 Phase 표와 "다음 할 일"을 갱신하고 저널에 기록한다**

---

## 실행 기록 (2026-12-20)

- Task 1~7과 Task 8 Step 1을 완료했다. 브랜치 `samples/phase2-cart-total`, `main`보다 43 커밋 앞선다. push하지 않았다.
- 검증: `APPROVAL_TESTS_USE_REPORTER=QuietReporter ./gradlew test --rerun-tasks` 68건 통과. docker 없는 실행(`--tests '*InMemory*' --tests '*CartTest' -PwithoutSuites`) 18건 통과. `bash scripts/verify-catalog.sh` 0 failed.
- plan과 달라진 점:
    - 사용자 지시로 질의응답과 단계별 승인을 최소화했다. 권장안을 적용한 항목은 각 문서에 "권장안 적용"으로 표시했다.
    - 기대값 예제는 1~5, P1·P2에 B1~B5가 추가됐다(사용자가 수치를 확인했다). 정본은 앵커 문서의 예제 검산표다.
    - RGB 구현 순서는 17항목이고 적대적 리뷰가 2항목(B4·B5)을 추가했다.
    - Task 7의 적대적 리뷰가 금액 계산의 위치를 지적해 계산을 `Cart.total`로 옮겼다(`/system-wide-refactoring`).
- 남은 것: Task 8 Step 2(`main` merge 확인, push는 사용자), Step 3(push 뒤 기법 목록 갱신), Step 4.
