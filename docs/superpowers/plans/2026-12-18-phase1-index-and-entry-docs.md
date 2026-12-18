# Phase 1 — 진입 문서와 기법 색인 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** tmpl에 AI 진입 문서(`CLAUDE.md`)와 기법→파일·커밋 색인이 존재하고, `scripts/verify-index.sh`가 exit 0으로 색인의 모든 링크를 확인한다. `Member.md`는 플러그인 현행 Web App 템플릿(8단계) 형식이다.

**Architecture:** 색인은 markdown 링크만으로 파일과 커밋을 참조한다. 검증 스크립트는 그 링크를 추출해 파일 존재와 `origin/main` 포함 여부를 판정한다. `CLAUDE.md`와 README는 색인을 가리키기만 하고 내용을 복제하지 않는다.

**Tech Stack:** Markdown, bash(macOS 기본 3.2 호환), git. Java 코드 변경 없음.

**Spec:** `docs/superpowers/specs/2026-12-18-good-implementation-samples-design.md` (§3, §6 Phase 1, §7)

## Global Constraints

- 이 Phase의 색인은 `member` 샘플만 다룬다. 장바구니 등 아직 없는 코드를 문서에 서술하지 않는다.
- 커밋 참조는 `https://github.com/msbaek/tmpl/commit/<hash>` URL이다. `origin/main`에 push된 커밋만 참조한다.
- 파일 참조는 색인 파일 기준 상대 경로 markdown 링크다.
- vault 경로를 표기하지 않는다(공개 repo).
- 생성 markdown 문체: 전문 용어, 한 문장에 사실 하나, 정의 → 절차 → 제약 순서. '지어내다' 대신 '억지로 만들어내다'. '쓴다' 대신 '사용한다'.
- 플러그인이 폐기한 규약(주석 토글 Fake 스위칭, printer-only 승인, JUnit High Level Test)을 권장 사항으로 적지 않는다.
- README의 범위 서술("`GET /members/{id}` 하나만 다루는 Walking Skeleton")은 이 Phase에서 변경하지 않는다. 현재 사실이고, 장바구니가 추가되는 Phase 2에서 수정한다.
- README의 판정 기준("플러그인 references로 판정")은 변경하지 않는다. 경계 식별 기준의 정본을 플러그인에 두기로 했으므로 이 문장은 유효하다(spec §6 Phase 1의 "판정 기준 수정"을 대체하는 결정).
- 작업 브랜치: `samples/phase1-index`. `main`에 직접 커밋하지 않는다. push와 merge는 사용자 확인 후 수행한다.
- 커밋 메시지는 temp 파일 → `git commit -F <file>` → 삭제. heredoc을 사용하지 않는다. `git add -A`를 사용하지 않는다.

## Review Focus

1. 색인이 가리키는 파일이 이후 rename되면 링크가 무효가 된다 → Task 1의 "없는 파일" 테스트.
2. 로컬에만 있고 push되지 않은 커밋을 색인이 참조한다 → Task 1의 "origin/main에 없는 커밋" 테스트.
3. 링크에 `#L10` 같은 anchor가 포함되면 경로 판정이 실패한다 → Task 1의 "anchor 제거" 테스트.
4. 스크립트를 repo root가 아닌 위치에서 실행한다 → Task 1의 "다른 cwd" 테스트.
5. 외부 URL(플러그인 repo, 일반 https 링크)을 파일로 오인한다 → Task 1의 "외부 URL 무시" 테스트.

---

## File Structure

| 파일 | 책임 |
|---|---|
| `docs/technique-index.md` (신규) | 기법 → 파일·커밋 색인. 유일한 색인 |
| `scripts/verify-index.sh` (신규) | 색인 링크 검증 |
| `scripts/verify-index.test.sh` (신규) | 검증 스크립트의 테스트 |
| `CLAUDE.md` (신규) | AI 진입 문서. 명령, 색인 위치, 모방 규칙 |
| `README.md` (수정) | 사용 방식(복사/외부 참조), 색인 링크, `Member.md` 설명 |
| `src/test/java/pe/msbaek/tmpl/member/Member.md` (수정) | 현행 8단계 템플릿 형식 샘플 |

