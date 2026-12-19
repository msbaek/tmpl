# CLAUDE.md

## 이 저장소

이 저장소는 msbaek-tdd 플러그인 web-app 규약의 실행 가능한 샘플이다.
새 코드는 기존 샘플과 같은 형태로 구현한다.

## 명령

- `./gradlew test`는 전체 테스트를 실행한다. docker MySQL이 필요하다(spring-boot-docker-compose가 `compose.yaml`로 기동한다).
- 실제 DB를 사용하는 테스트는 `local` profile(`@ActiveProfiles("local")`)을 사용한다. `application-local.yaml`이 docker compose 기동, `ddl-auto: update`, p6spy SQL 로깅을 설정한다.
- `bootRun`은 `./gradlew bootRun --args='--spring.profiles.active=local'`로 실행한다. profile 없이 `bootRun`을 실행하면 DataSource 연결 정보가 없어 기동에 실패한다.
- 기본 설정(`application.yaml`)에는 schema 관리와 SQL 로깅이 없다. docker compose는 `local` profile에서만 기동한다.
- `InMemoryMemberRepositoryTest`는 Spring context를 생성하지 않는다. 이 테스트는 docker 없이 실행된다.
- `MemberInMemoryApiTest`는 `inMemory` profile의 `@SpringBootTest`다. `inMemory` profile 테스트는 docker 없이 실행된다. `application-inMemory.yaml`이 DB 관련 auto-configuration을 제외한다.
- `bash scripts/verify-catalog.sh`는 기법 목록의 파일 링크와 커밋 링크를 검증한다. 인자로 다른 markdown 파일을 지정할 수 있다.

## 구현 전에 읽을 것

- [`docs/technique-catalog.md`](docs/technique-catalog.md)는 기법별로 그 기법을 보여주는 파일과 도입 커밋을 나열한다.
- 구현하려는 기능에 해당하는 기법의 파일을 먼저 읽는다.
- 기법 목록에 샘플이 없는 기법은 기법 목록의 "아직 샘플이 없는 것" 절을 따른다.

## 규칙

- 패키지는 기능 단위다(`member`). 계층 단위 패키지를 만들지 않는다.
- 횡단 관심사는 기능 패키지 밖에 둔다. 샘플에서는 `config`(`PrettySqlFormatter`)와 `web`(`GlobalExceptionHandler`)이 여기에 해당한다.
- repository는 포트 + `Impl` + Spring Data 인터페이스의 세 타입으로 구성한다. 어댑터 이름은 포트 이름에서 파생한다.
- 구현 전환은 profile로 한다. `@TestConfiguration` 주석 토글을 사용하지 않는다.
- Controller가 트랜잭션 경계다. 엔티티를 반환하지 않고 DTO를 반환한다.
- API 테스트는 Protocol Driver(`MemberApi`)로 호출하고 raw body를 승인한다.
- in-memory 어댑터를 사용하는 API 테스트는 Test Data Builder(`MemberBuilder`)로 데이터를 시드한다.
- DB를 사용하는 API 테스트는 인수 조건에 쓰기 API가 없으면 `@Sql`로 데이터를 시드한다.
- 인수 조건에 없는 API를 억지로 만들어내지 않는다.
- 리팩토링 이전 버전의 코드를 HEAD에 별도 파일이나 주석 처리된 블록으로 남기지 않는다.

## 이 저장소를 복사해 시작한 프로젝트

- 샘플 패키지(`member`)는 실제 코드가 누적된 뒤 삭제한다.
- 샘플 패키지를 삭제할 때 기법 목록의 해당 행도 삭제한다.
- 샘플 패키지를 삭제할 때 `web/GlobalExceptionHandler`의 `MemberNotFoundException` 처리도 삭제한다.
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
