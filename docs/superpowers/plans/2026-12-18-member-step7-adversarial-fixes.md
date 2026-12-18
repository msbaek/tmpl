# member 샘플 7단계 — 적대적 리뷰 지적 수정 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** `member` 샘플의 적대적 리뷰(2026-12-18) Major M1~M4가 실패 테스트와 함께 수정되고, M5가 수용 사유와 함께 `Member.md`에 기록된다. `./gradlew test`가 통과하고, `inMemory` profile 테스트는 docker 없이 통과한다.

**Architecture:** 설정을 세 층으로 분리한다. `application.yaml`은 모든 환경에 공통인 값만 갖는다. `application-local.yaml`은 개발·테스트용 값(docker compose, `ddl-auto`, SQL 로깅)을 갖는다. `application-inMemory.yaml`은 DB 관련 auto-configuration을 제외한다. 오류 응답은 Spring의 ProblemDetail로 통일한다.

**Tech Stack:** Spring Boot 3.5.16, Java 25, Gradle, JUnit 5, ApprovalTests, MockMvc.

**Spec:** `docs/superpowers/specs/2026-12-18-good-implementation-samples-design.md` (§7 승인 조건). 플러그인 정본: msbaek-tdd `skills/tdd-plan/references/web-app-skeleton.md`, `skills/tdd-rgb/references/adversarial-review.md`.

## Global Constraints

- 기어는 mid다. 지적 1건당 커밋 1개(실패 테스트 + 수정)다. 각 Task는 실패를 먼저 확인하고 그 출력을 보고에 포함한다.
- 사용자 결정(2026-12-18): M1·M2·M3·M4 수정, M5 수용. M3은 ProblemDetail로 통일. M4는 `local` profile. Minor는 사실과 다른 주석·문서만 정정.
- 인수 조건에 없는 API를 억지로 만들어내지 않는다. 쓰기 API를 추가하지 않는다.
- `@TestConfiguration` 주석 토글을 사용하지 않는다. 구현 전환은 profile로 한다.
- 실제 DB 테스트는 docker MySQL(Spring Boot Docker Compose)을 사용한다. H2 등 embedded DB를 추가하지 않는다.
- 테스트 이름은 영어 camelCase, `@DisplayName`은 한국어다(기존 형식). 코드 주석은 영어다.
- 수정이 틀리게 만드는 문서(`README.md`, `CLAUDE.md`, 주석)는 같은 커밋에서 수정한다.
- 문서 문체: 한 문장에 사실 하나, "~한다 / ~하지 않는다", '지어내다' 금지('억지로 만들어내다'), '사용한다'('쓴다' 금지), 링크 title 금지, code span 안에 링크 문법 금지.
- `docs/technique-index.md`는 이 plan에서 변경하지 않는다. 새 커밋이 `origin/main`에 반영된 뒤 갱신한다.
- 커밋: 현재 브랜치(`samples/member-hardening`)에만. push하지 않는다. `git add -A` 금지. 메시지는 temp 파일 + `git commit -F`. 커밋 형식은 `<type>(member): <한국어 제목>`과 bullet 2~4줄.
- 전체 검증 명령: `./gradlew test`(docker 실행 필요). docker 없는 검증: `DOCKER_HOST=unix:///nonexistent/docker.sock ./gradlew test --tests '<pattern>'`.

## Review Focus

1. `local` profile을 활성화하지 않고 앱을 기동한다 → `ddl-auto`가 적용되지 않고 SQL 로깅이 꺼져 있어야 한다(Task 3의 테스트).
2. `inMemory` profile에서 DataSource가 생성된다 → docker 없이 실패한다(Task 2의 테스트와 `DOCKER_HOST` 검증).
3. `open-in-view` 키가 잘못된 위치로 이동한다 → OSIV가 켜진다(Task 1의 테스트).
4. 숫자가 아닌 id 요청 → 400과 ProblemDetail 본문이어야 한다(Task 4의 승인 테스트).
5. `inMemory` profile에서 Controller의 `@Transactional`이 TransactionManager 없이 호출된다 → 200을 반환해야 한다(Task 2의 기존 API 테스트).