---

### Task 0: 브랜치 생성과 설계 문서 커밋

**Files:**
- Commit: `docs/superpowers/specs/2026-12-18-good-implementation-samples-design.md`, `docs/superpowers/plans/2026-12-18-phase1-index-and-entry-docs.md`

- [ ] **Step 1:** `git switch -c samples/phase1-index`
- [ ] **Step 2:** 두 문서만 `git add`하고 커밋한다. 제목: `docs: 좋은 구현 샘플 확장 설계와 Phase 1 plan을 추가한다`

**Output Format:** 커밋 1개. `git status --short`가 비어 있다.
**Failure Conditions:** `main`에 커밋됐다. 두 문서 외의 파일이 포함됐다.

---

### Task 1: 색인 검증 스크립트 (TDD)

**Files:**
- Create: `scripts/verify-index.sh`, `scripts/verify-index.test.sh`

**Interfaces:**
- Produces: `scripts/verify-index.sh [index-file]`
  - 인자 생략 시 `<repo root>/docs/technique-index.md`를 검사한다. repo root는 스크립트 위치 기준(`$(dirname "$0")/..`)으로 구한다.
  - 파일 링크: `](target)` 중 `http://`·`https://`·`#`·`mailto:`로 시작하지 않는 것. `#` 이후를 제거하고 색인 파일의 디렉터리 기준으로 존재를 판정한다.
  - 커밋 링크: `https://github.com/msbaek/tmpl/commit/<hex 7~40자>`. `git merge-base --is-ancestor <hash> origin/main`으로 판정한다.
  - 그 외 URL은 무시한다.
  - 집계: 같은 target이 여러 번 나오면 1건으로 센다. 파일은 anchor를 제거한 target 문자열 기준, 커밋은 해시 문자열 기준으로 중복을 제거한다.
  - 출력: 실패 항목마다 `MISSING FILE: <target>` 또는 `MISSING COMMIT: <hash>` 한 줄. 마지막 줄 `checked: <파일 수> files, <커밋 수> commits, <실패 수> failed`.
  - exit code: 실패 0건이면 0, 1건 이상이면 1, 색인 파일이 없으면 2.

- [ ] **Step 1: 실패하는 테스트 작성** — `scripts/verify-index.test.sh`. `mktemp -d` 아래에 fixture 색인을 만들고 스크립트를 실행해 exit code와 출력을 단언한다. 실패 시 `FAIL: <이름>`을 출력하고 마지막에 exit 1. 케이스:

| 이름 | fixture 내용 | 기대 |
|---|---|---|
| `existing_file_passes` | `[r](<repo의 README.md 절대 경로>)` | exit 0, `1 files, 0 commits, 0 failed` |
| `missing_file_fails` | `[x](./no-such-file.md)` | exit 1, `MISSING FILE: ./no-such-file.md` |
| `anchor_is_stripped` | 존재하는 파일 링크 뒤에 `#L10` | exit 0 |
| `pushed_commit_passes` | `https://github.com/msbaek/tmpl/commit/85fc300` | exit 0, `0 files, 1 commits, 0 failed` |
| `unknown_commit_fails` | `https://github.com/msbaek/tmpl/commit/0000000` | exit 1, `MISSING COMMIT: 0000000` |
| `duplicates_counted_once` | 같은 파일 링크 2회, `85fc300` 커밋 URL 2회 | exit 0, `1 files, 1 commits, 0 failed` |
| `external_url_ignored` | `[p](https://github.com/msbaek/msbaek-claude-plugins)` | exit 0, `0 files, 0 commits, 0 failed` |
| `runs_from_other_cwd` | `cd /` 후 절대 경로로 `existing_file_passes`와 같은 fixture 실행 | exit 0 |
| `missing_index_exits_2` | 존재하지 않는 색인 경로 | exit 2 |

  fixture 색인은 임시 디렉터리에 있으므로 `existing_file_passes`의 링크는 repo의 `README.md` 절대 경로를 사용한다(절대 경로 target도 파일 링크로 판정한다).

