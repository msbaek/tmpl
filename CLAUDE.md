# CLAUDE.md

## 이 저장소

이 저장소는 msbaek-tdd 플러그인 web-app 규약의 실행 가능한 샘플이다.
새 코드는 기존 샘플과 같은 형태로 구현한다.

## 명령

- `./gradlew test`는 전체 테스트를 실행한다. docker MySQL이 필요하다(spring-boot-docker-compose가 `compose.yaml`로 기동한다).
- `inMemory` profile 테스트(`MemberInMemoryApiTest`, `InMemoryMemberRepositoryTest`)는 docker 없이 실행된다.
- `bash scripts/verify-index.sh`는 기법 색인의 파일 링크와 커밋 링크를 검증한다. 인자로 다른 markdown 파일을 지정할 수 있다.

## 구현 전에 읽을 것

- [`docs/technique-index.md`](docs/technique-index.md)는 기법별로 그 기법을 보여주는 파일과 도입 커밋을 나열한다.
- 구현하려는 기능에 해당하는 기법의 파일을 먼저 읽는다.
- 색인에 샘플이 없는 기법은 플러그인 skill을 따른다.

## 규칙

- 패키지는 기능 단위다(`member`). 계층 단위 패키지를 만들지 않는다.
- repository는 포트 + `Impl` + Spring Data 인터페이스 3계층이다. 어댑터 이름은 포트 이름에서 파생한다.
- 구현 전환은 profile로 한다. `@TestConfiguration` 주석 토글을 사용하지 않는다.
- Controller가 트랜잭션 경계다. 엔티티를 반환하지 않고 DTO를 반환한다.
- API 테스트는 Protocol Driver와 Test Data Builder를 사용하고 raw body를 승인한다.
- 인수 조건에 없는 API를 억지로 만들어내지 않는다.
- 리팩토링 before 코드를 HEAD에 두지 않는다.

## 이 저장소를 복사해 시작한 프로젝트

- 샘플 패키지(`member`)는 실제 코드가 누적된 뒤 삭제한다.
- 샘플 패키지를 삭제할 때 색인의 해당 행도 삭제한다.
- 색인의 커밋 URL은 원본 저장소(msbaek/tmpl)를 가리킨다.
- 복사한 프로젝트의 `origin/main`은 그 프로젝트 자신의 히스토리다. 따라서 `scripts/verify-index.sh`의 커밋 검사는 원본 저장소의 커밋을 누락(MISSING COMMIT)으로 보고하고, 파일 검사는 유효하다.

## 샘플을 추가·변경할 때

- 판정 기준은 플러그인 references다. 다른 예제 프로젝트를 판정 기준으로 사용하지 않는다.
- 샘플을 추가·변경한 뒤 색인을 갱신하고 `bash scripts/verify-index.sh`를 실행한다.
