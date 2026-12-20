# CLAUDE.md

## 이 저장소

이 저장소는 msbaek-tdd 플러그인 web-app 규약의 실행 가능한 샘플이다.
새 코드는 기존 샘플과 같은 형태로 구현한다.

## 명령

- `./gradlew test`는 전체 테스트를 실행한다. docker MySQL이 필요하다(spring-boot-docker-compose가 `compose.yaml`로 기동한다).
- 실제 DB를 사용하는 테스트는 `local` profile(`@ActiveProfiles("local")`)을 사용한다. `application-local.yaml`이 docker compose 기동, `ddl-auto: update`, p6spy SQL 로깅을 설정한다.
- `bootRun`은 `./gradlew bootRun --args='--spring.profiles.active=local'`로 실행한다. profile 없이 `bootRun`을 실행하면 DataSource 연결 정보가 없어 기동에 실패한다.
- 기본 설정(`application.yaml`)에는 schema 관리와 SQL 로깅이 없다. docker compose는 `local` profile에서만 기동한다.
- in-memory 어댑터의 계약 테스트(`InMemory*RepositoryTest`)와 도메인 단위 테스트(`CartTest`, `OrderTest`, `ProductTest`, `StockDeductionTest`, `OrderCreatedStockListenerTest`)는 Spring context를 생성하지 않는다. 이 테스트들은 docker 없이 실행된다.
- `MemberInMemoryApiTest`, `CartTotalInMemoryApiTest`, `CheckOutInMemoryApiTest`는 `inMemory` profile의 `@SpringBootTest`다. `inMemory` profile 테스트는 docker 없이 실행된다. `application-inMemory.yaml`이 DB 관련 auto-configuration을 제외한다.
- Cucumber 인수 테스트(`RunCartCucumberTest`)는 docker MySQL이 필요하다. Gradle의 `--tests` 필터는 Cucumber 시나리오를 제외하지 못한다.
- docker 없이 실행할 때는 `-PwithoutSuites`를 추가한다: `./gradlew test --tests '*InMemory*' -PwithoutSuites`. 이 옵션은 Cucumber suite를 제외한다.
- agent와 CI는 `APPROVAL_TESTS_USE_REPORTER=QuietReporter ./gradlew test`로 실행한다. 이 변수가 없으면 ApprovalTests가 승인 실패 때 diff 도구(IntelliJ 등)를 실행한다. 그 프로세스는 종료되지 않고 남을 수 있다.
- `bash scripts/verify-catalog.sh`는 기법 목록의 파일 링크와 커밋 링크를 검증한다. 인자로 다른 markdown 파일을 지정할 수 있다.

## 구현 전에 읽을 것

- [`docs/technique-catalog.md`](docs/technique-catalog.md)는 기법별로 그 기법을 보여주는 파일과 도입 커밋을 나열한다.
- 구현하려는 기능에 해당하는 기법의 파일을 먼저 읽는다.
- 기법 목록에 샘플이 없는 기법은 기법 목록의 "아직 샘플이 없는 것" 절을 따른다.

## 규칙

