# AI와 Pair로 CalculateCartTotal을 TDD로 구현하기 (Web App)

.feature 경로: src/test/resources/pe/msbaek/tmpl/ordering/calculate-cart-total.feature
경계 기록: docs/cart-boundaries.md
요구사항 원천: docs/cart-plan-input.md (§2a 합계 계산)

## 전체적인 절차
- [x] 1. 앵커 작성 (규칙 + 예제 검산표 + 미확정)
- [x] 2. 인수 테스트 셋업 (.feature + Runner, 미구현은 @pending — .feature가 시나리오의 실행되는 정본)
- [x] 3. Walking Skeleton 구현
- [x] 4. 테스트 구현 (RGB 사이클 — 각 Green이 자기 시나리오 @pending 해제)
- [x] 5. JPA Repository 완성 (계약 테스트로 InMemory와 동등성 검증)
- [x] 6. DSL 개선 (Steps·Protocol Driver·Test Data Builder)
- [x] 7. 적대적 리뷰 (high 기어 또는 폭발 반경(blast radius) high-stakes 시 — 5·6을 마친 뒤 실행, diff가 전체 구현을 포함해야 함)
- [x] 8. 하드닝 게이트 (① CRAP·DRY 분석 → ② /system-wide-refactoring → ③ mutation 대표 파일 1개 — 제안만, 실행은 사용자 결정)

## 규칙

1. 합계 계산의 대상은 저장된 장바구니다. 요청은 장바구니 식별자를 지정한다.
2. 장바구니는 0개 이상의 라인을 가진다. 라인은 (상품, 단가, 수량)이다. 수량은 1 이상이다.
3. 장바구니 안에서 상품은 유일하다. 같은 상품은 두 라인 이상으로 담기지 않는다.
4. 상품 합계는 모든 라인의 (단가 × 수량)의 합이다.
5. 배송비는 주문당 3,000원 고정이다. 빈 장바구니의 배송비는 0원이다. 이 값은 차감 전 금액이다. 결과의 배송비는 규칙 8을 따른다.
6. 모든 금액은 원 단위 정수이다. 금액은 음수가 될 수 없다.
7. 쿠폰 금액과 마일리지 금액은 합계 계산 요청의 입력값이다. 생략하면 0원이다. 장바구니는 쿠폰·마일리지를 저장하지 않는다.
8. 합계 계산의 결과는 상품 합계, 배송비, 최종 결제 금액 세 값이다. 결과의 상품 합계는 규칙 4의 값(할인 전)이다. 결과의 배송비는 마일리지 차감 후 고객이 부담하는 배송비(배송비 잔액)다.
9. 지정한 식별자의 장바구니가 없으면 요청을 거부한다(404). 응답 본문은 ProblemDetail 형식이다.
10. 식별자가 숫자가 아니면 요청을 거부한다(400). 응답 본문은 ProblemDetail 형식이다.
11. 쿠폰·마일리지가 음수이거나 정수가 아니면(소수, 숫자가 아닌 값) 계산 전에 요청을 거부한다(400). 응답 본문은 ProblemDetail 형식이다. 빈 값 입력과 같은 이름의 입력 중복은 범위 밖이다(plan-input §1).
12. 할인 적용 순서는 상품 합계 → 쿠폰 할인 → 마일리지 차감 → 최종 결제 금액 산출이다. 이 순서는 불변식이다. 마일리지 차감 단계가 배송비 잔액까지 정한다(규칙 15).
13. 쿠폰은 상품 합계에서 차감한다. 상품 잔액은 0원 아래로 내려가지 않는다. 초과분은 소멸한다.
14. 마일리지는 쿠폰 적용 후의 상품 잔액에서 먼저 차감한다.
15. 상품 잔액이 0원이 되면 남은 마일리지를 배송비에서 차감한다.
16. 배송비 잔액도 0원이 되면 남은 마일리지는 사용하지 않는다. 소멸이 아니라 미사용이다. 결과는 마일리지 잔액을 포함하지 않으므로 소멸과 미사용의 차이는 결과에서 관찰되지 않는다.
17. 최종 결제 금액은 상품 잔액 + 배송비 잔액이다. 최종 결제 금액은 항상 0 이상이다.

## 예제 (검산표)

출처: `docs/cart-plan-input.md` §2a 예제 1~5, P1·P2, B1~B5. 사용자가 계산했거나 확인한 값이다. plan-input은 원천이다. 이후의 수정은 이 표에 먼저 반영하고 이 표가 우선한다.

**예제 1 — 기본 흐름 (대표 입력)**

| 단계 | 계산 | 결과 | 규칙 |
|---|---|---|---|
| 상품 합계 | 10,000×2 + 5,000×1 | 25,000 | 4 |
| 쿠폰 5,000 | 25,000 − 5,000 | 20,000 | 12, 13 |
| 마일리지 3,000 | 20,000 − 3,000 | 17,000 | 14 |
| 배송비 | 차감 없음 | 3,000 | 5, 15 |
| 최종 | 17,000 + 3,000 | **20,000** | 17 |

**예제 2 — 상품가 0원 도달, 마일리지가 배송비로 넘어감**

| 단계 | 계산 | 결과 | 규칙 |
|---|---|---|---|
| 상품 합계 | 8,000×1 | 8,000 | 4 |
| 쿠폰 5,000 | 8,000 − 5,000 | 3,000 | 13 |
| 마일리지 4,000 | 상품 3,000 → 0, 잔여 1,000은 배송비로 | 상품 0 | 14, 15 |
| 배송비(차감 후) | 3,000 − 1,000 | 2,000 | 15 |
| 최종 | 0 + 2,000 | **2,000** | 17 |

이 입력은 규칙 12의 순서를 구분한다. 마일리지를 먼저 적용하면 8,000 − 4,000 = 4,000, 쿠폰 5,000으로 상품 잔액 0(초과분 1,000 소멸), 배송비 3,000으로 최종 3,000이 된다. 기대값은 2,000이다.

**예제 3 — 마일리지 차감 상한 (상품·배송비 모두 0)**

| 단계 | 계산 | 결과 | 규칙 |
|---|---|---|---|
| 상품 합계 | 8,000×1 | 8,000 | 4 |
| 쿠폰 5,000 | 8,000 − 5,000 | 3,000 | 13 |
| 마일리지 10,000 | 상품 3,000 → 0, 잔여 7,000은 배송비로 | 상품 0 | 14, 15 |
| 배송비(차감 후) | 3,000 → 0, 잔여 4,000 미사용 | 0 | 15, 16 |
| 최종 | 0 + 0 | **0** | 17 |

**예제 4 — 빈 장바구니**

| 단계 | 계산 | 결과 | 규칙 |
|---|---|---|---|
| 상품 합계 | 라인 없음 | 0 | 2, 4 |
| 배송비 | 빈 장바구니 | 0 | 5 |
| 최종 | 0 + 0 | **0** | 17 |

**예제 5 — 쿠폰이 상품 합계 초과**

| 단계 | 계산 | 결과 | 규칙 |
|---|---|---|---|
| 상품 합계 | 3,000×1 | 3,000 | 4 |
| 쿠폰 5,000 | 상품 잔액 0(−2,000 아님) | 0 | 13 |
| 마일리지 | 없음 | 0 | 7 |
| 배송비 | 고정 | 3,000 | 5 |
| 최종 | 0 + 3,000 | **3,000** | 17 |

**예제 P1 — 라인 여럿의 합산 (쿠폰·마일리지 없음)**

| 단계 | 계산 | 결과 | 규칙 |
|---|---|---|---|
| 상품 합계 | 10,000×2 + 5,000×1 | 25,000 | 4 |
| 배송비 | 고정 | 3,000 | 5 |
| 최종 | 25,000 + 3,000 | **28,000** | 7, 17 |

**예제 P2 — 라인 1개, 최소 유효 장바구니 (쿠폰·마일리지 없음)**

| 단계 | 계산 | 결과 | 규칙 |
|---|---|---|---|
| 상품 합계 | 8,000×1 | 8,000 | 2, 4 |
| 배송비 | 고정 | 3,000 | 5 |
| 최종 | 8,000 + 3,000 | **11,000** | 7, 17 |

**예제 B1 — 쿠폰 = 상품 합계 (잔액 0, 초과분 없음)**

| 단계 | 계산 | 결과 | 규칙 |
|---|---|---|---|
| 상품 합계 | 5,000×1 | 5,000 | 4 |
| 쿠폰 5,000 | 5,000 − 5,000 | 0 | 13 |
| 마일리지 | 없음 | 0 | 7 |
| 배송비 | 고정 | 3,000 | 5 |
| 최종 | 0 + 3,000 | **3,000** | 17 |

**예제 B2 — 마일리지 = 쿠폰 적용 후 상품 잔액 (배송비 차감 없음)**

| 단계 | 계산 | 결과 | 규칙 |
|---|---|---|---|
| 상품 합계 | 8,000×1 | 8,000 | 4 |
| 쿠폰 5,000 | 8,000 − 5,000 | 3,000 | 13 |
| 마일리지 3,000 | 상품 3,000 → 0, 잔여 0 | 상품 0 | 14 |
| 배송비(차감 후) | 차감 없음 | 3,000 | 15 |
| 최종 | 0 + 3,000 | **3,000** | 17 |

B1·B2는 경계값을 문서화한다. 0원 하한은 경계값에서 연속이므로 B1·B2만으로는 `>`와 `>=` 구현이 구분되지 않는다. 경계의 앞뒤는 예제 1·2·5가 구분한다.

**예제 B3 — 마일리지만 입력 (쿠폰 없음)**

| 단계 | 계산 | 결과 | 규칙 |
|---|---|---|---|
| 상품 합계 | 8,000×1 | 8,000 | 4 |
| 쿠폰 | 없음 | 8,000 | 7 |
| 마일리지 3,000 | 8,000 − 3,000 | 5,000 | 14 |
| 배송비(차감 후) | 차감 없음 | 3,000 | 15 |
| 최종 | 5,000 + 3,000 | **8,000** | 17 |

**예제 B4 — 쿠폰 없이 마일리지가 상품 합계를 넘음**

| 단계 | 계산 | 결과 | 규칙 |
|---|---|---|---|
| 상품 합계 | 8,000×1 | 8,000 | 4 |
| 쿠폰 | 없음 | 8,000 | 7 |
| 마일리지 10,000 | 상품 8,000 → 0, 잔여 2,000은 배송비로 | 상품 0 | 14, 15 |
| 배송비(차감 후) | 3,000 − 2,000 | 1,000 | 15 |
| 최종 | 0 + 1,000 | **1,000** | 17 |

**예제 B5 — 쿠폰이 상품 합계를 넘고 마일리지가 있음**

| 단계 | 계산 | 결과 | 규칙 |
|---|---|---|---|
| 상품 합계 | 3,000×1 | 3,000 | 4 |
| 쿠폰 5,000 | 상품 잔액 0(초과분 소멸) | 0 | 13 |
| 마일리지 1,000 | 상품 잔액 0, 1,000 전부 배송비로 | 상품 0 | 14, 15 |
| 배송비(차감 후) | 3,000 − 1,000 | 2,000 | 15 |
| 최종 | 0 + 2,000 | **2,000** | 17 |

B4·B5는 적대적 리뷰(7단계)가 발견한 공백을 닫는다. 남은 마일리지의 배송비 차감이 쿠폰 유무와 쿠폰 후 상품 잔액의 크기에 의존하지 않는다는 것을 검증한다.

