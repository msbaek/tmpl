# AI와 Pair로 Member를 TDD로 구현하기 (Web App)

> 이 문서는 msbaek-tdd 플러그인의 `/tdd web-app` 템플릿 문서 **샘플**이다. 이 저장소(tmpl)는
> 플러그인이 references로 서술하는 web-app 규약(Walking Skeleton·profile·계약 테스트·
> raw body 승인·Protocol Driver)을 **실행 가능한 코드로 보여주는 정본**이고, 이 문서는
> 그 코드가 절차의 어느 단계에 해당하는지를 표시한다. 새 프로젝트에서는 `/tdd web-app <FQCN>`이
> 이 형식의 빈 문서를 만들고, `/tdd-plan` → `/tdd-rgb`가 체크박스를 채운다.
> 이 문서의 절 구성은 플러그인의 현행 Web App 템플릿(8단계)과 같다.
>
> 체크박스는 **실제 상태**를 반영한다 — 도메인 규칙이 없는 skeleton이라 1·2·4는
> 의도적으로 비어 있다.

## 전체적인 절차
- [ ] 1. 앵커 작성 (규칙 + 예제 검산표 + 미확정)
- [ ] 2. 인수 테스트 셋업 (.feature + Runner, 미구현은 @pending — .feature가 시나리오의 실행되는 정본)
- [x] 3. Walking Skeleton 구현
- [ ] 4. 테스트 구현 (RGB 사이클 — 각 Green이 자기 시나리오 @pending 해제)
- [x] 5. JPA Repository 완성 (계약 테스트로 InMemory와 동등성 검증)
- [x] 6. DSL 개선 (Steps·Protocol Driver·Test Data Builder)
- [x] 7. 적대적 리뷰 (high 기어 또는 폭발 반경(blast radius) high-stakes 시 — 5·6을 마친 뒤 실행, diff가 전체 구현을 포함해야 함)
- [x] 8. 하드닝 게이트 (① CRAP·DRY 분석 → ② /system-wide-refactoring → ③ mutation 대표 파일 1개 — 제안만, 실행은 사용자 결정)

## 규칙

_(없음 — 템플릿은 "id로 회원을 조회한다"는 pass-through만 다룬다. 계산·상태 규칙이 생기면
`tdd-plan-input/references/template.md` 형식으로 여기 채운다.)_

## 예제 (검산표)

_(없음)_

## 미확정

_(없음)_

## 진행 기록

기어: mid (2026-12-18, 7단계 수정부터)

미수행 단계:

- 2단계 인수 테스트 셋업 — _(미도입 — Gherkin이 없으므로 `.feature`도 없다. 대표 시나리오는 3단계의 JUnit 관통
  테스트가 대신한다. 도메인 규칙이 생기면 `/cucumber-acceptance`로 셋업하고 `MemberApi`
  Protocol Driver에 Steps를 위임한다.)_
- 4단계 테스트 구현 — _(RGB 사이클 없음)_ 저장소 계약 테스트 목록은 `MemberRepositoryContractTest.java` 상단 `///` 체크리스트가
  정본이다.

### 3. Walking Skeleton

- 슬라이스: `GET /members/{id}` → `MemberController` → `MemberRepository`(port) →
  `MemberRepositoryImpl`(JPA adapter) → docker MySQL. 쓰기 API는 인수 조건에 없으므로
  만들지 않고 `@Sql`로 시드한다 (`src/test/resources/sql/members.sql`)
- 승인 대상은 **raw body** (`MemberApiTest.*.approved.txt`) — 재직렬화 없음. id가 시드
  고정값이라 Scrubber 불필요