- 패키지는 기능 단위다(`member`). 계층 단위 패키지를 만들지 않는다. Bounded Context가 식별됐으면 패키지는 BC 단위다(`ordering`, `stock`. `docs/cart-boundaries.md`).
- BC 사이에는 계약 타입만 import한다. 계약 타입은 원시 타입만 주고받는다(`stock.StockAvailability`, `ordering.OrderCreated`, `stock.StockDeducted`, `stock.StockDeductionRejected`). 다른 BC의 엔티티와 repository를 import하지 않는다.
- 다른 BC의 데이터 변경은 이벤트로 요청한다. 이벤트는 요청하는 쪽의 트랜잭션이 커밋된 뒤 발행한다(`CheckOutController`). listener는 `@EventListener`이고 자기 BC의 트랜잭션에서 실행한다(`OrderCreatedStockListener`, `OrderStockResultListener`).
- `@TransactionalEventListener(AFTER_COMMIT)` 안에서 새 트랜잭션을 열지 않는다. 그 시점에는 앞 트랜잭션의 connection이 반납되지 않아 요청 하나가 connection 2개를 사용한다. listener 안의 예외도 로그로만 남는다(`CheckOutCart.md`의 "7. 적대적 리뷰").
- 횡단 관심사는 기능 패키지 밖에 둔다. 샘플에서는 `config`(`PrettySqlFormatter`)와 `web`(`GlobalExceptionHandler`)이 여기에 해당한다.
- repository는 포트 + `Impl` + Spring Data 인터페이스의 세 타입으로 구성한다. 어댑터 이름은 포트 이름에서 파생한다.
- 구현 전환은 profile로 한다. `@TestConfiguration` 주석 토글을 사용하지 않는다.
- 한 요청이 트랜잭션 하나이면 Controller 메서드가 트랜잭션 경계다(`CartTotalController`). 한 요청이 둘 이상의 트랜잭션을 차례로 실행하면 트랜잭션마다 별도 bean의 메서드를 경계로 둔다(`CartCheckOut`, `StockDeduction`). 이 경우 Controller 메서드는 트랜잭션이 아니다(`CheckOutController`).
- Controller는 엔티티를 반환하지 않고 DTO를 반환한다.
- 동시 요청으로 위반될 수 있는 불변식은 `@Version` 낙관적 잠금으로 보호한다(`Cart`, `Product`). 충돌은 요청에서는 409로 응답하고, 이벤트 처리에서는 거절로 처리한다.
- 동시성 테스트는 스레드를 사용하지 않는다. 포트의 테스트용 decorator가 읽기 직후에 경쟁 트랜잭션을 커밋한다(`CartCheckOutConcurrencyTest`, `StockDeductionConflictTest`).
- enum 필드는 `AttributeConverter`로 문자열 컬럼에 저장한다(`CartStatusConverter`). `@Enumerated`는 허용 값 목록을 스키마에 만든다. `ddl-auto: update`는 enum 값이 추가돼도 그 목록을 갱신하지 않는다.
- 기존 테이블에 추가하는 NOT NULL 컬럼에는 컬럼 기본값을 둔다(`@ColumnDefault`. `Cart.status`, `Cart.version`).
- 도메인 규칙(계산, 불변식, 상태 전이)은 Controller가 아니라 도메인 객체에 둔다(`Cart.total`, `Cart.checkOut`, `Product.deduct`). Controller는 요청 값 검증, 조회, 도메인 객체 호출, 응답 매핑만 한다.
- 도메인 계산은 Spring 없이 실행되는 단위 테스트로 검증할 수 있어야 한다(`CartTest`).
- 기능의 external behavior는 `.feature` 시나리오로 검증한다. Steps는 파싱과 위임만 하고 SUT 호출은 Protocol Driver에 둔다(`CartTotalSteps`, `CartTotalApi`, `CheckOutSteps`, `CheckOutApi`).
- 기대값 수치는 앵커 문서의 예제 검산표에 있는 값만 사용한다(`CalculateCartTotal.md`, `CheckOutCart.md`). 예제가 없는 수치는 사람이 확인한 뒤 추가한다.
- API 테스트는 Protocol Driver(`MemberApi`, `CartTotalApi`)로 호출하고 raw body를 승인한다.
- in-memory 어댑터를 사용하는 API 테스트는 Test Data Builder(`MemberBuilder`, `CartBuilder`)로 데이터를 시드한다.
- DB를 사용하는 API 테스트는 인수 조건에 쓰기 API가 없으면 `@Sql`로 데이터를 시드한다.
- 인수 조건에 없는 API를 억지로 만들어내지 않는다.
- 테스트의 시드와 관찰을 위해 프로덕션 포트에 메서드를 추가하지 않는다. 포트로 할 수 없는 시드와 관찰은 테스트 쪽 `JdbcTemplate`으로 한다(`CheckOutApi.orderCountOf`, `ensureNoStock`).
- id를 지정하는 엔티티의 행은 실행 사이에 DB에 남는다. 테스트마다 고유한 고정 id를 사용하고 시드 전에 그 행을 삭제한다(`CheckOutApi.seedStock`).
- 프로덕션 변경 없이 통과하는 확인 테스트는 틀린 구현을 주입해 실패하는지 확인한 뒤 커밋한다(`CheckOutCart.md`의 진행 기록).
- 리팩토링 이전 버전의 코드를 HEAD에 별도 파일이나 주석 처리된 블록으로 남기지 않는다.

## 이 저장소를 복사해 시작한 프로젝트

- 샘플 패키지(`member`, `ordering`, `stock`)는 실제 코드가 누적된 뒤 삭제한다. `ordering`과 `stock`은 계약 타입으로 서로 의존하므로 함께 삭제한다.
- 샘플 패키지를 삭제할 때 기법 목록의 해당 행도 삭제한다.
- 샘플 패키지를 삭제할 때 `web/GlobalExceptionHandler`에서 그 패키지의 예외 처리도 삭제한다(`member`는 `MemberNotFoundException`, `ordering`은 `CartNotFoundException`, `NegativeAmountException`, `CheckOutRejectedException`). `OptimisticLockingFailureException`의 처리는 샘플 패키지에 속하지 않으므로 유지한다.
- `ordering` 패키지를 삭제할 때 `docs/cart-plan-input.md`, `docs/cart-boundaries.md`, `src/test/resources/pe/msbaek/tmpl/ordering/`, `src/test/resources/sql/carts.sql`, `cart-with-line.sql`도 삭제한다.
- 기법 목록의 커밋 URL은 원본 저장소(msbaek/tmpl)를 가리킨다.
- GitHub template·파일 복사처럼 커밋 히스토리를 유지하지 않는 복사로 시작한 프로젝트는 원본 저장소의 커밋을 포함하지 않는다.
- 이 경우 `origin/main`은 없거나 그 프로젝트 자신의 히스토리다.
- 이 경우 `scripts/verify-catalog.sh`의 `commit_prefix`를 그 프로젝트의 GitHub 커밋 URL 접두사로 변경한다.
- 변경 후 원본 저장소의 커밋 URL은 외부 URL로 간주되어 검사하지 않는다.
- `scripts/verify-catalog.test.sh`의 커밋 관련 케이스는 원본 저장소의 커밋 `85fc300`에 의존한다. 복사본에서는 그 프로젝트의 커밋으로 변경한다.
- 파일 검사는 커밋 히스토리와 무관하게 유효하다.

## 샘플을 추가·변경할 때

- 판정 기준은 플러그인 references다. 다른 예제 프로젝트를 판정 기준으로 사용하지 않는다.
- 샘플을 추가·이동·삭제한 커밋이 `origin/main`에 반영된 뒤 기법 목록을 갱신하고 `bash scripts/verify-catalog.sh`를 실행한다.