**결과 세 값 (규칙 8)** — 위 예제의 (상품 합계 / 배송비 / 최종 결제 금액). 배송비는 차감 후의 값이다.

| 예제 | 쿠폰 | 마일리지 | 상품 합계 | 배송비 | 최종 결제 금액 |
|---|---|---|---|---|---|
| 1 | 5,000 | 3,000 | 25,000 | 3,000 | 20,000 |
| 2 | 5,000 | 4,000 | 8,000 | 2,000 | 2,000 |
| 3 | 5,000 | 10,000 | 8,000 | 0 | 0 |
| 4 | 없음 | 없음 | 0 | 0 | 0 |
| 5 | 5,000 | 없음 | 3,000 | 3,000 | 3,000 |
| P1 | 없음 | 없음 | 25,000 | 3,000 | 28,000 |
| P2 | 없음 | 없음 | 8,000 | 3,000 | 11,000 |
| B1 | 5,000 | 없음 | 5,000 | 3,000 | 3,000 |
| B2 | 5,000 | 3,000 | 8,000 | 3,000 | 3,000 |
| B3 | 없음 | 3,000 | 8,000 | 3,000 | 8,000 |
| B4 | 없음 | 10,000 | 8,000 | 1,000 | 1,000 |
| B5 | 5,000 | 1,000 | 3,000 | 2,000 | 2,000 |

**거부 예제 (규칙 9~11)** — 수치 계산이 없다. 입력값은 `member` 샘플의 테스트와 같은 값을 사용한다.

| 예제 | 입력 | 결과 | 규칙 |
|---|---|---|---|
| 거부-1 | 장바구니 식별자 999 (저장된 장바구니 없음) | 404 | 9 |
| 거부-2 | 장바구니 식별자 `abc` | 400 | 10 |
| 거부-3 | 쿠폰 −1 | 400 | 11 |
| 거부-4 | 마일리지 −1 | 400 | 11 |
| 거부-5 | 쿠폰 `abc` | 400 | 11 |

## 미확정

1. 규칙 3(상품 유일)의 위반은 어디에서 거부하는가? 장바구니에 담는 기능을 구현하는 plan에서 결정한다. Phase 2에는 위반을 만드는 경로가 없다. 규칙 2(수량 1 이상)와 규칙 6(금액은 음수 불가)의 라인 데이터 위반도 같다.
2. 장바구니가 없고 쿠폰·마일리지도 잘못된 요청은 404인가 400인가? 규칙 9와 11은 두 거부의 우선순위를 정하지 않는다. 시나리오와 테스트로 고정하지 않는다. 현재 구현은 조회 전에 검증하므로 400이다.
3. 쿠폰·마일리지의 숫자 형식은 어디까지 허용하는가? 규칙 11은 정수가 아닌 값을 거부한다. Spring의 `long` 변환은 `0x1388`, `#1388`, `+5000`, `5 000`(공백), `05000`, 아랍-인도 숫자를 5,000으로 받아들인다(7단계에서 실행으로 확인). 코드를 변경하지 않았다. 엄격한 형식이 필요해지면 문자열로 받아 검증한다.
4. 금액이 `long` 범위를 넘으면 어떤 응답인가? `Cart.total`은 `ArithmeticException`을 던진다. 이 예외의 HTTP 응답은 정하지 않았고 테스트로 고정하지 않았다. 라인의 단가·수량 상한은 범위 밖이다(plan-input §1).

결정된 항목 (2026-12-19):

- 결과의 배송비는 마일리지 차감 후 고객이 부담하는 배송비다(규칙 8). 사용자 결정. 처음에는 차감 전 값으로 정했으나, 그 경우 규칙 14·15가 결과에서 관찰되지 않아 변경했다(critic M1).
- 경계 예제 B3(마일리지만 입력)은 사용자가 수치를 확인했다(critic M5).
- 같은 쿠폰·마일리지 입력의 반복, 쿠폰·마일리지의 상한, 빈 값 입력은 범위에서 제외한다(plan-input §1). 권장안 적용(critic M4).
- 경계 예제 B1·B2와 예제 2의 순서 구분은 사용자가 수치를 확인했다.
- 거부 예제의 입력값은 `member` 샘플과 같은 999, `abc`를 사용한다. 404의 `detail`은 `member`와 같은 형식(`장바구니를 찾을 수 없습니다: id=999`)이다. 권장안 적용.
- 소수로 입력된 쿠폰·마일리지는 거부한다(규칙 11). 근거: 규칙 6. 권장안 적용.
- 예제 5의 라인 구성은 3,000×1이다. 원천은 상품 합계 3,000만 적는다. 기대값(3,000 / 3,000 / 3,000)은 변경하지 않았다. 권장안 적용.
- HTTP 형태는 `GET /carts/{cartId}/total?coupon=5000&mileage=3000`이다. 합계 계산은 상태를 변경하지 않는다. 권장안 적용.

결정된 항목 (2026-12-20, 7단계 적대적 리뷰):

- 경계 예제 B4·B5는 리뷰어가 계산하고 사용자가 수치를 확인했다.
- 금액 계산은 `Cart`가 수행한다. Controller에서 `Cart.total(coupon, mileage)`로 옮겼다. 사용자 결정.
- 금액 연산이 `long` 범위를 넘으면 틀린 금액 대신 예외로 실패한다. 사용자 결정.

## 1. 요구사항 — 도메인 규칙(0층) + User Story

### 도메인 규칙 (0층)

- 규칙 문장의 정본은 `## 규칙`이다. 이 절은 규칙 번호를 분류만 한다.
- 범위는 합계 계산(`docs/cart-plan-input.md` §2a)이다. 주문 전환(§2b)은 Phase 3이다. 제외 항목은 plan-input §1을 따른다.
- 기본 규칙
    - 규칙 1~8 — 대상 장바구니, 라인 구성, 상품 유일, 상품 합계, 배송비, 금액 단위, 쿠폰·마일리지 입력, 결과 세 값
- 특별 규칙 — 대상 장바구니를 찾지 못하거나 입력이 잘못되면 계산하지 않는다
    - 규칙 9~11 — 없는 장바구니(404), 숫자가 아닌 식별자(400), 음수·숫자가 아닌 쿠폰·마일리지(400). 응답 본문은 `member` 샘플과 같은 ProblemDetail 형식이다
- 특별 규칙 — 할인 적용 순서가 불변식이다
    - 규칙 12~17 — 적용 순서, 쿠폰 하한, 마일리지의 상품 잔액 우선 차감, 배송비 차감, 미사용 상한, 최종 결제 금액
- 검산 전개
    - 대표 입력은 `## 예제 (검산표)`의 예제 1이다. 일반 입력은 예제 P1이다. 경계 입력은 예제 2~5, P2, B1~B3이다.
    - 숫자의 정본은 `## 예제 (검산표)` 하나다.
    - §2 Gherkin의 `Examples` 표와 `.feature`는 `## 예제 (검산표)`의 복사본이다. 값이 다르면 `## 예제 (검산표)`가 맞고 복사본이 틀린 것이다.
    - 수치를 고칠 때는 `## 예제 (검산표)`를 먼저 고치고 복사본에 반영한다.

### User Story (기능 나열)

#### US-1 — 쿠폰·마일리지 없는 최종 결제 금액 확인

    As a    장바구니에 상품을 담은 고객
    I want  상품 합계와 배송비가 합산된 최종 결제 금액을 알기를
    So that 직접 계산하지 않아도 결제 전에 부담액을 알고 구매를 결정할 수 있다

- 포함 규칙: 1~10. 쿠폰·마일리지는 생략한다(규칙 7). 예제: P1, P2, 4
- Valuable: plan-input §3 합계 계산 행의 고객 가치를 쿠폰·마일리지가 없는 요청으로 한정한 분할이다
- Small: 상품 합계와 배송비 계산만 다룬다. 쿠폰·마일리지 차감은 US-2다
- Testable: 예제 P1·P2·4와 규칙 9·10의 오류 응답을 §2 Gherkin으로 검증한다

#### US-2 — 쿠폰·마일리지가 반영된 최종 결제 금액 확인 (주 스토리)

    As a    장바구니에 상품을 담은 고객
    I want  쿠폰·마일리지가 반영된 최종 결제 금액을 알기를
    So that 직접 계산하지 않아도 결제 전에 부담액을 알고 구매를 결정할 수 있다

- 포함 규칙: US-1의 규칙에 11~17을 더한다. 예제: 1, 2, 3, 5, B1, B2, B3
- Valuable: So that은 plan-input §3 합계 계산 행의 고객 가치 그대로다
- Small: 할인 적용 계산만 다룬다. 장바구니는 쿠폰·마일리지를 저장하지 않는다(규칙 7)
- Testable: 예제 1·2·3·5, B1~B3과 규칙 11의 오류 응답을 §2 Gherkin으로 검증한다

## 2. Gherkin Scenario 작성

(이 표의 수치는 §1 검산 전개(`## 예제 (검산표)`)의 복사본이다. 값이 다르면 검산 전개가 맞고 이 표가 틀린 것이다. `/cucumber-acceptance` 적용 시 실행되는 파일은 `.feature`다.)

- `예제` 열은 `## 예제 (검산표)`의 예제 번호다. `거부-N`은 "거부 예제" 표의 번호다.
- 수치는 천 단위 구분 기호를 제거해 옮겼다. 음수 부호는 ASCII `-`로 옮겼다. 값은 같다.
- `없음`은 입력 생략이다. 생략한 값은 0원이다(규칙 7).
- 라인은 `단가×수량`으로 표기한다. 여러 라인은 `+`로 잇는다. 라인마다 다른 상품이다(규칙 3).
- 결과의 배송비는 마일리지 차감 후의 값이다(규칙 8).
- 거부 시나리오의 Step은 응답 본문 전체를 raw body로 승인한다. 본문 형식(ProblemDetail)과 `detail` 문구가 승인 파일로 고정된다.