- 영속성 경계: `open-in-view: false` 명시, 트랜잭션 경계는 Controller
  (`@Transactional(readOnly = true)`), DTO(`MemberResponse`) 매핑을 경계 안에서 종료.
  세 장치는 각각 다른 것을 막는다 — 섞어서 이해하지 않는다:

  | 장치 | 막는 것 | 지금(연관관계 없음) 효과 |
  |---|---|---|
  | DTO 반환 | JSON 직렬화(트랜잭션 밖, `HttpMessageConverter`)가 엔티티의 LAZY 필드에 닿는 것 | **실질 효과 있음** |
  | `@Transactional` | DTO 매핑 중 LAZY 연관(`member.getOrders()`) 접근 시 `LazyInitializationException` — 경계 없으면 `findById` 반환 즉시 detached | 없음 — 제거해도 green. 경계 **위치**를 미리 확정하는 용도 |
  | `readOnly = true` | 조회 중 실수로 바꾼 값이 커밋 시 dirty checking으로 flush되는 것 (FlushMode MANUAL). **LAZY 로딩과는 무관** — true/false 모두 로딩된다 | 없음 — 변경 코드가 없음 |

  `Member`에는 setter가 없다. 아래 예시의 `member.setName("x")`는 쓰기 경로가 생겨 entity가 변경 가능해진 경우를 가정한다.

  ```text
  readOnly = false                          readOnly = true
    member = findById(id)                     member = findById(id)
    member.getOrders()   // 로딩 ✅            member.getOrders()   // 로딩 ✅
    member.setName("x")  // 실수               member.setName("x")  // 실수
    commit → UPDATE 실행                       commit → flush 없음
  ```

  쓰기 경로가 생기면 `readOnly`가 가드를 겸하지 못하므로, 명시적 `save()` 규율 + 누출
  회귀 테스트를 경계와 **같은 커밋**에 넣는다.