- [ ] **Step 2: 실패 확인** — `bash scripts/verify-index.test.sh` → 스크립트가 없어 9개 케이스 FAIL, exit 1.
- [ ] **Step 3: `scripts/verify-index.sh` 구현** — `grep -o`와 `sed`로 링크를 추출한다. bash 3.2에서 동작해야 한다(`mapfile`·연관 배열 사용 금지). `set -u`를 사용한다. `git` 명령은 `git -C "$repo_root"`로 실행한다.
- [ ] **Step 4: 통과 확인** — `bash scripts/verify-index.test.sh` → `9 passed, 0 failed`, exit 0.
- [ ] **Step 5: 커밋** — 두 파일. 제목: `test: 기법 색인의 파일·커밋 링크를 검증하는 스크립트를 추가한다`

**Output Format:** 실행 권한이 있는 스크립트 2개. 테스트 출력 마지막 줄 `9 passed, 0 failed`.
**Failure Conditions:** 네트워크에 접근한다(`git fetch` 포함). 외부 URL을 파일로 판정한다. 테스트가 repo의 working tree를 변경한다.

---

### Task 2: 기법 색인 작성

**Files:**
- Create: `docs/technique-index.md`

**Interfaces:**
- Consumes: Task 1의 `scripts/verify-index.sh`
- Produces: `docs/technique-index.md`. Phase 2·3이 행을 추가한다.

- [ ] **Step 1: 실패 확인** — `bash scripts/verify-index.sh` → exit 2(색인 없음).
- [ ] **Step 2: 색인 작성.** 구성:
  1. 첫 문단 2문장: 이 문서의 정의(기법이 적용된 파일과 그 기법이 도입된 커밋의 목록), 사용 방법(새 기능을 구현하기 전에 해당 기법의 파일을 읽고 같은 형태로 구현한다).
  2. 표 1 "코드에 남는 기법". 컬럼: `기법 | 무엇을 보여주는가 | 파일 | 도입 커밋 | 플러그인 정본`. 행과 값은 아래 표를 사용한다. 파일은 `../src/...` 상대 링크(repo root의 파일은 `../compose.yaml`), 커밋은 GitHub 커밋 URL 링크(링크 텍스트는 7자 해시), 플러그인 정본은 references 파일명을 code span으로 표기한다(링크 아님). 컬럼의 정의를 표 위에 1문장씩 적는다: "파일"은 HEAD에서 그 기법을 보여주는 파일이다. "도입 커밋"은 그 기법이 처음 적용된 커밋이고, 각 파일이 처음 생성된 커밋과 다를 수 있다.
  3. 표 2 "문서에 남는 절차". 행: `Member.md`(템플릿 문서 샘플), `MemberRepositoryContractTest.java` 상단 `///` 체크리스트(테스트 목록을 코드와 같은 파일에 둔다, 커밋 `b75591c`).
  4. 절 "아직 샘플이 없는 것": 인수 테스트(`.feature` + Four Layer), 도메인 규칙이 있는 RGB 사이클, 경계 식별 기록. 각 1줄. 샘플이 없으므로 플러그인 skill(`/cucumber-acceptance`, `/tdd-rgb`)을 직접 따르라고 적는다.
  5. 절 "색인 갱신 규칙": 샘플을 추가·이동·삭제하는 커밋이 `origin/main`에 반영된 뒤 색인을 갱신하고 `bash scripts/verify-index.sh`를 실행한다.

  표 1의 행:

| 기법 | 파일 | 도입 커밋 | 플러그인 정본 |
|---|---|---|---|
| Walking Skeleton | `MemberController.java`, `MemberRepository.java`, `MemberRepositoryImpl.java`, `compose.yaml` | `85fc300` | `web-app-skeleton.md` |
| 실행 SQL 관찰 | `spy.properties`, `config/PrettySqlFormatter.java` | `c692a4e` | `web-app-skeleton.md` |
| raw body 승인 테스트 | `MemberApiTest.java`, `MemberApiTest.returnsMemberSeededBySqlScript.approved.txt` | `2c4eded` | `web-app-skeleton.md` |
| 영속성 경계(OSIV off, Controller 트랜잭션, DTO 반환)와 전역 예외 처리 | `MemberController.java`, `web/GlobalExceptionHandler.java`, `application.yaml` | `85fc300`(`open-in-view: false`), `f04dfa7`(트랜잭션 경계·advice) | `web-app-persistence.md` |
| 포트 + 3계층 repository, profile 전환 | `MemberRepository.java`, `MemberRepositoryImpl.java`, `MemberRepositoryJpa.java`, `InMemoryMemberRepository.java`, `MemberInMemoryApiTest.java` | `50b942c` | `web-app-skeleton.md` |
| 저장소 계약 테스트 | `MemberRepositoryContractTest.java`, `InMemoryMemberRepositoryTest.java`, `MemberRepositoryImplTest.java` | `c8879b9`, `15afb34` | `web-app-finish.md` |
| Protocol Driver | `MemberApi.java` | `9ca1809` | `web-app-finish.md` |
| Test Data Builder | `MemberBuilder.java` | `9ca1809` | `web-app-finish.md` |

  각 행의 "무엇을 보여주는가"는 README의 규약 표와 `Member.md`의 서술에서 가져와 1문장으로 적는다. 위 대응은 `git show --stat`으로 확인한 값이다. Walking Skeleton 행의 `MemberRepositoryImpl.java`(`50b942c`에서 생성)와 `compose.yaml`(`0743146`에서 생성)은 `85fc300` 이후에 추가되거나 그 전에 존재한 파일이고, HEAD에서 skeleton 경로를 구성하므로 포함한다. 색인에는 이 표의 파일 18개와 표 2의 `Member.md` 외의 파일 링크를 추가하지 않는다.

- [ ] **Step 3: 통과 확인** — `bash scripts/verify-index.sh` → 마지막 줄 `checked: 19 files, 9 commits, 0 failed`, exit 0. 파일 19개는 표 1의 고유 파일 18개와 `Member.md`다. 커밋 9개는 표 1의 8개와 표 2의 `b75591c`다.
- [ ] **Step 4: 커밋** — 제목: `docs: 기법이 적용된 파일과 도입 커밋의 색인을 추가한다`

**Output Format:** `docs/technique-index.md` 1개. 검증 스크립트 exit 0.
**Failure Conditions:** 존재하지 않는 코드(장바구니, `.feature`)를 샘플 행으로 적었다. 커밋을 URL이 아닌 해시 텍스트만으로 적었다. `git show --stat` 확인 없이 커밋을 대응시켰다.

---

### Task 3: `Member.md`를 현행 템플릿 형식으로 이관

**Files:**
- Modify: `src/test/java/pe/msbaek/tmpl/member/Member.md` (전체)

**Interfaces:**
- Consumes: 플러그인 `skills/tdd/SKILL.md`의 "Web App TDD 템플릿 (8단계)" — 설치본 경로 `~/.claude/plugins/cache/msbaek-claude-plugins/msbaek-tdd/1.52.0/skills/tdd/SKILL.md`

- [ ] **Step 1: 구조 변경.** 제목과 절 이름은 템플릿과 글자 단위로 일치시킨다.