---

### Task 1 (M2): OSIV off를 테스트로 고정

**Files:**
- Create: `src/test/java/pe/msbaek/tmpl/PersistenceBoundaryTest.java`

- [ ] **Step 1: 테스트 작성.** `@SpringBootTest` 클래스. 테스트 `openEntityManagerInViewIsDisabled`(`@DisplayName("OSIV가 꺼져 있다 — OpenEntityManagerInViewInterceptor bean이 없다")`): `assertThat(context.getBeanNamesForType(OpenEntityManagerInViewInterceptor.class)).isEmpty()`. 클래스 상단 `///` 주석(영어)에 이 테스트가 존재하는 이유를 적는다: 키가 `spring.jpa.hibernate.open-in-view`로 잘못 들어가 무시된 채 전체 테스트가 통과한 구간이 있었다(커밋 `85fc300`~`f34e145`).
- [ ] **Step 2: 실패 재현.** `application.yaml`의 `open-in-view: false`를 임시로 `hibernate:` 아래로 들여쓰기해 테스트를 실행한다. 실패 출력을 기록한다. 파일을 원래대로 복원하고 `git diff --stat`로 `application.yaml`이 변경되지 않았음을 확인한다.
- [ ] **Step 3: 통과 확인.** `./gradlew test --tests '*PersistenceBoundaryTest'` → 통과.
- [ ] **Step 4: 커밋.** `test(member): OSIV off 설정이 실제로 적용됐는지 테스트로 고정한다`

**Output Format:** 테스트 파일 1개, Step 2의 실패 출력, Step 3의 통과 출력.
**Failure Conditions:** 실패 재현 없이 통과만 확인했다. `application.yaml`이 변경된 채 커밋됐다.

---

### Task 2 (M1): `inMemory` profile에서 DB 의존 제거

이 Task를 M4보다 먼저 수행한다. M4가 docker compose 설정을 `local` profile로 옮기면 `inMemory` context는 DataSource 연결 정보를 얻지 못해 기동에 실패한다.

**Files:**
- Create: `src/main/resources/application-inMemory.yaml`
- Modify: `src/test/java/pe/msbaek/tmpl/member/MemberInMemoryApiTest.java`
- Modify: `README.md`, `CLAUDE.md`

- [ ] **Step 1: 실패 테스트 추가.** `MemberInMemoryApiTest`에 `inMemoryContextHasNoDataSource`(`@DisplayName("inMemory profile에는 DataSource가 없다")`): `assertThat(context.getBeanNamesForType(DataSource.class)).isEmpty()`.
- [ ] **Step 2: 실패 확인.** `./gradlew test --tests '*MemberInMemoryApiTest'` → 새 테스트가 실패한다(DataSource bean이 존재한다). 출력을 기록한다.
- [ ] **Step 3: `application-inMemory.yaml` 작성.** `spring.docker.compose.enabled: false`와 `spring.autoconfigure.exclude`로 DataSource·JPA·Spring Data JPA repository·p6spy decorator auto-configuration을 제외한다. 제외할 클래스의 FQCN은 Boot 3.5.16과 p6spy starter 1.12.1의 실제 클래스명으로 확인한다.
- [ ] **Step 4: TransactionManager 부재 확인.** `MemberController.get`의 `@Transactional(readOnly = true)`가 TransactionManager 없이 200을 반환하는지 기존 테스트 `servesSameEndpointBackedByInMemoryAdapter`로 확인한다. **실패하면 대체 bean을 추가하지 않고 BLOCKED로 보고한다.** 선택지(no-op TransactionManager bean, 경계를 다른 계층으로 이동 등)는 사용자가 정한다.
- [ ] **Step 5: docker 없는 통과 확인.** `DOCKER_HOST=unix:///nonexistent/docker.sock ./gradlew test --tests '*InMemory*'` → `MemberInMemoryApiTest` 2건과 `InMemoryMemberRepositoryTest` 5건 통과. 출력을 기록한다. 이어서 `./gradlew test` 전체 통과(17건: 기존 15 + Task 1의 1 + 이 Task의 1).
- [ ] **Step 6: 주석·문서 수정.** `MemberInMemoryApiTest` 상단 주석의 "profile 값이 유일한 차이" 서술을 실제 차이(profile, 시드 방식: `@Sql` 대 `repository.save`)에 맞춘다. `README.md`와 `CLAUDE.md`의 "`MemberInMemoryApiTest`는 docker가 필요하다" 서술을 "`inMemory` profile 테스트는 docker 없이 실행된다"로 수정하고 근거(`application-inMemory.yaml`이 DB 관련 auto-configuration을 제외한다)를 1문장으로 적는다.
- [ ] **Step 7: 커밋.** `fix(member): inMemory profile에서 DB와 docker 의존을 제거한다`

