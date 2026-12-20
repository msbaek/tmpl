# tmpl — msbaek-tdd 플러그인 web-app 규약의 실행 가능한 정본

[msbaek-claude-plugins](https://github.com/msbaek/msbaek-claude-plugins)의 msbaek-tdd 플러그인이
references(web-app-skeleton / web-app-persistence / web-app-finish)로 **산문으로 서술하는** web-app 규약을,
이 저장소는 **실행 가능한 Java 코드로 보여준다**. 플러그인 문서와 실측이 어긋나는 지점(어노테이션 위치,
Boot 버전별 동작 등)을 드러내는 실측 장소이기도 하다.

- Spring Boot 3.5.16 · Java 25 · Gradle
- Gradle toolchain은 로컬에 설치된 JDK 25를 사용한다. toolchain 자동 다운로드 저장소는 설정하지 않았다.
- 예제 도메인 1: `GET /members/{id}` 하나만 다루는 Walking Skeleton — 규약을 보여주는 데 필요한 최소 크기
- 예제 도메인 2: 장바구니 합계 계산 `GET /carts/{cartId}/total` — 도메인 규칙이 있는 기능을 8단계 절차 전체로 구현한 샘플
- 예제 도메인 3: 주문 전환 `POST /carts/{cartId}/checkout` — 상태 전이, 두 Bounded Context(`ordering`, `stock`) 사이의 이벤트 처리, 낙관적 잠금을 구현한 샘플

## 실행

```bash
./gradlew test          # docker MySQL 필요 (spring-boot-docker-compose가 compose.yaml로 기동)
```

실제 DB를 사용하는 테스트는 `local` profile(`@ActiveProfiles("local")`)을 사용한다.
`application-local.yaml`이 docker compose 기동, `ddl-auto: update`, p6spy SQL 로깅을 설정한다.
`bootRun`은 `./gradlew bootRun --args='--spring.profiles.active=local'`로 실행한다.
profile 없이 `bootRun`을 실행하면 DataSource 연결 정보가 없어 기동에 실패한다.
기본 설정(`application.yaml`)에는 schema 관리와 SQL 로깅이 없다.
docker compose는 `local` profile에서만 기동한다.

`InMemoryMemberRepositoryTest`는 Spring context를 생성하지 않으므로 docker 없이 실행된다.
`MemberInMemoryApiTest`는 `inMemory` profile의 `@SpringBootTest`다.
`inMemory` profile 테스트는 docker 없이 실행된다.
`application-inMemory.yaml`이 DB 관련 auto-configuration을 제외한다.

Cucumber 인수 테스트(`RunCartCucumberTest`)는 docker MySQL이 필요하다.
docker 없이 실행할 때는 `-PwithoutSuites`로 Cucumber suite를 제외한다.

```bash
./gradlew test --tests '*InMemory*' -PwithoutSuites   # docker 없이 실행
APPROVAL_TESTS_USE_REPORTER=QuietReporter ./gradlew test   # agent·CI: 승인 실패 때 diff 도구를 실행하지 않는다
```

## 사용 방식

| 대상 | 방식 |
|---|---|
| 신규 프로젝트 | 이 저장소를 복사해 시작한다. `CLAUDE.md`와 샘플이 함께 복사된다. |
| 기존 프로젝트 | 플러그인 references가 인용하는 GitHub URL로 이 저장소를 참조한다. |

복사 방법에 따라 커밋 히스토리가 유지되지 않으므로 커밋은 GitHub URL로 참조한다.

## 이 코드가 보여주는 규약

| 규약 | 코드 |
|---|---|
| Walking Skeleton — MockMvc 요청 → 실제 앱 → 실제 docker MySQL의 가장 얇은 슬라이스 | `MemberController` → `MemberRepository`(port) → `MemberRepositoryImpl`(JPA adapter) |
| raw body 승인 테스트 — 재직렬화 없이 wire format 그대로 승인 | `MemberApiTest` + `*.approved.txt` |
| Protocol Driver + Test Data Builder DSL | `MemberApi`, `MemberBuilder` |
| profile 스위칭 — 어댑터를 profile로 교체하고 `inMemory` profile은 DB auto-configuration도 제외 | `@Profile("inMemory")` / `@Profile("!inMemory")`, `application-inMemory.yaml` |
| 저장소 계약 테스트 — JPA·in-memory 어댑터 동등성 | `MemberRepositoryContractTest` + 두 하위 클래스 |
| 영속성 경계 — OSIV off, Controller 트랜잭션 경계, DTO 반환, `readOnly` | `MemberController` 헤더 주석과 `Member.md` 진행 기록의 "3. Walking Skeleton" |
| 테스트 목록은 코드와 같은 파일에 — `///` 체크리스트 | `MemberRepositoryContractTest` 상단 |
| 실행 SQL 관찰 — p6spy + 정렬 포매터. SQL 로깅은 `local` profile에서만 켜진다 | `spy.properties`, `PrettySqlFormatter`, `application-local.yaml` |

장바구니 샘플(`ordering` 패키지)이 추가로 보여주는 규약:

| 규약 | 코드·문서 |
|---|---|
| 요구사항 원천 문서와 경계 식별 기록 | `docs/cart-plan-input.md`, `docs/cart-boundaries.md` |
| 앵커 문서 — 규칙, 예제 검산표, Gherkin, 테스트 목록, 단계별 진행 기록 | `src/test/java/pe/msbaek/tmpl/ordering/CalculateCartTotal.md` |
| 인수 테스트 — `.feature` + Steps → Protocol Driver, Step 안의 raw body 승인 | `calculate-cart-total.feature`, `CartTotalSteps`, `CartTotalApi` |
| RGB 사이클 — 테스트 1개당 커밋 1개(Degenerate → General) | `git log`의 `feat(ordering)`·`test(ordering)` 커밋 |
| 도메인 계산은 도메인 객체에, Spring 없는 단위 테스트 | `Cart.total`, `CartTotal`, `CartTest` |
| 내부 컬렉션의 LAZY 매핑과 `@EntityGraph`, 계약 테스트가 그 설정을 검증 | `Cart`, `CartRepositoryJpa`, `CartRepositoryContractTest` |
| 적대적 리뷰와 그 결과의 처리 | `CalculateCartTotal.md`의 "7. 적대적 리뷰" |

주문 전환 샘플(`ordering`, `stock` 패키지)이 추가로 보여주는 규약:

| 규약 | 코드·문서 |
|---|---|
| 앵커 문서 — 규칙, 예제 검산표, Gherkin, 테스트 목록, critic 검증 반영, 단계별 진행 기록 | `src/test/java/pe/msbaek/tmpl/ordering/CheckOutCart.md` |
| BC 단위 패키지와 BC 사이의 계약 타입 | `stock.StockAvailability`, `ordering.OrderCreated`, `stock.StockDeducted`, `stock.StockDeductionRejected` |
| 상태 전이는 도메인 객체에 | `Cart.checkOut`, `Order.confirm`·`cancel`, `Product.deduct` |
| 한 요청의 트랜잭션 셋 — 커밋 뒤 이벤트 발행, BC마다 자기 트랜잭션 | `CheckOutController`, `CartCheckOut`, `StockDeduction`, `OrderStockResultListener` |
| 낙관적 잠금과 스레드 없는 동시성 테스트 | `Cart`·`Product`의 `@Version`, `CartCheckOutConcurrencyTest`, `ProductOptimisticLockTest`, `StockDeductionConflictTest` |
| 실패 주입으로 원자성 검증 | `CartCheckOutAtomicityTest` |
| 시나리오가 관찰하지 못하는 시점의 관찰 — 테스트용 이벤트 listener | `CheckOutApiTest`의 `AfterCheckOutCommitHook` |
| enum을 문자열 컬럼에 저장 | `CartStatusConverter`, `OrderStatusConverter` |
| Green 예상 테스트의 탐지 확인(틀린 구현 주입) | `CheckOutCart.md`의 진행 기록 4.x |
| 적대적 리뷰가 구조를 변경한 사례 | `CheckOutCart.md`의 "7. 적대적 리뷰" |

파일·커밋 단위 기법 목록은 [`docs/technique-catalog.md`](docs/technique-catalog.md)에 있다.

## 정본 문서

`src/test/java/pe/msbaek/tmpl/ordering/CalculateCartTotal.md` — 8단계 절차 전체(1~8)를 수행한 샘플.

`src/test/java/pe/msbaek/tmpl/ordering/CheckOutCart.md` — 상태 전이와 두 BC에 걸친 기능의 샘플. Walking Skeleton(3단계)은 프로젝트에서 한 번만 수행하므로 이 문서에서는 수행하지 않았다.

`src/test/java/pe/msbaek/tmpl/member/Member.md` — 플러그인의 `/tdd web-app` 템플릿 문서 **샘플**.
플러그인 현행 템플릿의 8단계 절차(앵커 → 인수 셋업 → Walking Skeleton → RGB → JPA → DSL →
적대적 리뷰 → 하드닝 게이트)의 어느 단계가 어느 코드·커밋에 해당하는지 매핑하고, 실측 결과
(예: Spring TestContext가 테스트 트랜잭션 속성을 **메서드를 선언한 클래스**에서 찾는다 —
Boot 3.5.16·4.1.1 동일)를 기록한다. 체크박스는 실제 상태만 반영한다.

## 판정 기준

이 저장소에 무엇을 넣을지는 다른 예제 프로젝트가 아니라 **플러그인 references**로 판정한다.
플러그인이 폐기한 규약(주석 토글 Fake 스위칭, printer-only 승인, JUnit High Level Test 등)은 넣지 않는다.