| 현행 템플릿 절 | 채울 내용(기존 `Member.md`의 출처) |
|---|---|
| 도입 인용 블록 | 기존 도입문. "8단계"가 현행 템플릿임을 명시. 체크박스는 실제 상태만 반영한다는 문장 유지 |
| `## 전체적인 절차` | 템플릿의 8개 항목 그대로. `[x]`: 3(Walking Skeleton), 5(JPA Repository 완성), 6(DSL 개선). 나머지 `[ ]` |
| `## 규칙` | "없음" 1줄과 이유(id로 회원을 조회하는 pass-through만 다룬다) |
| `## 예제 (검산표)` | "없음" 1줄 |
| `## 미확정` | "없음" 1줄 |
| `## 진행 기록` | `기어: low`. 그 아래 하위 절 3개: `### 3. Walking Skeleton`(기존 §5 전체), `### 5. JPA Repository`(기존 §7 전체), `### 6. DSL 개선`(기존 §8 전체). 미수행 단계(2 인수 테스트 셋업, 4 RGB, 7 적대적 리뷰, 8 하드닝 게이트)는 각 1줄로 미수행 사유를 적는다 |
| `## 배움 로그` | 기존 §7의 실측 2건(테스트 트랜잭션 속성 탐색 위치, 1차 캐시가 검증을 가리는 사례)의 요약 각 1줄과 진행 기록 해당 절로의 참조 |

- [ ] **Step 2: 내용 보존 확인.** 기존 문서의 다음 항목이 새 문서에 모두 존재하는지 `grep`으로 확인한다: 커밋 해시 8개(`85fc300` `c692a4e` `2c4eded` `f04dfa7` `50b942c` `c8879b9` `15afb34` `9ca1809`), 영속성 경계 표(`DTO 반환`, `@Transactional`, `readOnly = true` 행), `MemberRepositoryJpaImpl` 순환 의존 경고, `TestTransaction.isActive()` guard 서술, `p6spy-spring-boot-starter:1.12.1`.
- [ ] **Step 3: 커밋 참조를 URL로 변경.** 8개 해시를 `[85fc300](https://github.com/msbaek/tmpl/commit/85fc300)` 형태로 변경한다.
- [ ] **Step 4: 검증** — `bash scripts/verify-index.sh src/test/java/pe/msbaek/tmpl/member/Member.md` → `0 files, 8 commits, 0 failed`(고유 해시 기준. `c692a4e`는 문서에 2회 나온다).
- [ ] **Step 5: 커밋** — 제목: `docs(member): Member.md를 플러그인 현행 Web App 템플릿 형식으로 이관한다`. body에 Why 1줄(구 형식이 모방되는 것을 방지).

**Output Format:** 템플릿과 절 구성이 같은 `Member.md`. Step 2의 grep이 모두 일치한다.
**Failure Conditions:** 실측 서술이 요약되거나 삭제됐다. 수행하지 않은 단계에 `[x]`가 있다. 구 템플릿의 절 이름(`## 1. 요구사항`, `## 2. Gherkin Scenario`, `## 4. Unit Test 목록`)이 남아 있다.

---

### Task 4: `CLAUDE.md`와 README

**Files:**
- Create: `CLAUDE.md`
- Modify: `README.md`

**Interfaces:**
- Consumes: `docs/technique-index.md`(Task 2), `Member.md`(Task 3)

- [ ] **Step 1: `CLAUDE.md` 작성.** 60줄 이내. 절 구성:
  1. `## 이 저장소` — 2문장. msbaek-tdd 플러그인 web-app 규약의 실행 가능한 샘플이다. 새 코드는 기존 샘플과 같은 형태로 구현한다.
  2. `## 명령` — `./gradlew test`(docker MySQL 필요), inMemory profile 테스트는 docker 없이 실행된다는 사실, `bash scripts/verify-index.sh`.
  3. `## 구현 전에 읽을 것` — `docs/technique-index.md` 링크. 구현하려는 기능에 해당하는 기법의 파일을 먼저 읽는다. 색인에 샘플이 없는 기법은 플러그인 skill을 따른다.
  4. `## 규칙` — 각 1줄:
     - 패키지는 기능 단위다(`member`). 계층 단위 패키지를 만들지 않는다.
     - repository는 포트 + `Impl` + Spring Data 인터페이스 3계층이다. 어댑터 이름은 포트 이름에서 파생한다.
     - 구현 전환은 profile로 한다. `@TestConfiguration` 주석 토글을 사용하지 않는다.
     - Controller가 트랜잭션 경계다. 엔티티를 반환하지 않고 DTO를 반환한다.
     - API 테스트는 Protocol Driver와 Test Data Builder를 사용하고 raw body를 승인한다.
     - 인수 조건에 없는 API를 억지로 만들어내지 않는다.
     - 리팩토링 before 코드를 HEAD에 두지 않는다.
  5. `## 이 저장소를 복사해 시작한 프로젝트` — 샘플 패키지(`member`)는 실제 코드가 누적된 뒤 삭제한다. 삭제 시 색인의 해당 행도 삭제한다. 커밋 URL은 원본 repo를 가리킨다.
  6. `## 샘플을 추가·변경할 때` — 판정 기준은 플러그인 references다. 색인을 갱신하고 검증 스크립트를 실행한다.