**Output Format:** Step 2 실패 출력, Step 5의 두 실행 출력, 제외한 auto-configuration 목록과 확인 방법.
**Failure Conditions:** docker 없는 실행을 확인하지 않았다. TransactionManager 문제를 대체 bean으로 우회했다. `MemberRepositoryJpa`나 `Member` entity를 profile 때문에 변경했다.

---

### Task 3 (M4): 개발용 설정을 `local` profile로 분리

**Files:**
- Modify: `src/main/resources/application.yaml`
- Create: `src/main/resources/application-local.yaml`
- Modify: `src/test/java/pe/msbaek/tmpl/member/MemberApiTest.java`, `MemberRepositoryImplTest.java`, `src/test/java/pe/msbaek/tmpl/TmplApplicationTests.java`, `PersistenceBoundaryTest.java`(Task 1). `MemberInMemoryApiTest`는 변경하지 않는다
- Create: `src/test/java/pe/msbaek/tmpl/DefaultProfileSettingsTest.java`
- Modify: `README.md`, `CLAUDE.md`

**Interfaces:**
- Produces: profile 이름 `local`. `application.yaml`에 남는 키: `spring.application.name`, `spring.jpa.open-in-view: false`. `application-local.yaml`로 이동하는 키: `spring.docker.compose.*`, `spring.jpa.hibernate.ddl-auto: update`, `decorator.datasource.p6spy.enable-logging: true`, `logging.level.p6spy: info`.

- [ ] **Step 1: 실패 테스트 작성.** `DefaultProfileSettingsTest`는 Spring context를 기동하지 않는다(profile 없이 기동하면 DataSource 연결 정보가 없다). `YamlPropertySourceLoader`로 `classpath:application.yaml`만 읽어 단언한다.
  - `defaultSettingsDoNotManageSchema`: `spring.jpa.hibernate.ddl-auto` 키가 없다.
  - `defaultSettingsDoNotLogSql`: `decorator.datasource.p6spy.enable-logging` 키가 없다.
  - `defaultSettingsKeepOsivOff`: `spring.jpa.open-in-view`가 `false`다.
- [ ] **Step 2: 실패 확인.** 앞의 두 테스트가 실패한다. 출력을 기록한다.
- [ ] **Step 3: 설정 분리.** 위 Interfaces대로 키를 이동한다. 실제 DB를 사용하는 테스트 클래스 4개에 `@ActiveProfiles("local")`을 추가한다. `@DataJpaTest`인 `MemberRepositoryImplTest`에도 추가한다. p6spy starter는 `enable-logging` 기본값이 true일 수 있다. 기본 설정에서 SQL 로깅이 꺼지는지 starter의 기본값을 확인하고, 기본값이 true면 `application.yaml`에 `decorator.datasource.p6spy.enable-logging: false`를 두고 Step 1의 두 번째 테스트 단언을 "값이 `false`다"로 변경한다. 선택한 쪽과 근거를 보고에 적는다.
- [ ] **Step 4: 통과 확인.** `./gradlew test` → 전부 통과. 테스트 수를 기록한다(17 + 이 Task의 3 = 20). 이어서 `DOCKER_HOST=unix:///nonexistent/docker.sock ./gradlew test --tests '*InMemory*'`가 계속 통과하는지 확인한다.
- [ ] **Step 5: 문서 수정.** `README.md` "실행" 절과 `CLAUDE.md` "명령" 절에 추가한다: 실제 DB 테스트는 `local` profile을 사용한다. `bootRun`은 `./gradlew bootRun --args='--spring.profiles.active=local'`로 실행한다. 기본 설정에는 schema 관리와 SQL 로깅이 없다. `CLAUDE.md`는 60줄 이내를 유지한다.
- [ ] **Step 6: 커밋.** `refactor(member): 개발용 설정을 local profile로 분리한다` (테스트·설정·문서를 한 커밋에 포함)