```gherkin
Feature: 장바구니 합계 계산
  합계 계산의 결과는 상품 합계(할인 전), 배송비(마일리지 차감 후), 최종 결제 금액 세 값이다.

  # US-1
  Rule: 쿠폰·마일리지가 없으면 최종 결제 금액은 상품 합계와 배송비의 합이다

    Scenario Outline: 예제 <예제>. 상품 합계에 배송비를 더한다
      Given 라인이 <라인>인 장바구니가 저장되어 있다
      When 쿠폰·마일리지 없이 합계를 계산하면
      Then 상품 합계는 <상품합계>원이다
      And 배송비는 <배송비>원이다
      And 최종 결제 금액은 <최종결제금액>원이다

      Examples:
        | 예제 | 라인             | 상품합계 | 배송비 | 최종결제금액 | 걸리는 규칙              |
        | P1   | 10000×2 + 5000×1 | 25000    | 3000   | 28000        | 라인 여럿의 합산(4)      |
        | P2   | 8000×1           | 8000     | 3000   | 11000        | 최소 유효 장바구니(2, 4) |

    Scenario: 예제 4. 빈 장바구니는 배송비도 0원이다
      Given 라인이 없는 장바구니가 저장되어 있다
      When 쿠폰·마일리지 없이 합계를 계산하면
      Then 상품 합계는 0원이다
      And 배송비는 0원이다
      And 최종 결제 금액은 0원이다

  # US-2
  Rule: 할인은 쿠폰 → 마일리지 순서로 적용하고 마일리지는 상품 잔액에서 먼저 차감한다

    Scenario Outline: 예제 <예제>. 쿠폰을 먼저 차감하고 마일리지를 차감한다
      Given 라인이 <라인>인 장바구니가 저장되어 있다
      When 쿠폰 <쿠폰>, 마일리지 <마일리지> 조건으로 합계를 계산하면
      Then 상품 합계는 <상품합계>원이다
      And 배송비는 <배송비>원이다
      And 최종 결제 금액은 <최종결제금액>원이다

      Examples:
        | 예제 | 라인             | 쿠폰 | 마일리지 | 상품합계 | 배송비 | 최종결제금액 | 걸리는 규칙                                        |
        | 1    | 10000×2 + 5000×1 | 5000 | 3000     | 25000    | 3000   | 20000        | 대표: 두 차감 모두 상품 잔액 안(13, 14)            |
        | B1   | 5000×1           | 5000 | 없음     | 5000     | 3000   | 3000         | 경계 문서화: 쿠폰 = 상품 합계(13)                  |
        | 5    | 3000×1           | 5000 | 없음     | 3000     | 3000   | 3000         | 쿠폰 > 상품 합계, 초과분 소멸(13)                  |
        | B3   | 8000×1           | 없음 | 3000     | 8000     | 3000   | 8000         | 마일리지만 입력(7, 14)                             |
        | B2   | 8000×1           | 5000 | 3000     | 8000     | 3000   | 3000         | 경계 문서화: 마일리지 = 쿠폰 후 상품 잔액(14, 15)  |
        | 2    | 8000×1           | 5000 | 4000     | 8000     | 2000   | 2000         | 남은 마일리지를 배송비에서 차감, 순서 구분(12, 15) |
        | 3    | 8000×1           | 5000 | 10000    | 8000     | 0      | 0            | 차감 상한, 남은 마일리지 미사용(16, 17)            |
        | B4   | 8000×1           | 없음 | 10000    | 8000     | 1000   | 1000         | 쿠폰 없이 남은 마일리지를 배송비에서 차감(14, 15)  |
        | B5   | 3000×1           | 5000 | 1000     | 3000     | 2000   | 2000         | 쿠폰 초과 후 마일리지 전부를 배송비에서 차감(13, 15) |

  # US-1, US-2
  Rule: 잘못된 요청은 계산하지 않고 거부한다

    Scenario: 거부-1. 저장되지 않은 장바구니의 합계는 계산하지 않는다
      Given 식별자가 999인 장바구니는 저장되어 있지 않다
      When 식별자 999로 합계를 계산하면
      Then 요청은 상태 404로 거부된다
      And 응답 본문은 ProblemDetail 형식이다

    Scenario: 거부-2. 숫자가 아닌 식별자의 요청은 거부한다
      When 식별자 abc로 합계를 계산하면
      Then 요청은 상태 400으로 거부된다
      And 응답 본문은 ProblemDetail 형식이다

    Scenario Outline: <예제>. 음수이거나 숫자가 아닌 쿠폰·마일리지는 계산 전에 거부한다
      Given 장바구니가 저장되어 있다
      When 쿠폰 <쿠폰>, 마일리지 <마일리지> 조건으로 합계를 계산하면
      Then 요청은 상태 400으로 거부된다
      And 응답 본문은 ProblemDetail 형식이다

      Examples:
        | 예제   | 쿠폰 | 마일리지 | 걸리는 규칙          |
        | 거부-3 | -1   | 없음     | 음수 쿠폰(11)        |
        | 거부-4 | 없음 | -1       | 음수 마일리지(11)    |
        | 거부-5 | abc  | 없음     | 숫자가 아닌 쿠폰(11) |
```

## 3. Unit Test 목록 작성

### 장바구니 합계 계산을 위한 테스트 리스트

- 이 프로젝트는 Cucumber를 병행한다. Gherkin 시나리오와 같은 검증을 unit test로 다시 작성하지 않는다.
- 표기: `[G]`는 Gherkin 유래(programmer test 계층, 실행 정본은 `.feature`), `[U]`는 unit test 유래(분기 결합 허용).
- 기대값은 `## 예제 (검산표)`의 예제 번호를 가리킨다. 이 절에 새로 계산한 수치는 없다.
- `Red 예상`은 프로덕션 코드 변경이 필요한 항목이다. `Green 예상`은 직전 항목의 구현 또는 Spring 기본 동작으로 통과할 것으로 예상하는 확인 항목이다. Green 예상 항목은 테스트(와 승인 파일)만 커밋한다. 예상과 다르면 `## 배움 로그`에 기록한다.
- `.feature`의 Scenario Outline은 Examples를 항목별 블록으로 분리하고 블록마다 `@pending`을 둔다. 각 Green이 자기 블록의 태그를 해제한다. Outline의 마지막 블록을 해제하는 커밋(항목 3, 10, 16)에서 블록을 다시 합친다.
- Walking Skeleton(E-2) 후보: 예제 4(빈 장바구니). 라인·할인 계산 없이 요청 → 조회 → 응답 전 계층을 관통한다.
- 클래스 이름·메서드 시그니처는 확정하지 않는다. Red 단계가 인터페이스를 설계한다.

### (a) Gherkin에 없는 세밀 분기 unit test

(b)의 `[U]` 항목 2건의 설명이다. 체크는 (b)에서 한다.

- 쿠폰 0·마일리지 0을 명시한 요청은 생략한 요청과 같은 결과다(규칙 7). P2의 라인으로 확인하고 기대값은 예제 P2다.
- 정수가 아닌 쿠폰·마일리지의 입력 변형(소수 쿠폰 1.5, 소수 마일리지 1.5, 숫자가 아닌 마일리지 abc)은 400으로 거부한다(규칙 11). Gherkin은 대표 3건(거부-3·4·5)만 담는다.

property-based 후보 (후보로만 표시, 채택은 Red 단계에서 결정)

결정(2026-12-20): 채택하지 않았다. property 테스트 도구(jqwik) 의존성이 없고, RGB 동안 계산이 Controller에 있어 실행 비용이 컸다. 7단계에서 계산을 `Cart`로 옮긴 뒤에는 `CartTest`가 Spring 없이 실행된다. 후보 A·B가 탐지했을 overflow는 `CartTest`의 예제 3건으로 검증한다. property 테스트는 도구가 필요해지는 시점에 추가한다.

- 후보 A: 임의의 라인·쿠폰·마일리지에 대해 최종 결제 금액 ≥ 0 (규칙 17)
- 후보 B: 임의의 라인·쿠폰·마일리지에 대해 최종 결제 금액 ≤ 상품 합계 + 규칙 5의 배송비 (할인은 금액을 늘리지 않는다)
- 후보 C: 임의의 라인에 대해 쿠폰·마일리지가 둘 다 생략이면 최종 결제 금액 = 상품 합계 + 규칙 5의 배송비 (규칙 7)

### (b) RGB 구현 순서 (Degenerate → General)

도출: 가장 일반적인 예제 3(쿠폰·마일리지·배송비 차감·상한)에서 시작해 한 번에 한 규칙을 걷어내며 내려간 뒤 reverse 정렬했다. 대표 입력인 예제 1과 경계 문서화 예제 B2는 확인 항목으로 삽입했다. 거슬러 내려간 경로는 마일리지 상한(3) → 배송비 차감(2) → 마일리지(B3) → 쿠폰 하한(5) → 쿠폰(B1) → 라인 합산(P1) → 라인 1개(P2) → 빈 장바구니(4)다. 거부는 계산 규칙과 독립이므로 마지막에 둔다.

도메인 계산 (순수 계산 객체가 한 번에 한 규칙씩 일반화된다)

RGB 동안 계산은 `CartTotalController.total`에 있었다. Green은 통과만 시키고 Blue는 같은 클래스 안에서만 정리하기 때문이다. 7단계에서 `/system-wide-refactoring`으로 `Cart.total`로 옮겼다(커밋 `5bcae98`, `cc7a00a`).

- [x] 1. [G] 예제 4 — 빈 장바구니는 상품 합계·배송비·최종 결제 금액이 모두 0원이다 — Walking Skeleton
- [x] 2. [G] 예제 P2 — 라인 1개는 상품 합계에 배송비를 더한다 — Red 예상
- [x] 3. [G] 예제 P1 — 라인 여럿은 (단가 × 수량)을 합산한다 — Red 예상
- [x] 4. [G] 예제 B1 — 쿠폰을 상품 합계에서 차감한다 — Red 예상
- [x] 5. [G] 예제 5 — 쿠폰이 상품 합계를 넘으면 상품 잔액은 0원이고 초과분은 소멸한다 — Red 예상
- [x] 6. [G] 예제 B3 — 쿠폰 없이 마일리지를 상품 잔액에서 차감한다 — Red 예상
- [x] 7. [G] 예제 1 — 쿠폰 후 상품 잔액에서 마일리지를 차감한다 (핵심 시나리오) — Green 예상
- [x] 8. [G] 예제 B2 — 마일리지가 쿠폰 후 상품 잔액과 같으면 배송비는 3,000원 그대로다 — Green 예상
- [x] 9. [G] 예제 2 — 상품 잔액이 0원이 되면 남은 마일리지를 배송비에서 차감한다 (순서 구분) — Red 예상
- [x] 10. [G] 예제 3 — 배송비도 0원이 되면 최종 결제 금액은 0원이다 — Red 예상

입력 처리와 거부 (web 계층, API 수준 테스트. 거부는 응답 본문 raw 승인)

- [x] 11. [U] 쿠폰 0·마일리지 0을 명시한 요청은 생략한 요청과 같은 결과다 (기대값 예제 P2) — Green 예상

- [x] 12. [G] 거부-2 — 숫자가 아닌 식별자는 400으로 거부한다 — Green 예상(Spring 기본 동작)
- [x] 13. [G] 거부-1 — 저장되지 않은 장바구니는 404로 거부한다 — Red 예상
- [x] 14. [G] 거부-3 — 음수 쿠폰은 400으로 거부한다 — Red 예상
- [x] 15. [G] 거부-4 — 음수 마일리지는 400으로 거부한다 — Red 예상
- [x] 16. [G] 거부-5 — 숫자가 아닌 쿠폰은 400으로 거부한다 — Green 예상(Spring 기본 동작)
- [x] 17. [U] 정수가 아닌 쿠폰·마일리지의 입력 변형(1.5, 1.5, abc)은 400으로 거부한다 — Green 예상(Spring 기본 동작)

적대적 리뷰(7단계)가 추가한 항목

- [x] 18. [G] 예제 B4 — 쿠폰 없이 마일리지가 상품 합계를 넘으면 남은 마일리지를 배송비에서 차감한다 — Green 예상
- [x] 19. [G] 예제 B5 — 쿠폰이 상품 합계를 넘으면 마일리지 전부를 배송비에서 차감한다 — Green 예상

### Gherkin과의 중복 점검

- Gherkin 시나리오 15건(P1, P2, 4, 1, B1, B2, B3, 2, 3, 5, 거부-1~5)은 (b)에 `[G]`로만 나열했다. unit test로 다시 쓰지 않았다.
- `[U]` 2건은 Gherkin에 없는 입력이다. 규칙 7·11의 분기다.
- 결과 세 값(규칙 8)의 검증은 Gherkin의 Then 세 줄이 담당한다. 별도 unit test를 만들지 않았다.
- 미확정 2(404와 400의 우선순위)와 규칙 3 위반은 항목에 넣지 않았다.