- [ ] **Step 2: README 수정.**
  - "이 코드가 보여주는 규약" 표 바로 아래에 1문장 추가: 파일·커밋 단위 색인은 `docs/technique-index.md`.
  - 새 절 `## 사용 방식`을 "실행" 절 다음에 추가. 표 2행: 신규 프로젝트(복사해 시작, `CLAUDE.md`와 샘플이 함께 복사된다), 기존 프로젝트(플러그인 references가 인용하는 GitHub URL로 참조). 그 아래 1문장: 복사 방법에 따라 커밋 히스토리가 유지되지 않으므로 커밋은 GitHub URL로 참조한다.
  - "정본 문서" 절: "8단계 절차"가 현행 템플릿(앵커 → 인수 셋업 → Walking Skeleton → RGB → JPA → DSL → 적대적 리뷰 → 하드닝 게이트)임을 반영해 문장을 수정한다.
  - "판정 기준" 절과 첫 문단의 "`GET /members/{id}` 하나만 다루는 Walking Skeleton" 서술은 변경하지 않는다(현재 사실이다).
- [ ] **Step 3: 검증** — `bash scripts/verify-index.sh CLAUDE.md` 와 `bash scripts/verify-index.sh README.md` → 둘 다 `0 failed`. `wc -l CLAUDE.md` ≤ 60. `grep -c "지어내" CLAUDE.md README.md docs/technique-index.md` → 모두 0.
- [ ] **Step 4: 커밋** — 제목: `docs: AI 진입 문서(CLAUDE.md)와 사용 방식을 추가한다`

**Output Format:** `CLAUDE.md` 1개, README diff. Step 3의 명령 결과.
**Failure Conditions:** `CLAUDE.md`가 색인 내용을 복제했다. 아직 없는 장바구니 샘플을 README나 `CLAUDE.md`에 서술했다. README의 판정 기준 절이 변경됐다.

---

### Task 5: 전체 검증과 보고

- [ ] **Step 1:** `bash scripts/verify-index.test.sh` → `9 passed, 0 failed`.
- [ ] **Step 2:** `bash scripts/verify-index.sh` → `0 failed`.
- [ ] **Step 3:** `./gradlew test`. docker가 실행 중이 아니면 `./gradlew test --tests '*InMemory*'`를 실행하고 전체 테스트를 실행하지 못한 사실을 보고에 적는다. Java 코드를 변경하지 않았으므로 결과는 작업 전과 같아야 한다.
- [ ] **Step 4:** `git log --oneline main..HEAD` 와 `git status --short`(비어 있어야 한다)를 보고에 포함한다.
- [ ] **Step 5:** 사용자에게 보고하고 push·merge 여부를 묻는다. 색인의 커밋 URL은 이미 `origin/main`에 있는 커밋만 참조하므로 merge 전에도 검증이 성립한다.

**Output Format:** 실행한 명령과 결과 표, 커밋 목록, 사용자 확인이 필요한 항목(push·merge).
**Failure Conditions:** 실행하지 않은 검증을 통과로 보고했다. 사용자 확인 없이 push했다.