**Output Format:** Step 2 실패 출력, Step 4 통과 출력과 테스트 수, p6spy 기본값 확인 결과.
**Failure Conditions:** 기본 설정에 `ddl-auto`가 남아 있다. embedded DB를 추가했다. `MemberInMemoryApiTest`에 `local`을 추가했다.

---

### Task 4 (M3): 오류 응답을 ProblemDetail로 통일

**Files:**
- Modify: `src/main/resources/application.yaml` (`spring.mvc.problemdetails.enabled: true`)
- Modify: `src/main/java/pe/msbaek/tmpl/web/GlobalExceptionHandler.java`
- Modify: `src/test/java/pe/msbaek/tmpl/member/MemberApi.java`, `MemberApiTest.java`
- Modify/Create: `MemberApiTest.returnsNotFoundForUnknownId.approved.txt`, `MemberApiTest.returnsBadRequestForNonNumericId.approved.txt`
- Modify: `DefaultProfileSettingsTest.java`(Task 3)

- [ ] **Step 1: 실패 테스트 추가.** `MemberApi`에 `String getMemberExpectingBadRequest(String rawId)`를 추가한다(경로 변수에 문자열을 그대로 넣는다). `MemberApiTest.returnsBadRequestForNonNumericId`(`@DisplayName("숫자가 아닌 id를 조회하면 400과 ProblemDetail 본문을 돌려준다")`): `Approvals.verify(memberApi().getMemberExpectingBadRequest("abc"))`. `DefaultProfileSettingsTest`에 `defaultSettingsEnableProblemDetails`(값이 `true`)를 추가한다.
- [ ] **Step 2: 실패 확인.** 새 테스트 2건의 실패 출력을 기록한다. 400 테스트는 본문이 비어 있어 승인 파일이 없다는 이유로 실패한다.
- [ ] **Step 3: 구현.** `spring.mvc.problemdetails.enabled: true`를 켠다. `GlobalExceptionHandler`가 `MemberNotFoundException`을 `ProblemDetail`(status 404, detail은 기존 메시지)로 반환하도록 변경하고 자체 `ErrorResponse` record를 삭제한다. 숫자가 아닌 id의 400은 Spring 기본 처리(`ResponseEntityExceptionHandler` 경로)가 ProblemDetail을 반환하는지 실행으로 확인한다. 반환하지 않으면 `GlobalExceptionHandler`가 `ResponseEntityExceptionHandler`를 상속하도록 한다. 선택한 쪽과 근거를 보고에 적는다.
- [ ] **Step 4: 승인.** 404와 400의 raw body를 `.approved.txt`로 승인한다. 본문에 요청마다 달라지는 값(timestamp 등)이 있으면 Scrubber를 사용하지 않고 BLOCKED로 보고한다(ProblemDetail 기본 본문에는 없어야 한다). **두 승인 본문을 보고에 그대로 포함한다. 새 오류 계약이므로 사용자가 확인한다.**
- [ ] **Step 5: 주석 수정.** `MemberApiTest` 상단 주석의 "real HTTP" 서술을 실제 수단(MockMvc: servlet container의 `/error` dispatch를 거치지 않는다)에 맞게 수정한다.
- [ ] **Step 6: 통과 확인과 커밋.** `./gradlew test` 전체 통과(22건). `feat(member): 오류 응답을 ProblemDetail로 통일하고 숫자가 아닌 id를 400으로 응답한다`