- 404는 `web/GlobalExceptionHandler`(`@RestControllerAdvice`)가 만든다. 숫자가 아닌 id의 400은 Spring Boot의 ProblemDetail advice가 만든다. 두 본문은 ProblemDetail 형식이다. 두 본문은 raw 승인한다.
- profile: 실제 DB 실행은 `local` profile을 사용한다(docker compose, `ddl-auto: update`, SQL 로깅). `inMemory`(RGB 빠른 루프)는 DB 관련 auto-configuration을 제외한다. profile이 없으면 docker compose, schema 관리, SQL 로깅이 없다.
- 관통 확인: p6spy 스타터(`gavlyukovskiy:p6spy-spring-boot-starter:1.12.1`,
  `decorator.datasource.p6spy.enable-logging`) + `spy.properties`의 `PrettySqlFormatter`로
  실행 SQL을 정렬된 형태로 본다. SQL 로깅은 `local` profile에서만 켜진다(`application-local.yaml`). (Boot 4에서는 이 스타터가 조용히 무동작 —
  [c692a4e](https://github.com/msbaek/tmpl/commit/c692a4e)처럼 순정 p6spy + BeanPostProcessor로 감싼다)
- 커밋: [85fc300](https://github.com/msbaek/tmpl/commit/85fc300)(skeleton) · [c692a4e](https://github.com/msbaek/tmpl/commit/c692a4e)(p6spy) · [f34e145](https://github.com/msbaek/tmpl/commit/f34e145)(starter 기반 구성과 OSIV 키 위치 정정) · [2c4eded](https://github.com/msbaek/tmpl/commit/2c4eded)(raw 승인) · [f04dfa7](https://github.com/msbaek/tmpl/commit/f04dfa7)(경계·advice)

### 5. JPA Repository

- 포트 `MemberRepository` + 어댑터 `MemberRepositoryImpl`(`@Profile("!inMemory")`,
  `MemberRepositoryJpa`에 위임) / `InMemoryMemberRepository`(`@Profile("inMemory")`)
- 어댑터 이름은 Spring Data 인터페이스가 아니라 **포트** 이름에서 파생 —
  `MemberRepositoryJpaImpl`이면 Spring Data 자동 프래그먼트로 병합돼 순환 의존
- 계약 테스트 `MemberRepositoryContractTest`를 `InMemoryMemberRepositoryTest`(Spring 없음)와
  `MemberRepositoryImplTest`(`@DataJpaTest` + `@AutoConfigureTestDatabase(replace = NONE)`)
  양쪽에서 실행. 계약이 in-memory 어댑터의 참조 노출 버그(Map 객체 그대로 반환)를 잡았다
- **실측(Boot 3.5.16·4.1.1 동일 — Boot 버전 함정이 아니다)**: Spring은 테스트
  트랜잭션 속성을 **테스트 메서드를 선언한 클래스**에서 찾는다. 그래서
  - 자식의 `@DataJpaTest`가 가진 `@Transactional`은 부모에 선언된 계약 메서드에 닿지
    않는다 → 부모의 `NOT_SUPPORTED`를 제거해도 아무 테스트도 red가 되지 않는다(조용함)
  - 반대로 부모에 plain `@Transactional`을 두면 **적용된다** → guard test와 스냅샷 테스트가
    red, round-trip 3개는 green(1차 캐시가 왕복을 가린다)
  그래서 `TestTransaction.isActive() == false`를 직접 단언하는 guard test를 뒀다 —
  round-trip 단언만으로는 이 불변조건을 잠글 수 없다.
  1차 캐시가 검증을 가리는 사례는 `MemberRepositoryImplTest.reloadsFromDatabaseAfterFlushAndClear`가
  **보여준다**(피하는 대신 단언)
- 커밋: [50b942c](https://github.com/msbaek/tmpl/commit/50b942c) · [c8879b9](https://github.com/msbaek/tmpl/commit/c8879b9) · [15afb34](https://github.com/msbaek/tmpl/commit/15afb34)

### 6. DSL 개선

- Protocol Driver `MemberApi` — HTTP 상호작용을 한 곳에. 테스트는 `memberApi().getMember(1L)`
- Test Data Builder `MemberBuilder.aMember()` — 관심 있는 속성만 명시
- 커밋: [9ca1809](https://github.com/msbaek/tmpl/commit/9ca1809)

### 7. 적대적 리뷰

- 이 샘플은 7단계 실행 조건(high 기어 또는 폭발 반경(blast radius) high-stakes)에 해당하지 않는다. 7단계는 저자의 결정으로 실행했다(2026-12-18).
- 리뷰 기준점: `0743146..bd73bc0` diff의 `src/`
- 결과: critical 0건, major 5건, minor 10건
- Minor 중 정정한 항목은 `replace = NONE` 주석, `member.setName(...)` 예시, `MemberInMemoryApiTest`의 profile 차이 주석, `MemberBuilder` 주석, p6spy 커밋 목록의 `f34e145`, `build.gradle`의 중복 `tasks.named('test')` 블록이다. 나머지 Minor는 아래 "처리하지 않은 항목"에 있다.
- 사용자 결정(2026-12-18): M1~M4는 수정한다. M5는 수용한다. Minor는 사실과 다른 주석·문서만 정정한다.

| Major | 지적 | 처리 | 테스트·파일 |
|---|---|---|---|
| M1 | `inMemory` profile이 DataSource를 생성하고 docker MySQL에 의존했다. | 수정 | `application-inMemory.yaml`이 DB 관련 auto-configuration을 제외한다. 테스트 `MemberInMemoryApiTest.inMemoryContextHasNoDataSource`. docker 없는 실행: `DOCKER_HOST=unix:///nonexistent/docker.sock ./gradlew test --tests '*InMemory*' --rerun-tasks`. `DefaultProfileSettingsTest.defaultSettingsDoNotStartDockerCompose`가 compose 비활성을 고정한다. |
| M2 | OSIV off 설정이 적용됐는지 검증하는 테스트가 없었다. | 수정 | `PersistenceBoundaryTest.openEntityManagerInViewIsDisabled` |
| M3 | 오류 응답 본문 형식이 하나가 아니었다. 404는 자체 형식(`{"message":...}`)이었다. 숫자가 아닌 id의 400은 MockMvc에서 빈 본문이었다. | 수정(ProblemDetail로 통일) | `MemberApiTest.returnsBadRequestForNonNumericId`, `DefaultProfileSettingsTest.defaultSettingsEnableProblemDetails` |
| M4 | 개발용 설정(`ddl-auto: update`, p6spy SQL 로깅, docker compose)이 기본 설정에 있었다. | 수정(`local` profile로 분리) | `application-local.yaml`. `DefaultProfileSettingsTest`의 기본 설정 테스트 4개(`defaultSettingsDoNotManageSchema`, `defaultSettingsDoNotLogSql`, `defaultSettingsKeepOsivOff`, `defaultSettingsDoNotStartDockerCompose`). `PersistenceBoundaryTest.localProfileLetsHibernateUpdateSchema` |
| M5 | 테스트와 `bootRun`이 같은 compose MySQL database를 사용한다. 테스트 실행은 개발 DB의 `member` 데이터를 삭제한다. | 수용 | 플러그인 `web-app-skeleton.md`가 `compose.yaml` 하나를 `bootRun`과 테스트가 공유하도록 규정한다. |

- M3의 두 오류 본문은 새 오류 계약이다. 저자가 이 계약을 확정했다(2026-12-19). 400의 `detail`은 Spring의 기본 문구를 그대로 사용한다.
- 두 오류 응답의 content type은 `application/problem+json`이다. `MemberApi`의 오류 helper가 이를 단언한다.
- 승인된 본문:

  ```text
  # MemberApiTest.returnsNotFoundForUnknownId.approved.txt
  {"type":"about:blank","title":"Not Found","status":404,"detail":"회원을 찾을 수 없습니다: id=999","instance":"/members/999"}
  # MemberApiTest.returnsBadRequestForNonNumericId.approved.txt
  {"type":"about:blank","title":"Bad Request","status":400,"detail":"Failed to convert 'id' with value: 'abc'","instance":"/members/abc"}
  ```

처리하지 않은 항목:

- 검증 공백: 계약 테스트의 정리는 `@AfterEach`에서만 실행된다. `MemberApiTest`가 남기는 시드 행은 계약 테스트의 fixture와 같다.
- 검증 공백: 두 저장소 구현은 null id에서 다르게 동작한다(`NullPointerException` 대 JPA 예외).
- 검증 공백: 스냅샷 계약은 identity만 검사한다. `snapshotOf`는 생성자 인자만 복사하므로 생성자 밖에서 추가된 field를 in-memory 어댑터가 누락해도 탐지되지 않는다.
- 검증 공백: 404 경로의 in-memory API 테스트가 없다.
- 검증 공백: `runsOutsideTransaction`은 `InMemoryMemberRepositoryTest`에서 실패할 수 없다(TestContext가 없다).
- 검증 공백: Controller의 `@Transactional(readOnly = true)`를 제거해도 전체 테스트가 통과한다.
- 코드 스멜: `web.GlobalExceptionHandler`가 기능 패키지 `member`를 import한다.
- 코드 스멜: 예외 메시지가 응답 detail로 client에 반환된다.
- 코드 스멜: `MemberRepository.save`와 `InMemoryMemberRepository.clear()`에는 production 호출처가 없다.
- 코드 스멜: `PrettySqlFormatter`는 Hibernate `internal` 패키지에 의존한다. 테스트는 8단계에서 추가했다.
- M1~M4 수정 리뷰: `DefaultProfileSettingsTest`는 정확한 key 철자만 검사한다.
- M1~M4 수정 리뷰: `inMemory` 테스트는 트랜잭션 경계를 검증하지 않는다.
- M1~M4 수정 리뷰: 애플리케이션 handler와 Spring MVC 예외 처리가 처리하지 않는 예외(처리되지 않은 RuntimeException)는 ProblemDetail이 아닌 오류 본문(servlet container의 `/error` dispatch 경로)을 받는다.

### 8. 하드닝 게이트

- 8단계는 제안만 하는 단계다. 이 샘플에서는 저자의 결정으로 실행했다(2026-12-19).
- 도구는 crap4java, dry4java, mutate4java의 jar를 직접 실행했다. 세 도구 모두 Gradle 프로젝트에서 동작했다.
- `.feature`가 없으므로 Gherkin mutation은 대상이 없다.

| 단계 | 명령 | 결과 |
|---|---|---|
| ① DRY 점검 | `java -jar dry4java.jar src` | 중복 후보 0건 |
| ① CRAP 점검 | `java -jar crap4java.jar` | 최고 4.0(`PrettySqlFormatter.formatMessage`, `isDdl`). 임계 8.0을 넘는 메서드 0건 |
| ② 구조 정리 | `/system-wide-refactoring` | ①이 지목한 대상이 없어 실행하지 않았다 |
| ③ mutation | `java -jar mutate4java.jar src/main/java/pe/msbaek/tmpl/config/PrettySqlFormatter.java --max-workers 1` | 1차: 12건 중 8건 생존, 4건은 timeout으로 제거 판정. `PrettySqlFormatterTest` 추가 후 2차: 12건 제거, 생존 0건 |

- 대상 파일은 CRAP 점수가 가장 높은 `PrettySqlFormatter`로 정했다.
- 1차 실행에서 생존한 8건은 이 클래스의 출력을 단언하는 테스트가 없다는 사실을 보여줬다. 실제 DB 테스트는 SQL 로깅의 부수 효과로 이 코드를 실행했을 뿐이다.
- `PrettySqlFormatterTest`는 Spring context 없이 실행된다. 이 테스트는 select 블록, DDL 4종, 6자 미만 문장의 출력 전체를 승인한다. null과 공백 입력은 빈 문자열을 단언한다.
- 2차 실행의 12건 중 4건은 여전히 timeout으로 제거 판정됐다. 이 4건은 식을 null로 바꾸는 mutant 3건(19·20·28행)과 16행의 `||`를 `&&`로 바꾸는 mutant 1건이다. timeout의 원인은 확인하지 않았다.
- mutate4java는 실행 후 대상 소스 파일 끝에 `mutate4java-manifest` 주석을 추가한다. 이 주석은 커밋하지 않았다.
- mutate4java의 worker는 프로젝트 사본에서 전체 테스트를 실행한다. 이 과정에서 `worker-1` compose project의 MySQL container가 새로 생성됐다. 실행 뒤 이 container와 network를 삭제했다.

## 배움 로그

- Spring은 테스트 트랜잭션 속성을 테스트 메서드를 선언한 클래스에서 찾는다. 상세는 진행 기록 `5. JPA Repository` 절에 있다.
- 1차 캐시가 round-trip 검증을 가린다. 상세는 진행 기록 `5. JPA Repository` 절에 있다.
- profile 이름이 `inMemory`라도 auto-configuration을 제외하지 않으면 DataSource auto-configuration이 동작한다. 7단계 수정 전 `inMemory` 테스트는 DataSource를 생성했다. 그때는 docker compose도 기본 설정에서 켜져 있었다. 그래서 compose MySQL이 기동됐다.
- `inMemory` profile에는 TransactionManager가 없다. 그래서 Spring Boot는 트랜잭션 관리를 활성화하지 않는다. Controller의 `@Transactional`은 적용되지 않는다. `inMemory` 테스트는 트랜잭션 경계를 검증하지 않는다.
- diff 도구 reporter(`GenericDiffReporter`)는 첫 실패 실행에서 빈 `.approved.txt`를 생성한다. 응답 본문이 비어 있으면 재실행이 그 빈 파일과 비교해 통과한다. 그래서 재실행 전에 그 파일을 삭제하거나 확인한다.
- p6spy 스타터는 기본값으로 bound value를 포함한 SQL을 로깅한다(`enable-logging` 기본값 true). 그래서 기본 설정이 이 값을 명시적으로 끈다.
- `spring-boot-docker-compose`는 classpath에 있으면 기본으로 활성화된다. 그래서 기본 설정이 끄고 `local` profile이 켠다.
- CRAP 점수가 임계값 아래여도 테스트가 그 코드를 단언한다는 뜻이 아니다. `PrettySqlFormatter`는 coverage 91%였지만 mutation 12건 중 8건이 생존했다.
- mutate4java의 worker는 `local` profile의 docker compose를 별도 project로 기동한다. 실행 전후의 `docker ps`를 비교해 이번 실행이 만든 container만 삭제한다.