### critic 검증 반영 (1차, 2026-12-19)

- M1: 결과의 배송비를 차감 후 값으로 변경했다(규칙 8). 규칙 14·15가 예제 1·2·3의 배송비로 검증된다. 규칙 16의 소멸·미사용 차이는 관찰되지 않는다고 규칙에 적었다.
- M2: Red가 되지 않는 항목을 `Green 예상`으로 표시했다. 0 명시 항목은 쿠폰·마일리지 구현 뒤로 옮겼다. 정수가 아닌 입력의 unit test 3건은 1건으로 합쳤다.
- M3: 거부 시나리오에 본문 형식 Then을 추가했다. Step이 raw body를 승인한다.
- M4: 반복 입력, 쿠폰·마일리지의 상한, 빈 값 입력을 범위에서 제외했다(plan-input §1).
- M5: 예제 B3(마일리지만 입력)을 추가했다.

### critic 검증 반영 (2차, 2026-12-19) — 통과 (critical 0, major 0, minor 8)

- 반영: `@pending` 블록 운용(m1), 규칙 5·8의 배송비 구분 문장(m2), 규칙 11의 범위 밖 입력(m3·m4), 도출 서술(m5), 항목 11의 계층(m6), plan-input §4 갱신(m8).
- 수용: Red 예상이 직전 Green의 구현 선택에 따라 달라지는 항목(3, 10, 15)은 표시를 유지한다. 예상과 다르면 `## 배움 로그`에 기록한다(m7).

## 진행 기록

기어: mid (폭발 반경(blast radius) high-stakes: 금액 계산 — 완료 시 적대적 리뷰) / 시작 커밋: f8935e1

mid 기어의 사이클별 사용자 검토는 메인 세션의 diff 검토로 대체한다. Red가 `.feature`의 `@pending` 해제뿐인 항목은 메인 세션이 해제하고 실패 메시지를 확인한다. Green의 변경이 몇 줄이고 정리할 구조가 없는 항목은 메인 세션이 Blue를 변경 없음으로 판정한다. 그 외의 Red·Green·Blue는 에이전트에 위임한다. 사용자가 질문 최소화를 지시했다(2026-12-19). 커밋 단위는 mid 그대로다(테스트 1개의 Red·Green·Blue가 커밋 1개).

### 3. Walking Skeleton

- 슬라이스: `GET /carts/{cartId}/total` → `CartTotalController` → `CartRepository`(port) → `CartRepositoryImpl`(JPA adapter) → docker MySQL.
- 관통한 시나리오는 예제 4(빈 장바구니) 하나다. `.feature`에서 이 시나리오의 `@pending`만 해제했다.
- 쓰기 API는 인수 조건에 없다. 그래서 만들지 않았다.
- Cucumber의 Given은 Driver의 `seedCart`가 repository 포트로 시드한다. JUnit API 테스트는 `@Sql`(`src/test/resources/sql/carts.sql`)로 시드한다.
- thinnest: Controller는 장바구니를 포트로 조회하고 빈 장바구니의 결과(0/0/0)를 반환한다. 합산·배송비·쿠폰·마일리지 규칙은 RGB 항목 2~10이 도입한다.
- 쿠폰·마일리지 파라미터 바인딩, 404 처리, 입력 검증은 만들지 않았다. 각각 RGB 항목 4·6, 13, 14·15의 몫이다.
- 장바구니가 없을 때의 동작은 테스트로 고정하지 않았다. 지금은 `orElseThrow()`의 `NoSuchElementException`이 처리되지 않는다.

영속성 경계 결정 (이후 모든 Controller의 기준):

| 항목 | 결정 |
|---|---|
| OSIV | `open-in-view: false`(기존 설정). `PersistenceBoundaryTest`가 커버한다 |
| 트랜잭션 경계 | Controller 메서드. 조회는 `@Transactional(readOnly = true)`. 서비스 계층을 만들지 않는다 |
| DTO 매핑 지점 | 트랜잭션 경계 안에서 `CartTotalResponse`(record, 금액 타입 `long`)를 만든다. 엔티티를 반환하지 않는다 |
| 연관관계 로딩 | 라인 컬렉션은 항목 2에서 LAZY로 매핑한다. 조회 지점(`CartRepositoryJpa.findById`)에 `@EntityGraph(attributePaths = "lines")`를 선언해 명시적으로 로딩한다. 전역 EAGER를 사용하지 않는다 |
| 저장 | 명시적 `save()`. 지금은 쓰기 경로가 없다 |
| id | `@GeneratedValue(strategy = IDENTITY)`. 저장소가 id를 부여한다. in-memory 어댑터도 같다 |

- 라인 매핑은 skeleton에 포함하지 않았다.
    - 근거 1(thinnest): 예제 4는 라인이 없다. 이 슬라이스의 어떤 테스트도 라인 값을 관찰하지 않는다.
    - 근거 2: 매핑을 지금 추가하면 실패하는 테스트 없이 프로덕션 코드를 작성하게 된다. 매핑 오류가 항목 2까지 탐지되지 않는다.
    - 근거 3: 연관관계가 없는 상태에서 경계 위치를 먼저 확정한 선례가 `member` 샘플이다.
    - 버린 대안: 라인 매핑과 `@EntityGraph`를 skeleton에 포함. 인프라 미지수(컬렉션 매핑)를 항목 2의 도메인 미지수와 분리하는 장점이 있다. 하지만 위 근거 1·2 때문에 버렸다.
- `seedCart`는 빈 목록만 저장한다. 라인이 있으면 `PendingException`을 발생시킨다. 라인이 있는 시나리오는 아직 `@pending`이다.
- `save()` 누출 가드는 추가하지 않았다. 쓰기 경로가 없고 `Cart`에 변경 가능한 필드가 없다. 조회 경로는 `readOnly = true`(FlushMode MANUAL)가 가드를 겸한다.

데이터 격리:

- Cucumber 시나리오는 롤백이나 정리 없이 격리한다. 각 시나리오는 DB가 생성한 id로 장바구니를 저장하고 그 장바구니만 조회한다.
- 테스트 트랜잭션 롤백을 사용하지 않은 이유: 테스트 트랜잭션 안에서는 JSON 직렬화까지 같은 트랜잭션에서 실행된다. 그러면 OSIV off·DTO 반환이 차단하는 LAZY 접근 오류가 테스트에서 보이지 않는다.
- 시나리오가 남긴 `cart` 행은 삭제하지 않는다. 테스트와 `bootRun`이 같은 DB를 사용하는 것은 `member` 샘플에서 수용한 사항(M5)이다.
- `CartTotalApiTest`의 `@Sql`은 id 1의 행만 삭제하고 다시 넣는다. 다른 행은 건드리지 않는다.
- 5단계에서 추가한 계약 테스트(JPA, `CartRepositoryImplTest`)는 각 테스트의 실행 전후에 `cart` 전체를 삭제한다. Cucumber 시나리오와 `@Sql` 테스트는 자기 행을 실행 시점에 시드하므로 영향이 없다. 상세는 `### 5. JPA Repository` 절에 있다.

JSON 필드명:

| 결과 값 | 필드명 | 근거 |
|---|---|---|
| 상품 합계(할인 전) | `itemsTotal` | Driver의 가정값을 유지했다 |
| 배송비(마일리지 차감 후) | `shippingFee` | Gherkin의 "배송비"와 같은 말이다. 차감 후 값이라는 정의는 규칙 8이 정한다 |
| 최종 결제 금액 | `paymentAmount` | Driver의 가정값 `payable`은 형용사다. 필드명에서 "결제 가능 여부(boolean)"로 오독될 수 있다 |

- 필드명은 `CartTotalApi.totalOf` 한 곳에서만 읽는다.
- Driver의 `CartTotal` record 구성 요소와 Steps의 메서드명도 `paymentAmount`로 변경했다.

raw body 승인과 관통 확인:

- `CartTotalApiTest.returnsTotalOfEmptyCartSeededBySqlScript.approved.txt`: `{"itemsTotal":0,"shippingFee":0,"paymentAmount":0}`
- 관통 확인: p6spy 로그에서 시나리오의 `insert into cart values ( )`와 `select c1_0.id from cart c1_0 where c1_0.id=?`를 확인했다. 연결은 `com.mysql.cj.jdbc.ConnectionImpl`이고 DDL은 `engine=InnoDB`다.

실패 주입:

| 주입 | 결과 |
|---|---|
| `paymentAmount`를 1로 반환 | 예제 4 시나리오와 `CartTotalApiTest` 모두 실패 |
| 응답 DTO에 필드 `currency` 추가 | `CartTotalApiTest`만 실패. 예제 4 시나리오는 통과 |
| Controller의 `findById` 호출 삭제 | 전체 통과(검증 공백) |

- 조회 호출의 존재는 지금 SQL 로그로만 확인된다. 거부-1(항목 13)의 404 시나리오가 이 공백을 커버한다.
- Controller의 `@Transactional(readOnly = true)`를 제거해도 실패하는 테스트가 없다. `member` 샘플과 같은 공백이다. skeleton 시점의 이유는 지연 로딩(LAZY) 연관이 없다는 것이었다. 항목 2 이후의 이유는 다르다: 라인은 LAZY지만 `@EntityGraph`가 조회에서 함께 로딩하므로 트랜잭션 밖에서도 접근된다(7단계에서 제거 후 전체 통과를 실행으로 확인).

5단계와 이후 항목으로 남긴 것:

- 5단계: `CartRepository` 계약 테스트(InMemory·JPA 양쪽), `InMemoryCartRepository`의 `clear()`, `inMemory` profile의 cart API 테스트.
- `InMemoryCartRepository`는 `inMemory` profile의 context가 기동하는 데 필요한 최소 구현(save·findById, 복사본 반환)만 있다. 동작을 검증하는 테스트는 없다.
- 항목 2: 라인 매핑(LAZY 컬렉션 + `CartRepositoryJpa.findById`의 `@EntityGraph`), `Cart`의 라인 생성자, `seedCart`의 라인 저장(라인마다 다른 상품 ID 부여), `carts.sql`의 라인 삭제(FK 순서).
- 항목 13: `ensureNoCart`. id가 DB에서 생성되고 DB가 실행 사이에 공유되므로 id 999가 존재할 수 있다. 존재 여부를 가정하지 않고 삭제한다.

### 4.2 예제 P2 — 라인 1개

Red 단계의 인터페이스 결정:

- `.feature`에서 P2 Examples의 `@pending`을 해제했다.
- `seedCart`는 `new Cart()` 후 라인마다 `cart.addLine(productId, unitPrice, quantity)`를 호출한다. 상품 ID는 라인 순번(1부터)으로 부여해 장바구니 안에서 중복되지 않는다(규칙 3).
- `Cart.addLine(long productId, long unitPrice, int quantity)`는 아직 없어 컴파일 실패로 Red가 된다. Green이 라인 매핑과 합산·배송비를 구현한다.

Green의 결정:

- 라인은 `@Embeddable` record `CartLine`을 `@ElementCollection`(LAZY 기본)으로 매핑했다. 라인은 식별자가 없는 `Cart` 내부 구성이라 별도 엔티티·repository가 필요 없다(RP-1).
- `CartRepositoryJpa.findById`에 `@EntityGraph(attributePaths = "lines")`를 추가했다. SQL은 `cart left join cart_line` 쿼리 1건이다. `InMemoryCartRepository`의 복사는 라인을 포함한다.
- 계산은 라인 1개(첫 라인)의 단가×수량과 배송비 3,000만 구현했다. 라인 합산은 항목 3(P1)이 Red로 드러내도록 일반화하지 않았다.

사이클 검토(메인 세션):

- Blue가 주석과 이 절에 "무료 배송 규칙"을 적었다. `## 규칙`에 없는 요구사항이어서 삭제했다.
- Green이 `cart_line`에 `(cart_id, product_id)` 유니크 제약을 추가했다. 이 제약을 요구하는 실패 테스트가 없고 미확정 1(규칙 3 위반의 거부 지점은 담기 기능을 구현할 때 결정)과 어긋나므로 제거했다.

Blue의 결정:

- 배송비 3,000을 `SHIPPING_FEE` 상수로 이름 붙였다(규칙 5).
- Walking Skeleton 단계를 설명하던 `Cart`·`CartTotalController`의 주석을 현재 상태(라인 매핑, 단일 라인 계산)로 갱신했다.

### 4.3 예제 P1 — 라인 여럿의 합산

Red:

- 오케스트레이터가 P1 Examples의 `@pending`을 해제하고 US-1 Outline의 Examples를 한 블록(P1, P2)으로 합쳤다.
- 실패 메시지는 `expected: 25000L but was: 20000L`이다. Controller가 첫 라인만 읽기 때문이다.

Green의 결정:

- 첫 라인 조회를 라인 순회 합산(`itemsTotal += 단가 × 수량`)으로 바꿨다(TPP: scalar → collection 순회).
- 배송비 상수와 응답 조립은 그대로 두었다. 계산을 다른 클래스로 옮기는 일은 Blue의 몫이다.

Blue의 결정:

- 라인 순회 합산을 같은 클래스의 private 메서드 `sumOfLines`로 추출했다. `total`이 "조회 → 합산 → 응답 조립"의 한 수준으로 읽힌다.
- 계산을 다른 클래스로 옮기는 일은 하지 않았다. 이동은 Blue 범위 밖이다.

### 4.4 예제 B1 — 쿠폰 차감

Red:

- 오케스트레이터가 B1 블록의 `@pending`을 해제했다.
- 실패 메시지는 `expected: 3000L but was: 8000L`이다. Controller가 쿠폰을 받지 않기 때문이다.

Green의 결정:

- 생략 가능한 query parameter `coupon`을 `long`(기본값 0)으로 받아 최종 결제 금액에서 차감했다. 규칙 7(생략하면 0원)을 기본값으로 표현했다.
- 상품 합계(`itemsTotal`)는 할인 전 값 그대로다(규칙 8). 0원 하한은 항목 5의 Red를 기다리며 넣지 않았다.

Blue의 결정:

- 변경 없음. Green의 변경은 쿠폰 파라미터 바인딩과 차감 두 줄이다. 메인 세션이 diff를 검토해 정리할 구조가 없다고 판단했고 `tdd-blue` 위임을 생략했다.

### 4.5 예제 5 — 쿠폰 초과분 소멸

Red:

- 오케스트레이터가 예제 5 블록의 `@pending`을 해제했다.
- 실패 메시지는 `expected: 3000L but was: 1000L`이다. 상품 잔액이 음수(3000 − 5000)가 되기 때문이다.

Green의 결정:

- 상품 잔액을 `Math.max(상품 합계 − 쿠폰, 0)`으로 바꿨다. 초과분은 배송비로 넘어가지 않는다.
- 계산을 다른 클래스로 옮기지 않았다. 구조 정리는 Blue의 몫이다.

Blue의 결정:

- 변경 없음. Green의 변경은 0원 하한 한 줄과 지역 변수 `itemsAfterCoupon`이다. 메인 세션이 diff를 검토해 변경 없음으로 판정했다.

### 4.6 예제 B3 — 마일리지 차감

Red:

- 오케스트레이터가 예제 B3 블록의 `@pending`을 해제했다.
- 실패 메시지는 `expected: 8000L but was: 11000L`이다. 컨트롤러가 마일리지를 받지 않기 때문이다.

Green의 결정:

- `mileage` query parameter(생략하면 0원)를 추가하고 쿠폰 적용 후의 상품 잔액에서 차감했다. 쿠폰 유무와 무관하게 적용된다.
- 배송비 차감과 하한은 넣지 않았다. 예제 2·3(항목 9·10)이 요구할 때 추가한다.

Blue의 결정:

- 변경 없음. Green의 변경은 마일리지 파라미터 바인딩과 차감이다. 메인 세션이 diff를 검토해 변경 없음으로 판정했다.

### 4.7 예제 1 — 쿠폰 후 마일리지 (Green 예상)

- 메인 세션이 예제 1 블록의 `@pending`을 해제했다. 프로덕션 코드 변경 없이 통과했다. 예상(Green 예상)과 같다.
- 쿠폰 차감(항목 4·5)과 마일리지 차감(항목 6)의 조합을 대표 입력으로 확인한다.

### 4.8 예제 B2 — 마일리지 = 쿠폰 후 상품 잔액 (Green 예상)

- 메인 세션이 예제 B2 블록의 `@pending`을 해제했다. 프로덕션 코드 변경 없이 통과했다. 예상(Green 예상)과 같다.
- 상품 잔액이 정확히 0원이 되는 경계다. 배송비는 3,000원 그대로다.

### 4.9 예제 2 — 남은 마일리지를 배송비에서 차감

- Red: 오케스트레이터가 예제 2 블록의 `@pending`을 해제했다. 실패 메시지는 `expected: 2000L but was: 3000L`이다.
- 실패한 것은 배송비 단언이다. 최종 결제 금액은 변경 전에도 2,000원이었다.
- Green: 마일리지 차감 후 상품 잔액이 음수이면 그 음수를 배송비에 더하고 상품 잔액을 0원으로 한다. 이 변환은 `unconditional → if`다.
- 배송비의 0원 하한은 넣지 않았다. 예제 2는 하한 없이 통과하므로, 하한은 예제 3(항목 10)이 요구할 때 추가한다.

Blue의 결정:

- 변경 없음. `total`에 쿠폰 차감, 마일리지 차감, 배송비 차감이 한 메서드에 있다. 항목 10이 배송비 하한을 추가하므로 정리는 항목 10의 Blue에서 한다.

### 4.10 예제 3 — 차감 상한

- Red: 오케스트레이터가 예제 3의 `@pending`을 해제하고 US-2 Outline의 Examples를 한 표로 합쳤다. 실패 메시지는 `expected: 0L but was: -4000L`이다.
- Green: 배송비 차감 결과를 `Math.max(..., 0)`으로 0원 이상으로 제한했다. 남은 마일리지 4,000원은 사용하지 않는다(규칙 16).
- 최종 결제 금액은 상품 잔액 0원과 배송비 0원의 합이므로 별도 하한 없이 0원이다(규칙 17).
- 정리는 이 항목 직후 Blue에서 한다.

Blue의 결정:

- Extract Variable: 재할당되던 `itemsAfterMileage`와 `shippingFee`를 제거하고, 각 값을 한 번만 할당하는 변수(상품 잔액, 남은 마일리지, 배송비 잔액)로 나눴다. 값의 이름이 앵커 용어와 대응한다.
- Extract Method: 쿠폰·마일리지·배송비 차감이 모두 "차감하되 0원 미만이 되지 않는다"는 같은 계산이므로 `deductWithFloor`로 모았다. 규칙 13·15·16의 0원 하한이 한 곳에 있다.
- Guard Clauses: 빈 장바구니의 early return은 유지했다. 빈 장바구니는 배송비도 0원이므로 이후 계산과 다른 결과를 내는 별도 경우다.
- Chunk Statements: 상품 합계, 쿠폰, 마일리지, 배송비 잔액, 응답 조립을 빈 줄로 구분했다.
- Domain Logic 이동(계산을 `Cart`나 계산 객체로 옮기는 것)은 Blue 범위 밖이라 하지 않았다.

### 4.11 쿠폰 0·마일리지 0 명시 (Green 예상)

- 테스트: `CartTotalApiTest.returnsSameBodyWhenZeroCouponAndMileageAreExplicit`이다. `coupon=0`·`mileage=0`을 명시한 요청의 raw body를 승인한다.
- 시드: `sql/cart-with-line.sql`이 id 900001의 장바구니와 8,000원 × 1 라인을 넣는다. 이 장바구니의 행만 삭제하고 다시 넣는다.
- 결과: 프로덕션 변경 없이 통과했다. 본문은 `{"itemsTotal":8000,"shippingFee":3000,"paymentAmount":11000}`로 예제 P2의 세 값과 같다. 예상과 같았다.

### 4.12 거부-2 — 숫자가 아닌 식별자 (Green 예상)

- 메인 세션이 거부-2 시나리오의 `@pending`을 해제했다. 프로덕션 코드 변경은 없다. Spring Boot의 ProblemDetail advice가 400을 응답한다. 예상(Green 예상)과 같다.
- 응답 본문을 승인했다: `CartTotalSteps.bodyIsProblemDetail.거부_2.approved.txt`. 본문은 `member` 샘플의 400과 같은 형식이다.
- 승인 Step이 처음 실행됐고 `Could not find Junit/TestNg TestCase`로 실패했다. 승인 파일의 이름과 위치를 직접 지정하는 namer(`NamerWrapper`)로 변경했다. 상세는 배움 로그에 있다.

### 4.13 거부-1 — 저장되지 않은 장바구니 404 (Red)

- `CartTotalApi.ensureNoCart`는 `JdbcTemplate`으로 id 999의 `cart_line` 행, `cart` 행 순서로 삭제한다. 프로덕션 포트에 삭제 메서드를 만들지 않는다(호출자가 없는 API이고, `@Sql` 시드와 같은 수준의 테스트 인프라다).
- Driver 생성자에 `JdbcTemplate`을 추가했고 `CartTotalSteps`, `CartTotalApiTest`의 생성 코드를 맞췄다. 시나리오의 `@pending`을 해제했다.
- 실패 메시지: `ServletException: Request processing failed: java.util.NoSuchElementException: No value present`. Controller의 `orElseThrow()` 예외가 처리되지 않아 404 단언 전에 실패했다. 의도한 이유다.

### 4.13 거부-1 Green

- `ordering`에 `CartNotFoundException`을 추가했다(`member`의 `MemberNotFoundException`과 같은 형태). Controller의 `orElseThrow`가 이 예외를 던진다.
- `web/GlobalExceptionHandler`에 404 `ProblemDetail` 처리를 추가했다. 승인한 본문은 `CartTotalSteps.bodyIsProblemDetail.거부_1.approved.txt`이고 `member`의 404 본문과 구조가 같다.
- 실패 주입: Controller의 `findById` 호출을 임시로 제거하자 이 시나리오가 실패했다. 원복했다. Walking Skeleton 절의 검증 공백("`findById` 호출을 삭제해도 전체 통과")은 닫혔다.

Blue의 결정:

- 변경 없음. Green은 `member` 샘플과 같은 형태의 예외와 handler를 추가했다. 메인 세션이 diff를 검토해 변경 없음으로 판정했다.

### 4.14 거부-3 — 음수 쿠폰 400