**Output Format:** Step 2 실패 출력, 두 `.approved.txt` 본문 전체, Step 3의 선택과 근거.
**Failure Conditions:** 자체 `ErrorResponse`와 ProblemDetail이 함께 남아 있다. 승인 본문에 실행마다 달라지는 값이 있다. `inMemory` 쪽 승인 파일이 의도 없이 변경됐다.

---

### Task 5: 사실과 다른 주석·문서 정정과 7단계 기록

**Files:**
- Modify: `src/test/java/pe/msbaek/tmpl/member/MemberRepositoryImplTest.java`(주석), `MemberRepositoryContractTest.java`(주석), `MemberBuilder.java`(주석), `src/main/java/pe/msbaek/tmpl/member/MemberController.java`(주석), `build.gradle`
- Modify: `src/test/java/pe/msbaek/tmpl/member/Member.md`

- [ ] **Step 1: 주석 정정**(동작 변경 없음).
  - `MemberRepositoryImplTest`: "`replace = NONE`이 없으면 embedded DB로 조용히 대체된다" → 이 프로젝트에는 embedded DB가 classpath에 없으므로 context 기동이 실패한다는 사실로 수정한다. 수정 전 `replace = NONE`을 임시로 제거해 실제 실패 메시지를 확인하고 복원한다.
  - `MemberRepositoryContractTest` 상단 `///`의 "updated in the same commit as the test that checks it off" → 체크리스트가 테스트 코드와 같은 파일에 있다는 사실만 남긴다.
  - `MemberController` 주석과 `Member.md`의 `member.setName(...)` 예시: `Member`에 setter가 없다는 사실을 명시한다("쓰기 경로가 생겨 entity가 변경 가능해지면"이라는 조건을 추가).
  - `MemberBuilder` 주석: 현재 사용처가 `MemberInMemoryApiTest` 1곳이라는 사실과 어긋나는 서술을 수정한다.
  - `build.gradle`: 중복된 `tasks.named('test')` 블록 2개를 1개로 합친다.
- [ ] **Step 2: `Member.md` 갱신.**
  - `기어: low` → `기어: mid (2026-12-18, 7단계 수정부터)`.
  - `### 3. Walking Skeleton`의 p6spy 커밋 목록에 `f34e145`(starter 기반 구성과 OSIV 키 위치 정정)를 추가한다.
  - 미수행 단계 목록의 7단계 항목을 삭제하고 `### 7. 적대적 리뷰` 하위 절을 추가한다: 리뷰 기준점(`0743146..bd73bc0`의 `src/`), 결과(critical 0, major 5, minor 10), Major별 처리 표(M1~M4: 수정, 테스트 이름. M5: 수용, 사유 — 플러그인 `web-app-skeleton.md`가 `compose.yaml` 하나를 `bootRun`과 테스트가 공유하도록 규정한다. 테스트 실행은 개발 DB의 `member` 데이터를 삭제한다), 처리하지 않은 Minor 목록(검증 공백 4건, 코드 스멜).
  - 체크리스트 7번은 `[x]`로 변경한다. 커밋 참조는 넣지 않는다(커밋이 `origin/main`에 반영된 뒤 추가한다).
  - `## 배움 로그`에 1줄 추가: profile 이름이 `inMemory`라도 auto-configuration을 제외하지 않으면 DataSource와 docker compose가 기동된다.
- [ ] **Step 3: 검증.** `./gradlew test` 전체 통과. `bash scripts/verify-index.sh src/test/java/pe/msbaek/tmpl/member/Member.md` → `0 failed`. `bash scripts/verify-index.sh` → `0 failed`.
- [ ] **Step 4: 커밋.** `docs(member): 7단계 적대적 리뷰 결과를 기록하고 사실과 다른 주석을 정정한다`

**Output Format:** 정정한 주석의 old → new, `replace = NONE` 제거 시의 실제 실패 메시지, Step 3 출력.
**Failure Conditions:** 동작이 변경됐다. M1~M4의 테스트 이름이 실제 코드와 다르다. 8단계 항목을 변경했다.
