# AI와 Pair로 Member를 TDD로 구현하기 (Web App)

> 이 문서는 msbaek-tdd 플러그인의 `/tdd web-app` 템플릿 문서 **샘플**이다. 이 저장소(tmpl)는
> 플러그인이 references로 서술하는 web-app 규약(Walking Skeleton·profile·계약 테스트·
> raw body 승인·Protocol Driver)을 **실행 가능한 코드로 보여주는 정본**이고, 이 문서는
> 그 코드가 절차의 어느 단계에 해당하는지를 표시한다. 새 프로젝트에서는 `/tdd web-app <FQCN>`이
> 이 형식의 빈 문서를 만들고, `/tdd-plan` → `/tdd-rgb`가 체크박스를 채운다.
> 이 문서의 절 구성은 플러그인의 현행 Web App 템플릿(8단계)과 같다.
>
> 체크박스는 **실제 상태**를 반영한다 — 도메인 규칙이 없는 skeleton이라 1·2·4는
> 의도적으로 비어 있다. 7·8의 미수행 사유는 진행 기록에 적었다.

## 전체적인 절차
- [ ] 1. 앵커 작성 (규칙 + 예제 검산표 + 미확정)
- [ ] 2. 인수 테스트 셋업 (.feature + Runner, 미구현은 @pending — .feature가 시나리오의 실행되는 정본)
- [x] 3. Walking Skeleton 구현
- [ ] 4. 테스트 구현 (RGB 사이클 — 각 Green이 자기 시나리오 @pending 해제)
- [x] 5. JPA Repository 완성 (계약 테스트로 InMemory와 동등성 검증)
- [x] 6. DSL 개선 (Steps·Protocol Driver·Test Data Builder)
- [ ] 7. 적대적 리뷰 (high 기어 또는 폭발 반경(blast radius) high-stakes 시 — 5·6을 마친 뒤 실행, diff가 전체 구현을 포함해야 함)
- [ ] 8. 하드닝 게이트 (① CRAP·DRY 분석 → ② /system-wide-refactoring → ③ mutation 대표 파일 1개 — 제안만, 실행은 사용자 결정)

## 규칙

_(없음 — 템플릿은 "id로 회원을 조회한다"는 pass-through만 다룬다. 계산·상태 규칙이 생기면
`tdd-plan-input/references/template.md` 형식으로 여기 채운다.)_

## 예제 (검산표)

_(없음)_

## 미확정

_(없음)_

## 진행 기록

기어: low

미수행 단계:

- 2단계 인수 테스트 셋업 — _(미도입 — Gherkin이 없으므로 `.feature`도 없다. 대표 시나리오는 3단계의 JUnit 관통
  테스트가 대신한다. 도메인 규칙이 생기면 `/cucumber-acceptance`로 셋업하고 `MemberApi`
  Protocol Driver에 Steps를 위임한다.)_
- 4단계 테스트 구현 — _(RGB 사이클 없음)_ 저장소 계약 테스트 목록은 `MemberRepositoryContractTest.java` 상단 `///` 체크리스트가
  정본이다.
- 7단계 적대적 리뷰 — 미수행. 7단계는 high 기어 또는 폭발 반경(blast radius) high-stakes일 때 실행한다. 이 샘플의 기어는 low다. 조회 전용 pass-through는 high-stakes 영역이 아니다.
- 8단계 하드닝 게이트 — 미수행. 이 문서의 이전 판은 7·8단계가 없는 구 템플릿 형식이었다. 저장소에는 하드닝 게이트(CRAP·DRY 분석, `/system-wide-refactoring`, mutation)의 제안이나 실행 기록이 없다.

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

  ```text
  readOnly = false                          readOnly = true
    member = findById(id)                     member = findById(id)
    member.getOrders()   // 로딩 ✅            member.getOrders()   // 로딩 ✅
    member.setName("x")  // 실수               member.setName("x")  // 실수
    commit → UPDATE 실행                       commit → flush 없음
  ```

  쓰기 경로가 생기면 `readOnly`가 가드를 겸하지 못하므로, 명시적 `save()` 규율 + 누출
  회귀 테스트를 경계와 **같은 커밋**에 넣는다.
- 예외는 `web/GlobalExceptionHandler`(`@RestControllerAdvice`) 한 곳 — 404 본문도 raw 승인
- profile: `inMemory`(RGB 빠른 루프) / `!inMemory`(docker MySQL, 기본)
- 관통 확인: p6spy 스타터(`gavlyukovskiy:p6spy-spring-boot-starter:1.12.1`,
  `decorator.datasource.p6spy.enable-logging`) + `spy.properties`의 `PrettySqlFormatter`로
  실행 SQL을 정렬된 형태로 본다. (Boot 4에서는 이 스타터가 조용히 무동작 —
  [c692a4e](https://github.com/msbaek/tmpl/commit/c692a4e)처럼 순정 p6spy + BeanPostProcessor로 감싼다)
- 커밋: [85fc300](https://github.com/msbaek/tmpl/commit/85fc300)(skeleton) · [c692a4e](https://github.com/msbaek/tmpl/commit/c692a4e)(p6spy) · [2c4eded](https://github.com/msbaek/tmpl/commit/2c4eded)(raw 승인) · [f04dfa7](https://github.com/msbaek/tmpl/commit/f04dfa7)(경계·advice)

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

## 배움 로그

- Spring은 테스트 트랜잭션 속성을 테스트 메서드를 선언한 클래스에서 찾는다. 상세는 진행 기록 `5. JPA Repository` 절에 있다.
- 1차 캐시가 round-trip 검증을 가린다. 상세는 진행 기록 `5. JPA Repository` 절에 있다.