- Red: 오케스트레이터가 `@pending`을 해제했다. 실패 메시지는 `expected: 400 but was: 200`이다.
- Green: `NegativeCouponException`을 추가했다. Controller가 장바구니 조회 전에 `coupon < 0`을 검사해 던지고, `GlobalExceptionHandler`가 400 `ProblemDetail`로 변환한다. 마일리지는 검사하지 않는다(항목 15는 Red 예상 유지).
- 버린 대안: Bean Validation(`@PositiveOrZero`)이다. `spring-boot-starter-validation` 의존성이 필요하고 이 테스트 하나에는 과하다. 쿠폰·마일리지를 함께 검증하게 되는 항목 15에서 다시 판단한다.
- 순서: 검증이 조회보다 먼저다. 존재하지 않는 장바구니와 음수 쿠폰이 함께 오면 400이다. 테스트로 고정하지 않았다(미확정 2).
- 승인: `CartTotalSteps.bodyIsProblemDetail.거부_3.approved.txt`이다. 생성된 장바구니 id는 실행마다 달라서 Step이 `instance`의 id를 `{cartId}`로 치환한 뒤 승인한다.

Blue의 결정:

- 변경 없음. 메인 세션이 diff를 검토했다. 음수 마일리지 검증이 추가되는 항목 15 뒤에 예외와 handler의 중복을 함께 정리한다.

### 4.15 거부-4 — 음수 마일리지 400

- Red: 오케스트레이터가 `@pending`을 해제했다. 실패 메시지는 `expected: 400 but was: 200`이다.
- Green: `NegativeMileageException`을 추가하고 항목 14의 구조(Controller 조건 검사, 예외, 400 handler)를 마일리지에 그대로 반복했다. 승인 파일은 `CartTotalSteps.bodyIsProblemDetail.거부_4.approved.txt`이다.
- 남긴 중복: 예외 클래스 둘, handler 둘, 조건문 둘이다. Blue가 정리한다.

Blue의 결정:

- `NegativeCouponException`과 `NegativeMileageException`을 `NegativeAmountException` 하나로 합쳤다. 쿠폰·마일리지 팩토리 메서드가 각자의 메시지를 만든다.
- `GlobalExceptionHandler`의 400 handler 둘을 하나로 합쳤다. Controller의 조건문 둘은 `rejectNegative`로 묶었다.
- 근거: 같은 `ordering` 패키지 안의 중복 제거이고 규칙 11이 쿠폰·마일리지를 한 규칙으로 다룬다. 승인 파일 둘이 응답 본문을 고정한다.

### 4.16 거부-5 — 숫자가 아닌 쿠폰 400 (Green 예상)

- 메인 세션이 거부-5 블록의 `@pending`을 해제했다. 프로덕션 코드 변경은 없다. Spring Boot의 ProblemDetail advice가 400을 응답한다. 예상(Green 예상)과 같다.
- 응답 본문을 승인했다: `CartTotalSteps.bodyIsProblemDetail.거부_5.approved.txt`. 거부-2와 같은 형식이다.
- 거부 Outline의 마지막 블록이므로 Examples를 한 표로 합쳤다. `.feature`에 `@pending`이 남아 있지 않다.

### 4.17 정수가 아닌 쿠폰·마일리지 입력 변형 (Green 예상)

- 테스트: `CartTotalApiTest.rejectsNonIntegerCouponAndMileage`(`@ParameterizedTest`, 3건: 소수 쿠폰 1.5, 소수 마일리지 1.5, 마일리지 abc). 상태 400과 `application/problem+json`을 단언하고 본문을 승인한다.
- 본문 검증 방식: 케이스별 raw body 승인 3건(`NamerFactory.withParameters`로 파일명 분리). 본문의 `detail`이 거부된 파라미터 이름과 값을 담아 거부-5 승인 파일과 내용이 다르고, 상태만 단언하면 어느 파라미터가 거부됐는지 검증에서 빠진다. 승인 파일은 한 줄이라 유지 비용이 작다.
- 결과: 프로덕션 코드 변경 없이 통과했다. 예상(Green 예상)과 같다. 쿠폰 입력을 `1`로 바꾸면 그 케이스만 실패했고 원복했다.

### 4. RGB 사이클 완료 판정 (2026-12-20)

- (b)의 17개 항목이 모두 `[x]`다. `.feature`에 `@pending`이 없다. `./gradlew test --rerun-tasks`는 48건, 실패 0건, 제외 0건이다.
- 규칙과 테스트의 대응: 규칙 1·4·5·7·8·12~17은 예제 1~5, P1·P2, B1~B3의 시나리오가 검증한다. 규칙 9·10·11은 거부-1~5 시나리오와 `CartTotalApiTest`의 입력 변형 3건이 검증한다.
- 테스트가 없는 규칙: 규칙 3(상품 유일)과 규칙 2·6의 라인 데이터 제약(수량 1 이상, 금액은 음수 불가)이다. Phase 2에는 위반을 만드는 경로가 없다(`## 미확정` 1). 규칙 16의 소멸과 미사용의 차이는 결과에서 관찰되지 않는다.
- 사이클 중 목록에 추가된 항목은 없다.

### 5. JPA Repository

- repository는 세 타입이다. 포트는 `CartRepository`다. JPA 어댑터는 `CartRepositoryImpl`(`@Profile("!inMemory")`)이고 `CartRepositoryJpa`에 위임한다. in-memory 어댑터는 `InMemoryCartRepository`(`@Profile("inMemory")`)다.
- 라인 매핑과 `@EntityGraph`는 RGB 항목 2에서 완성됐다. 이 단계에서 변경한 프로덕션 코드는 `InMemoryCartRepository.clear()` 추가뿐이다.
- 계약 테스트 `CartRepositoryContractTest`를 `InMemoryCartRepositoryTest`(Spring 없음)와 `CartRepositoryImplTest`(docker MySQL) 양쪽에서 실행한다.
- `CartRepositoryImplTest`의 annotation 구성은 `MemberRepositoryImplTest`와 같다(`@DataJpaTest`, `@AutoConfigureTestDatabase(replace = NONE)`, `@Import(CartRepositoryImpl.class)`, `local` profile).
- 테스트 목록의 정본은 `CartRepositoryContractTest.java` 상단의 `///` 체크리스트다.

계약 테스트 목록 (7건, 어댑터 2개에서 실행해 14건):

1. 계약 테스트는 트랜잭션 밖에서 실행된다 (guard)
2. 없는 id를 조회하면 빈 결과를 돌려준다
3. 저장한 장바구니를 id로 다시 찾는다 (라인 없음)
4. 저장소가 id를 부여한다 (새 장바구니 둘의 id가 다르다)
5. 라인이 있는 장바구니를 저장하고 다시 찾으면 라인(상품 ID, 단가, 수량)이 같다
6. 조회 결과는 저장소가 가진 객체가 아니라 스냅샷이다 (조회한 장바구니에 라인을 추가해도 저장된 장바구니는 변하지 않는다)
7. 저장할 때 넘긴 객체를 저장 후에 변경해도 저장된 장바구니는 변하지 않는다 (스냅샷 조항의 저장 쪽)

계약에 넣지 않은 것:

- "같은 id로 다시 저장하면 덮어쓴다"(`member` 계약의 항목)는 넣지 않았다.
    - 근거: 포트의 프로덕션 호출자는 `CartTotalController` 하나이고 `findById`만 호출한다. `save`는 테스트 시드만 호출하고 항상 새 장바구니(id 없음)를 저장한다. 저장된 장바구니를 변경하는 인수 조건이 Phase 2에 없다.
    - 담기 기능을 구현하는 plan에서 Red 테스트와 함께 계약에 추가한다.
    - 남는 공백: `InMemoryCartRepository.save`의 `id != null` 분기에는 테스트가 없다. id가 있는 장바구니를 저장할 때 두 어댑터의 동작이 같은지는 확인하지 않았다.
- `save`의 인자 객체에 id가 설정되는지는 계약이 아니다. JPA 어댑터는 인자 객체에 id를 설정하고 in-memory 어댑터는 설정하지 않는다. 계약 테스트와 `seedCart`는 `save`의 반환값에서만 id를 읽는다.
- 라인의 순서는 계약이 아니다. 매핑에 order column이 없고 순서에 의존하는 규칙이 없다. 라인은 순서와 무관하게 비교한다.

Red와 Green:

- Red: `InMemoryCartRepositoryTest`가 `repository.clear()`를 호출해 컴파일이 실패했다(`error: cannot find symbol ... method clear()`).
- Green: `InMemoryCartRepository.clear()`를 `InMemoryMemberRepository`와 같은 형태로 추가했다. 14건이 모두 통과했다.
- 계약 테스트는 `InMemoryCartRepository`의 결함을 드러내지 않았다. Walking Skeleton과 항목 2에서 작성한 복사 구현(저장·조회 양쪽, 라인 포함)이 계약을 이미 만족했다. 이 사실은 아래 실패 주입으로 확인했다.

정리와 데이터 격리:

- `cleanUp()`은 `@BeforeEach`와 `@AfterEach` 양쪽에서 호출한다. `member` 계약 테스트는 `@AfterEach`에서만 호출한다.
    - 이유: id를 저장소가 생성하고 docker MySQL을 다른 테스트와 공유한다. 다른 테스트가 남긴 행 때문에 "없는 id"(999)가 존재할 수 있다.
- JPA 쪽 `cleanUp()`은 `CartRepositoryJpa.deleteAll()`이다(`member` 형태). `cart` 전체를 삭제한다. Cucumber 시나리오와 `@Sql` 테스트가 남긴 행도 삭제된다. 그 테스트들은 자기 행을 실행 시점에 시드하므로 영향이 없다.
- `deleteAll()`의 SQL(p6spy 로그): `select c1_0.id from cart c1_0` 1건, 모든 장바구니의 `delete from cart_line where cart_id=?`, 그 다음 모든 장바구니의 `delete from cart where id=?` 순서다. 라인을 먼저 삭제하므로 FK 순서가 유지된다. 첫 실행에서 누적된 530행을 삭제했다.
- `local` profile의 `bootRun`도 같은 DB를 사용하므로 계약 테스트 실행은 개발 DB의 `cart` 데이터를 삭제한다. `member` 샘플에서 수용한 사항(M5)과 같다.

트랜잭션 밖 실행과 DB 왕복:

- 계약 테스트는 부모 클래스의 `@Transactional(propagation = NOT_SUPPORTED)`로 트랜잭션 밖에서 실행된다. guard 테스트가 `TestTransaction.isActive() == false`를 단언한다.
- 항목 5의 SQL(p6spy 로그): `insert into cart values ( )` 1건, `insert into cart_line (...)` 2건, `select ... from cart c1_0 left join cart_line l1_0 on c1_0.id=l1_0.cart_id where c1_0.id=?` 1건이다. 조회는 1차 캐시가 아니라 DB에서 실행됐다.
- 부모 클래스에 plain `@Transactional`을 선언하면 guard와 스냅샷 테스트 2건만 실패하고 라인 왕복 테스트는 통과한다(아래 표 I7). 1차 캐시가 왕복을 대신 응답한다. 그래서 왕복 테스트는 guard를 대신하지 못한다.

실패 주입 (각 주입마다 전체 테스트 62건을 실행했다. 주입은 모두 원복했고 파일의 SHA-256이 주입 전과 같은 것을 확인했다):

