# 기법 목록

이 문서는 기법이 적용된 파일과 그 기법이 도입된 커밋의 목록이다.
새 기능을 구현하기 전에 해당 기법의 파일을 읽고 같은 형태로 구현한다.

## 코드에 남는 기법

- "기법"은 msbaek-tdd 플러그인 web-app 규약의 기법 이름이다.
- "무엇을 보여주는가"는 그 파일들이 기법을 어떤 형태로 구현하는지 요약한다.
- "파일"은 HEAD에서 그 기법을 보여주는 파일이다.
- "도입 커밋"은 그 기법이 처음 적용된 커밋이고, 각 파일이 처음 생성된 커밋과 다를 수 있다.
- "플러그인 정본"은 그 기법을 서술하는 msbaek-tdd 플러그인 references 파일이다.

| 기법 | 무엇을 보여주는가 | 파일 | 도입 커밋 | 플러그인 정본 |
|---|---|---|---|---|
| Walking Skeleton | `GET /members/{id}` 하나로 MockMvc 요청 → 실제 앱 → 실제 DB(docker MySQL)를 관통하는 가장 얇은 슬라이스를 구성한다. | [`MemberController.java`](../src/main/java/pe/msbaek/tmpl/member/MemberController.java), [`MemberRepository.java`](../src/main/java/pe/msbaek/tmpl/member/MemberRepository.java), [`MemberRepositoryImpl.java`](../src/main/java/pe/msbaek/tmpl/member/MemberRepositoryImpl.java), [`compose.yaml`](../compose.yaml) | [85fc300](https://github.com/msbaek/tmpl/commit/85fc300) | `web-app-skeleton.md` |
| 실행 SQL 관찰 | p6spy와 정렬 포매터로 실행 SQL을 정렬된 형태로 로깅한다. SQL 로깅은 `local` profile에서만 켜진다. `PrettySqlFormatterTest`는 포매터의 출력 전체를 승인한다. | [`spy.properties`](../src/main/resources/spy.properties), [`config/PrettySqlFormatter.java`](../src/main/java/pe/msbaek/tmpl/config/PrettySqlFormatter.java), [`config/PrettySqlFormatterTest.java`](../src/test/java/pe/msbaek/tmpl/config/PrettySqlFormatterTest.java) | [c692a4e](https://github.com/msbaek/tmpl/commit/c692a4e), [462cf60](https://github.com/msbaek/tmpl/commit/462cf60) | `web-app-skeleton.md` |
| raw body 승인 테스트 | 응답 본문을 재직렬화 없이 wire format 그대로 승인 파일과 비교한다. | [`MemberApiTest.java`](../src/test/java/pe/msbaek/tmpl/member/MemberApiTest.java), [`MemberApiTest.returnsMemberSeededBySqlScript.approved.txt`](../src/test/java/pe/msbaek/tmpl/member/MemberApiTest.returnsMemberSeededBySqlScript.approved.txt) | [2c4eded](https://github.com/msbaek/tmpl/commit/2c4eded) | `web-app-skeleton.md` |
| 영속성 경계(OSIV off, Controller 트랜잭션, DTO 반환)와 전역 예외 처리 | `open-in-view: false`를 명시하고 Controller의 `@Transactional(readOnly = true)` 경계 안에서 DTO 매핑을 종료한다. 애플리케이션 예외(404)는 `@RestControllerAdvice`인 `GlobalExceptionHandler`가 처리한다. Spring MVC 예외의 400은 Spring Boot의 ProblemDetail advice가 만든다. 404와 400의 오류 본문은 ProblemDetail 형식이다. | [`MemberController.java`](../src/main/java/pe/msbaek/tmpl/member/MemberController.java), [`web/GlobalExceptionHandler.java`](../src/main/java/pe/msbaek/tmpl/web/GlobalExceptionHandler.java), [`application.yaml`](../src/main/resources/application.yaml) | [85fc300](https://github.com/msbaek/tmpl/commit/85fc300) (`open-in-view: false`), [f04dfa7](https://github.com/msbaek/tmpl/commit/f04dfa7) (트랜잭션 경계·advice) | `web-app-persistence.md` |
| repository 세 타입(포트 + `Impl` + Spring Data 인터페이스), profile 전환 | 포트 `MemberRepository`의 구현을 `@Profile`로 JPA 어댑터와 in-memory 어댑터 사이에서 교체하고 호출 코드 경로는 변경하지 않는다. `inMemory` profile은 `application-inMemory.yaml`로 DB 관련 auto-configuration도 제외한다. 실제 DB를 사용하는 테스트는 `local` profile(`application-local.yaml`)을 사용한다. | [`MemberRepository.java`](../src/main/java/pe/msbaek/tmpl/member/MemberRepository.java), [`MemberRepositoryImpl.java`](../src/main/java/pe/msbaek/tmpl/member/MemberRepositoryImpl.java), [`MemberRepositoryJpa.java`](../src/main/java/pe/msbaek/tmpl/member/MemberRepositoryJpa.java), [`InMemoryMemberRepository.java`](../src/main/java/pe/msbaek/tmpl/member/InMemoryMemberRepository.java), [`MemberInMemoryApiTest.java`](../src/test/java/pe/msbaek/tmpl/member/MemberInMemoryApiTest.java) | [50b942c](https://github.com/msbaek/tmpl/commit/50b942c) | `web-app-skeleton.md` |
| 저장소 계약 테스트 | 하나의 계약 테스트를 JPA 어댑터와 in-memory 어댑터 양쪽에서 실행해 두 구현의 동등성을 검증한다. | [`MemberRepositoryContractTest.java`](../src/test/java/pe/msbaek/tmpl/member/MemberRepositoryContractTest.java), [`InMemoryMemberRepositoryTest.java`](../src/test/java/pe/msbaek/tmpl/member/InMemoryMemberRepositoryTest.java), [`MemberRepositoryImplTest.java`](../src/test/java/pe/msbaek/tmpl/member/MemberRepositoryImplTest.java) | [c8879b9](https://github.com/msbaek/tmpl/commit/c8879b9), [15afb34](https://github.com/msbaek/tmpl/commit/15afb34) | `web-app-finish.md` |
| Protocol Driver | HTTP 상호작용을 한 클래스에 모으고 테스트는 `memberApi().getMember(1L)` 형태로 호출한다. | [`MemberApi.java`](../src/test/java/pe/msbaek/tmpl/member/MemberApi.java) | [9ca1809](https://github.com/msbaek/tmpl/commit/9ca1809) | `web-app-finish.md` |
| Test Data Builder | `MemberBuilder.aMember()`로 테스트에 관련된 속성만 명시해 테스트 데이터를 만든다. | [`MemberBuilder.java`](../src/test/java/pe/msbaek/tmpl/member/MemberBuilder.java) | [9ca1809](https://github.com/msbaek/tmpl/commit/9ca1809) | `web-app-finish.md` |
| profile별 설정 분리 | 기본 설정에는 모든 환경 공통 값만 둔다. 개발용 설정은 `local` profile에 둔다. DB 없는 실행에 필요한 제외 목록은 `inMemory` profile에 둔다. `DefaultProfileSettingsTest`는 기본 설정의 내용을 Spring context 없이 단언한다. `PersistenceBoundaryTest`는 `local`에서 설정이 실제로 적용됐는지 단언한다. | [`application.yaml`](../src/main/resources/application.yaml), [`application-local.yaml`](../src/main/resources/application-local.yaml), [`application-inMemory.yaml`](../src/main/resources/application-inMemory.yaml), [`DefaultProfileSettingsTest.java`](../src/test/java/pe/msbaek/tmpl/DefaultProfileSettingsTest.java), [`PersistenceBoundaryTest.java`](../src/test/java/pe/msbaek/tmpl/PersistenceBoundaryTest.java) | [5efe282](https://github.com/msbaek/tmpl/commit/5efe282), [b02152f](https://github.com/msbaek/tmpl/commit/b02152f), [1ba2e37](https://github.com/msbaek/tmpl/commit/1ba2e37) | `web-app-skeleton.md` |
| 오류 응답 ProblemDetail | `spring.mvc.problemdetails.enabled`를 켠다. 404와 400의 응답 본문을 raw 승인한다. Protocol Driver의 오류 helper가 content type `application/problem+json`을 단언한다. | [`web/GlobalExceptionHandler.java`](../src/main/java/pe/msbaek/tmpl/web/GlobalExceptionHandler.java), [`MemberApiTest.returnsNotFoundForUnknownId.approved.txt`](../src/test/java/pe/msbaek/tmpl/member/MemberApiTest.returnsNotFoundForUnknownId.approved.txt), [`MemberApiTest.returnsBadRequestForNonNumericId.approved.txt`](../src/test/java/pe/msbaek/tmpl/member/MemberApiTest.returnsBadRequestForNonNumericId.approved.txt) | [41df5e0](https://github.com/msbaek/tmpl/commit/41df5e0), [bbe0b9b](https://github.com/msbaek/tmpl/commit/bbe0b9b) | `web-app-skeleton.md` |

## 문서에 남는 절차

| 절차 | 무엇을 보여주는가 | 파일 | 도입 커밋 |
|---|---|---|---|
| 템플릿 문서 샘플 | `/tdd web-app` 템플릿 문서의 8단계 절차가 어느 코드·커밋에 해당하는지 표시하고 체크박스는 실제 상태만 반영한다. | [`Member.md`](../src/test/java/pe/msbaek/tmpl/member/Member.md) | [b75591c](https://github.com/msbaek/tmpl/commit/b75591c) |
| 테스트 목록 `///` 체크리스트 | 테스트 목록을 `///` 체크리스트로 테스트 코드와 같은 파일 상단에 둔다. | [`MemberRepositoryContractTest.java`](../src/test/java/pe/msbaek/tmpl/member/MemberRepositoryContractTest.java) | [b75591c](https://github.com/msbaek/tmpl/commit/b75591c) |

## 아직 샘플이 없는 것

아래 항목은 샘플이 없다. 대응하는 플러그인 skill이 있는 항목은 그 skill을 직접 따른다.

- 인수 테스트(`.feature` + Four Layer): `/cucumber-acceptance`를 따른다.
- 도메인 규칙이 있는 RGB 사이클: `/tdd-rgb`를 따른다.
- 경계 식별 기록(bounded context·aggregate·repository): 대응하는 플러그인 skill이 아직 없다. 이 기록이 필요하면 사용자에게 확인한다.

## 기법 목록 갱신 규칙

샘플을 추가·이동·삭제하는 커밋이 `origin/main`에 반영된 뒤 기법 목록을 갱신하고 `bash scripts/verify-catalog.sh`를 실행한다.
파일 참조는 title 없는 inline 상대 경로 링크로 작성한다. 검증 스크립트는 reference 스타일 링크를 추출하지 않는다. 커밋 참조는 GitHub 커밋 URL로 작성한다. 검증 스크립트는 링크를 텍스트로 추출하므로 code span과 code block 안에는 markdown 링크 문법을 작성하지 않는다.