| 번호 | 주입 | 실패한 테스트 | 실패 메시지 |
|---|---|---|---|
| I1 | `InMemoryCartRepository.findById`가 복사본 대신 저장된 인스턴스를 반환 | in-memory: 항목 6 (1건) | `Expected size: 2 but was: 3` |
| I2 | `InMemoryCartRepository.save`가 복사본 대신 인자 객체를 저장 | in-memory: 항목 7 (1건) | `Expected size: 2 but was: 3` |
| I3 | `InMemoryCartRepository`의 복사에서 라인 복사를 제거 | in-memory: 항목 5·6·7 (3건) | 항목 5: `Expecting actual: [] to contain exactly in any order` |
| I4 | `InMemoryCartRepository.save`가 고정 id(1)를 부여 | in-memory: 항목 4 (1건) | `Expecting actual: 1L not to be equal to: 1L` |
| I5 | `InMemoryCartRepository.findById`가 없는 id에도 장바구니를 반환 | in-memory: 항목 2 (1건) | `Expecting an empty Optional but was containing value` |
| I6 | `InMemoryCartRepository.save`가 저장하지 않음 | in-memory: 항목 3·5·6·7 (4건) | `NoSuchElementException: No value present` |
| I7 | 계약 테스트 부모 클래스의 `NOT_SUPPORTED`를 plain `@Transactional`로 변경 | JPA: 항목 1·6·7 (3건) | 항목 1: `Expecting value to be false but was true` |
| I8 | `CartRepositoryJpa.findById`의 `@EntityGraph` 제거 | JPA: 항목 3·5·6·7 (4건) | `LazyInitializationException: failed to lazily initialize a collection of role: pe.msbaek.tmpl.ordering.Cart.lines` |

- 모든 주입에서 실패한 테스트는 표의 테스트뿐이다. Cucumber 시나리오와 `CartTotalApiTest`는 통과했다.
- I1~I6에서 JPA 하위 클래스는 통과했다. I7·I8에서 in-memory 하위 클래스는 통과했다.

`@EntityGraph` 확인 (Walking Skeleton이 남긴 공백):

- 계약 테스트를 추가하기 전: `@EntityGraph`를 제거해도 48건이 모두 통과했다. Controller의 트랜잭션 안에서 라인이 지연 로딩되기 때문이다.
- 계약 테스트를 추가한 뒤(I8): `CartRepositoryImplTest`의 4건이 `LazyInitializationException`으로 실패했다. 나머지 58건은 통과했다.
- 포트의 계약은 "라인이 로딩된 장바구니를 돌려준다"이다. 이 계약은 이제 계약 테스트가 검증한다. 호출부가 트랜잭션 안인지와 무관하다.

repository 관련 클래스:

```mermaid
classDiagram
    class CartRepository {
        <<interface>>
        +save(Cart) Cart
        +findById(Long) Optional~Cart~
    }
    class CartRepositoryImpl
    class CartRepositoryJpa {
        <<interface>>
        +findById(Long) Optional~Cart~
    }
    class JpaRepository {
        <<interface>>
    }
    class InMemoryCartRepository {
        +clear()
    }
    class Cart {
        -Long id
        +addLine(productId, unitPrice, quantity)
    }
    class CartLine {
        <<record>>
        productId
        unitPrice
        quantity
    }
    class CartTotalController
    class CartRepositoryContractTest {
        <<abstract>>
    }
    class InMemoryCartRepositoryTest
    class CartRepositoryImplTest

    CartTotalController --> CartRepository : findById
    CartRepository <|.. CartRepositoryImpl : profile !inMemory
    CartRepository <|.. InMemoryCartRepository : profile inMemory
    CartRepositoryImpl --> CartRepositoryJpa : 위임
    JpaRepository <|-- CartRepositoryJpa : EntityGraph lines
    CartRepository ..> Cart
    Cart "1" *-- "0..*" CartLine : ElementCollection LAZY
    CartRepositoryContractTest <|-- InMemoryCartRepositoryTest
    CartRepositoryContractTest <|-- CartRepositoryImplTest
    CartRepositoryContractTest ..> CartRepository : 계약 검증
```

남긴 검증 공백:

- guard 테스트는 `InMemoryCartRepositoryTest`에서 실패할 수 없다(TestContext가 없다). `member` 샘플과 같다.
- 스냅샷 계약은 라인의 개수로만 관찰한다. `Cart`에 필드가 추가되면 in-memory 어댑터의 복사가 그 필드를 누락해도 탐지되지 않는다.
- `InMemoryCartRepository.clear()`와 `CartRepository.save`에는 프로덕션 호출처가 없다. `member` 샘플과 같다.

### 6. DSL 개선

Test Data Builder:

- `CartBuilder`를 `MemberBuilder`와 같은 형태로 추가했다. 테스트는 `aCart().withLine(단가, 수량).build()`로 장바구니를 만든다(커밋 `8f1ab6e`).
- `withLine`을 호출하지 않으면 빈 장바구니다. 라인마다 다음 상품 ID(1, 2, ...)를 부여한다(규칙 3). 어떤 테스트도 라인의 상품이 무엇인지에 의존하지 않는다.
- 사용처는 셋이다: `CartTotalApi.seedCart`(Cucumber의 Given), `CartRepositoryContractTest`, `CartTotalInMemoryApiTest`.
- `seedCart` 안에 있던 라인 조립 코드(순번으로 상품 ID 부여)는 Builder로 옮겼다. 동작은 변경하지 않았다.

Protocol Driver (`CartTotalApi`):

- nested record의 이름을 `CartLine`에서 `SeedLine`으로 변경했다. 같은 패키지의 프로덕션 record `CartLine`과 이름이 같아 Driver 안에서 어느 타입인지 구분하기 어려웠다.
- `JdbcTemplate`이 없는 생성자를 추가했다. `inMemory` profile에는 `JdbcTemplate` bean이 없다. 이 생성자로 만든 Driver의 `ensureNoCart`는 `UnsupportedOperationException`과 이유를 발생시킨다. HTTP 호출과 `seedCart`는 그대로 동작한다.
    - 버린 대안: 테스트가 `JdbcTemplate` 자리에 `null`을 직접 전달. 호출부에서 의미가 드러나지 않아 버렸다.
    - 버린 대안: 시드·삭제를 Driver에서 별도 클래스로 분리. Steps가 협력 객체 둘을 가지게 되고 "시나리오가 SUT에 접근하는 유일한 지점"이라는 Driver의 역할이 나뉘어 버렸다.
- HTTP 형태(경로, 파라미터, JSON 필드명)는 변경하지 않았다.

Steps (`CartTotalSteps`):

- Steps는 Gherkin 문장을 파싱하고 Driver에 위임한다. 이 단계에서 변경한 것은 `SeedLine` 타입 이름뿐이다.
- 승인 파일의 namer와 생성된 id의 치환은 Steps에 남겼다. Cucumber step 안의 승인에만 필요한 코드이고 HTTP와 무관하다.

`inMemory` profile의 API 테스트:

- `CartTotalInMemoryApiTest`를 `MemberInMemoryApiTest`와 같은 형태로 추가했다(`@SpringBootTest` + `@AutoConfigureMockMvc` + `@ActiveProfiles("inMemory")`). docker 없이 실행된다.
- 시드는 `InMemoryCartRepository.clear()` 후 Builder로 만든 장바구니를 `save`한다. 호출은 Driver로 하고 raw body를 승인한다.
- 입력과 기대값은 검산표의 예제 1이다(라인 10,000×2 + 5,000×1, 쿠폰 5,000, 마일리지 3,000).
- 승인한 본문(`CartTotalInMemoryApiTest.servesSameEndpointBackedByInMemoryAdapter.approved.txt`): `{"itemsTotal":25000,"shippingFee":3000,"paymentAmount":20000}`. 예제 1의 결과 세 값(25,000 / 3,000 / 20,000)과 같다.
- `inMemory` profile에 DataSource가 없다는 단언은 `MemberInMemoryApiTest.inMemoryContextHasNoDataSource`가 가지고 있다. 같은 context이므로 중복해서 추가하지 않았다.
- `inMemory` profile에서는 Controller의 `@Transactional`이 적용되지 않는다(`member` 샘플과 같다). 이 테스트는 트랜잭션 경계를 검증하지 않는다.
- 실패 주입: `InMemoryCartRepository`의 복사에서 라인 복사를 제거하면 이 테스트가 실패했다(received `{"itemsTotal":0,"shippingFee":0,"paymentAmount":0}`). 원복했다.

검증:

- `./gradlew test --rerun-tasks`: 63건, 실패 0건(5단계 62건 + in-memory API 테스트 1건).
- docker 없는 실행: `DOCKER_HOST=unix:///nonexistent/docker.sock ./gradlew test --tests '*InMemory*' --rerun-tasks`는 실패한다. in-memory 테스트 15건(4개 클래스)은 통과하고 Cucumber 시나리오 15건이 실패한다. 원인과 확인 방법은 배움 로그에 있다.
- suite engine을 제외하는 임시 init script를 추가해 같은 명령을 실행하면 in-memory 테스트 15건만 실행되고 모두 통과한다.

### 7. 적대적 리뷰

- 실행 조건: 폭발 반경(blast radius) high-stakes(금액 계산). 5·6단계를 마친 뒤 실행했다(2026-12-20).
- 리뷰 기준점: `f8935e1..b797e08` diff. 리뷰어는 `adversarial-reviewer` agent다. 지적은 실패 주입과 임시 테스트로 재현했고 저장소는 원복했다.
- 결과: critical 0건, major 3건, minor 4건.
- 사용자 결정(2026-12-20): major 3건은 모두 수정한다. minor는 권장안대로 처리한다.

| Major | 지적 | 처리 | 테스트·커밋 |
|---|---|---|---|
| M1 | 남은 마일리지의 배송비 차감이 예제 2·3(쿠폰 5,000, 쿠폰 후 잔액 3,000)으로만 검증됐다. "쿠폰이 있을 때만 배송비로 넘긴다"와 "쿠폰 후 잔액이 0이면 넘기지 않는다"는 구현이 63건을 모두 통과했다. | 수정 | 예제 B4·B5 추가(`5d0f5b5`). 두 구현을 주입하면 각각 B4, B5가 실패한다 |
| M2 | 라인 금액의 overflow로 상품 합계와 결제 금액이 음수가 됐다(규칙 17 위반). Phase 2의 HTTP로는 만들 수 없는 데이터다. | 수정(예외로 실패) | `CartTest` 3건. `Math.multiplyExact`·`addExact`(`1a32c86`, `65dfe75`, `7f46a29`) |
| M3 | 금액 계산이 Controller에 있었다. 문서는 순수 계산 객체라고 적었다. 그대로 모방되면 도메인 규칙이 Controller에 작성된다. | 수정(`/system-wide-refactoring`) | Extract Method(`5bcae98`), Move Method(`cc7a00a`). 테스트는 수정하지 않았다 |

| Minor | 지적 | 처리 |
|---|---|---|
| m1 | Spring의 `long` 변환이 규칙 11보다 관대하다(`#1388`, `5 000` 등이 5,000으로 적용). | 코드 변경 없음. `## 미확정` 3에 기록 |
| m2 | 성공 Step이 응답 상태를 확인하지 않았다. `asLong()`은 `null`·문자열을 0으로 읽는다. | 수정. Driver의 `totalOf`가 상태 200과 JSON 정수 타입을 단언한다(`a96d7fc`) |
| m3 | 낡은 주석·문서(Controller의 "Skeleton-stage", `@Transactional` 공백의 이유, `cart-with-line.sql`의 주석, property 후보의 결정 누락), 빈 클래스 `CalculateCartTotalTest`. | 수정. 빈 클래스는 삭제했다(`b473ec4`) |
| m4 | docker 없는 실행 명령이 Cucumber suite까지 실행해 실패했다. | 수정. `-PwithoutSuites`(`09b143b`) |

- M3의 이동 뒤 구조: Controller는 요청 값 검증 → 조회 → `cart.total(coupon, mileage)` → 응답 매핑이다. `Cart.total`은 도메인 record `CartTotal`을 반환한다. 트랜잭션 경계는 그대로 Controller다.
- M3에서 버린 대안: 별도 계산 클래스(domain service). 계산에 필요한 상태가 `Cart` 하나다.
- 요청 값 검증(음수 거부)은 Controller에 남겼다. HTTP 입력의 규칙이다(규칙 11).
- 수정 후 전체 테스트: 68건, 실패 0건. docker 없는 실행: `--tests "*InMemory*" -PwithoutSuites` 15건, `--tests "*CartTest" -PwithoutSuites` 3건.

처리하지 않은 항목(리뷰어의 residual risk):

- 병렬 실행을 켜면 `CartRepositoryImplTest`의 `deleteAll()`이 다른 fork의 Cucumber 시드를 삭제한다. 현재는 병렬 실행을 설정하지 않았다(코드 판독).
- 음수 쿠폰·마일리지 요청도 `@Transactional` 메서드에 들어온 뒤 거부된다. 트랜잭션이 connection을 얻는지는 확인하지 않았다(코드 판독).
- `cart_line`은 PK가 없는 `@ElementCollection` bag이고 컬럼이 nullable이다. 담기 기능이 생기면 변경마다 라인 전체를 삭제하고 다시 넣는다. 담기 기능의 plan에서 다룬다(`## 미확정` 1).
- 거부-3·4 시나리오는 빈 장바구니로만 실행된다.
- 빈 장바구니에 쿠폰·마일리지를 입력한 요청의 테스트가 없다. 임시 테스트의 결과는 0 / 0 / 0으로 규칙과 일치했다.

### 8. 하드닝 게이트

- 8단계는 제안만 하는 단계다. 사용자 결정으로 실행했다(2026-12-20). ② 구조 정리는 7단계의 M3 수정으로 먼저 실행했다.
- 도구는 crap4java, dry4java, mutate4java의 jar와 플러그인의 `gherkin-mutate.py`를 직접 실행했다. 모든 실행에 `APPROVAL_TESTS_USE_REPORTER=QuietReporter`를 설정했다.

| 단계 | 명령 | 결과 |
|---|---|---|
| ① CRAP 점검 | `java -jar crap4java.jar` | 임계 8.0을 넘는 메서드 0건. 최고 3.0(`CartTotalController.rejectNegative`). `Cart.total`·`sumOfLines`는 2.0, 커버리지 100% |
| ① DRY 점검 | `java -jar dry4java.jar src` | 중복 후보 4쌍. 정리하지 않았다(아래 표) |
| ② 구조 정리 | `/system-wide-refactoring` | 계산을 `Cart.total`로 옮겼다(`5bcae98`, `cc7a00a`). ①이 새로 지목한 대상은 없다 |
| ③ mutation | `java -jar mutate4java.jar src/main/java/pe/msbaek/tmpl/ordering/Cart.java --max-workers 1` | 도구 결과: 11건 중 2건 미커버(`@CollectionTable` 문자열), 9건 제거. 9건 모두 timeout 판정이어서 직접 다시 확인했다(아래) |
| ④ Gherkin mutation | `python3 gherkin-mutate.py --since f8935e1` | 실행하지 못했다. baseline 단계에서 도구가 결과를 읽지 못한다(아래) |

DRY 후보 4쌍과 정리하지 않은 이유:

| 중복 쌍 | 이유 |
|---|---|
| `MemberRepositoryImpl` ↔ `CartRepositoryImpl` | aggregate마다 반복하는 어댑터 형태다(RP-3). 공통 상위 클래스로 묶으면 모방할 형태가 가려진다 |
| `InMemoryMemberRepositoryTest` ↔ `InMemoryCartRepositoryTest` | 계약 테스트 하위 클래스의 고정 형태다 |
| `CartTest`의 테스트 2개(라인 금액 overflow, 결제 금액 overflow) | 구조는 같다. 서로 다른 연산의 overflow를 검증한다 |
| `CartTotalApiTest`의 테스트 2개 | 시드와 입력이 다른 검증이다 |

③ mutation의 재확인:

- mutate4java는 9건을 모두 90초 timeout으로 제거 판정했다. 기준 실행은 9초였다. timeout은 테스트가 mutant를 탐지했다는 증거가 아니다. worker 실행이 멈춘 원인은 확인하지 않았다.
- 같은 9건을 `Cart.java`에 하나씩 직접 적용하고 전체 테스트 68건을 실행했다. 매번 원복하고 SHA-256으로 원복을 확인했다.

| mutant | 결과 | 실패한 테스트 |
|---|---|---|
| 빈 장바구니 결과의 0을 1로(값 3개 각각) | 제거 | 각 2건(예제 4 시나리오, `CartTotalApiTest`) |
| 남은 마일리지 계산의 `-`를 `+`로 | 제거 | 10건 |
| 남은 마일리지 하한 0을 1로 | 제거 | 9건 |
| `deductWithFloor`의 `-`를 `+`로 | 제거 | 10건 |
| `deductWithFloor`의 하한 0을 1로 | 제거 | 7건 |
| 합산 초기값 0을 1로 | 제거 | 13건 |
| in-memory 어댑터용 생성자의 id를 null로 | 제거 | 6건 |

- 생존한 mutant가 없어 테스트를 추가하지 않았다.
- mutate4java가 `Cart.java` 끝에 추가한 `mutate4java-manifest` 주석은 되돌렸다. 이 실행이 만든 `worker-1-mysql-1` container와 `worker-1_default` network는 삭제했다.

④ Gherkin mutation을 실행하지 못한 이유:

- 도구는 `./gradlew test --tests <Runner> -Dcucumber.features=<feature>:<line>`을 실행하고 `build/test-results/test/TEST-<Runner FQCN>.xml`에서 시나리오 이름의 testcase를 찾는다.
- Gradle 9.7.1은 Cucumber 결과를 `TEST-Examples-1.xml` 같은 파일에 `Example #1.1`이라는 이름으로 기록한다. 도구가 결과를 찾지 못해 baseline이 `error`로 끝난다.
- 명령 자체는 동작한다. `-Dcucumber.features=...:16`으로 예제 P1 한 건만 실행되고 통과하는 것을 확인했다. 이를 위해 `build.gradle`이 `cucumber.*` 시스템 프로퍼티를 테스트 JVM에 전달한다.
- 플러그인 도구의 문제다. tmpl에서 고치지 않았다(Phase 5).
- `.feature`의 값이 결과에 영향을 주는지는 7단계와 ③의 주입 결과가 부분적으로 보여준다. 예제의 기대값 전체를 mutation으로 확인하지는 못했다.

## 배움 로그

- Cucumber Step의 수치 단언은 응답 본문에 필드가 추가돼도 통과한다. 실패 주입에서 raw body 승인 테스트만 실패했다. 그래서 직렬화 포맷은 raw body 승인 테스트가 커버한다.
- Hibernate는 id만 있는 엔티티를 `insert into cart values ( )`로 저장한다. MySQL은 이 문장을 실행한다.
- 항목 2: `ddl-auto: update`는 엔티티에서 제거한 제약을 DB에서 삭제하지 않는다. Green 실행 중 생성된 `cart_line`의 `(cart_id, product_id)` 유니크 제약이 로컬 docker MySQL에 남아 있다. 새로 만든 DB에는 이 제약이 없다. 테스트는 라인마다 다른 상품 ID를 사용하므로 두 상태에서 결과가 같다.
- 항목 4·5: 항목 4 커밋(`f4b6b2c`)에서 메인 세션의 문서 편집 스크립트가 §3 머리말 문장 안의 `## 배움 로그` 문자열을 절 제목으로 오인했다. `### 4.4` 절이 그 문장 중간에 삽입된 채 커밋됐다. 항목 5 커밋에서 제자리로 옮겼다. 이후 문서 편집은 라인 시작의 제목만 기준으로 한다.
- 항목 12: 플러그인 `web-app-acceptance.md`의 Step 내 승인 방식(`new Options().forFile().withAdditionalInformation(key)`)은 cucumber-junit-platform-engine 7.20.1 + ApprovalTests 24.17.0에서 동작하지 않는다. ApprovalTests의 기본 namer가 stack에서 `@Test` 메서드를 찾는데 Cucumber step에는 없다. `withAdditionalInformation`과 `withBaseName`은 모두 기본 namer를 먼저 만든다. `forFile().withNamer(new NamerWrapper(이름, 디렉터리))`로 namer를 직접 지정하면 동작한다. E-1에서는 모든 시나리오가 `@pending`이어서 이 Step이 실행되지 않았고 dry-run은 step 매칭만 확인한다. 플러그인 정본에 반영할 차이다(Phase 5).
- 항목 11~13: ApprovalTests는 승인이 실패하면 diff 도구를 실행한다. 이 기기에서는 `idea diff <received> <approved>` 프로세스가 실행되고 종료되지 않으며 각각 CPU를 약 80% 사용한다. 승인 파일이 없는 첫 실행마다 하나씩 남았고 테스트 실행 시간이 1분대에서 30분 이상으로 늘었다. 환경 변수 `APPROVAL_TESTS_USE_REPORTER=QuietReporter`를 설정하면 diff 도구를 실행하지 않는다(ApprovalTests 24.17.0의 `EnvironmentVariableReporter`). 사람이 아닌 실행 주체(agent, CI)는 이 변수를 설정하고 테스트를 실행한다.
- 5단계: 계약 테스트가 없을 때 `CartRepositoryJpa.findById`의 `@EntityGraph`를 제거해도 모든 테스트가 통과했다. Controller의 트랜잭션 안에서는 지연 로딩이 성공한다. 트랜잭션 밖에서 실행하는 계약 테스트만 이 제거를 탐지한다. 상세는 진행 기록 `5. JPA Repository` 절에 있다.
- 6단계: Gradle의 `--tests` 필터는 `@Suite` 클래스 `RunCartCucumberTest`의 Cucumber 시나리오를 제외하지 않는다. `ordering`의 어떤 클래스와도 일치하지 않는 필터(`--tests '*InMemoryMember*'`)에서도 시나리오 15건이 실행됐다. 시나리오는 `local` profile이므로 docker가 없으면 실패한다. 그래서 `member` 샘플 문서(M1)의 docker 없는 실행 명령은 `.feature` 도입 이후 BUILD FAILED가 된다. in-memory 테스트 자체는 그 실행에서 통과한다. `tasks.withType(Test)`에 `excludeEngines 'junit-platform-suite'`를 추가하는 임시 init script를 `-I`로 지정하면 in-memory 테스트만 실행되고 통과한다. 필터가 시나리오를 제외하지 않는 원인은 확인하지 않았다. `build.gradle`은 변경하지 않았다.
