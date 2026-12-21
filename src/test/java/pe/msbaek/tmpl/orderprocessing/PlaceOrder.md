# PlaceOrder — Tidying과 System-wide Refactoring 예제

이 문서는 `PlaceOrder.place`의 규칙, 예제 검산표, 미확정, 진행 기록을 정의한다.
이 예제는 한 기능을 실패하는 테스트 → 절차적 구현 → Tidying → System-wide Refactoring 순서로 구현한다.
각 단계는 커밋으로 남는다.

원천:

- vault `WIP/Tidying/Tidying Demo - Java Order Processing.md` (리팩토링 전 코드)
- vault `WIP/Tidying/Tidying Step-by-Step Refactoring.md` (단계별 Before → After)

## 규칙

1. 입력은 주문과 고객이다. 주문이 null이거나 고객이 null이면 `IllegalArgumentException`으로 거부한다.
2. 재고가 주문 수량 이상인 품목만 처리한다(유효 품목). 재고가 부족한 품목은 제외하고 나머지 품목을 처리한다.
3. 주문 이력이 10건을 초과하는 고객은 VIP다.
4. 고객 할인율은 VIP 15%, 그 외 0%다.
5. 품목 금액은 단가 × 수량이다.
6. 전자제품(`ELECTRONICS`)은 수량이 2개를 초과하면 품목 금액의 10%를 할인한다.
7. 세일 상품은 품목 금액의 5%를 할인한다. VIP에게는 적용하지 않는다. VIP는 15% 고객 할인을 받는다.
8. 규칙 6과 7이 모두 해당하면 6을 먼저, 7을 다음에 적용한다.
9. 상품 금액은 유효 품목의 품목 금액(규칙 6·7 적용 후)의 합이다.
10. 배송비는 상품 금액(고객 할인 적용 전)과 배송지로 정한다. 상품 금액이 100,000원을 초과하고 배송지가 `KOREA`이고 `SEOUL`이 아니면 0원이다. 그 외는 10,000원이다.
11. 주문 금액 = 상품 금액 × (100 − 고객 할인율) / 100 + 배송비.
12. 처리된 주문은 주문 금액, 상태 `CONFIRMED`, 주문 일시(처리 시각)를 갖는다.
13. 고객의 결제 수단으로 주문 금액을 결제한다. 결제가 실패하면 실패 결과(`결제에 실패했습니다`)를 반환한다. 배송과 알림은 수행하지 않는다.
14. 결제가 성공하면 배송을 생성하고 고객 이메일로 확정 알림을 보낸다. 결과는 배송의 운송장 번호를 포함한다.
15. 모든 금액은 원 단위 정수다.

## 예제 (검산표)

수치는 Claude가 위 규칙으로 계산했다. **사람 확인 대기** 상태다. 원천 문서는 예제 수치를 포함하지 않는다.

기본값: 고객은 주문 이력 0건, 배송지 `KOREA`/`BUSAN`, 결제 수단 `CARD`다. 상품은 세일이 아닌 `BOOK`이다. 수량은 1개다.

**예제 1 — 기본 흐름**

| 단계 | 계산 | 결과 | 규칙 |
|---|---|---|---|
| 상품 금액 | 20,000×1 | 20,000 | 5, 9 |
| 고객 할인율 | VIP 아님 | 0% | 4 |
| 배송비 | 20,000은 100,000 이하 | 10,000 | 10 |
| 주문 금액 | 20,000 + 10,000 | **30,000** | 11 |

결제는 `CARD`로 30,000원이다. 결과는 성공과 운송장 번호다. 알림은 고객 이메일로 `주문이 확정되었습니다: {주문 id}`다.

**예제 S — 배송비 (규칙 10)**

| 예제 | 입력 | 계산 | 주문 금액 |
|---|---|---|---|
| S1 | 100,000, KOREA/BUSAN | 배송비 10,000 (100,000은 초과가 아니다) | 110,000 |
| S2 | 100,001, KOREA/BUSAN | 배송비 0 | 100,001 |
| S3 | 100,001, KOREA/SEOUL | 배송비 10,000 | 110,001 |
| S4 | 100,001, JAPAN/TOKYO | 배송비 10,000 | 110,001 |
| S5 | VIP, 110,000 | 배송비 0(110,000 기준), 110,000×85% = 93,500 | 93,500 |
| S6 | ELECTRONICS 35,000×3 | 105,000×90% = 94,500, 배송비 10,000(94,500 기준) | 104,500 |

S5는 배송비의 기준이 고객 할인 전 금액임을 구분한다. 할인 후 금액(93,500)을 기준으로 하면 103,500이 된다.
S6은 배송비의 기준이 품목 할인 후 금액임을 구분한다. 품목 할인 전 금액(105,000)을 기준으로 하면 94,500이 된다.

**예제 D — 고객 할인율 (규칙 3, 4)**

| 예제 | 주문 이력 | 할인율 | 계산 | 주문 금액 |
|---|---|---|---|---|
| D1 | 10 | 0% | 20,000 + 10,000 | 30,000 |
| D2 | 11 | 15% | 20,000×85% = 17,000, + 10,000 | 27,000 |

**예제 P — 품목 할인 (규칙 6, 7, 8)**

배송비는 모든 행에서 10,000원이다.

| 예제 | 입력 | 계산 | 주문 금액 |
|---|---|---|---|
| P1 | ELECTRONICS 30,000×3 | 90,000×90% = 81,000 | 91,000 |
| P2 | ELECTRONICS 30,000×2 | 60,000 | 70,000 |
| P3 | BOOK 30,000×3 | 90,000 | 100,000 |
| P4 | 세일 BOOK 20,000×1 | 20,000×95% = 19,000 | 29,000 |
| P5 | VIP, 세일 BOOK 20,000×1 | 세일 할인 없음, 20,000×85% = 17,000 | 27,000 |
| P6 | 세일 ELECTRONICS 30,000×3 | 90,000×90% = 81,000, 81,000×95% = 76,950 | 86,950 |

**예제 I — 재고 (규칙 2)**

| 예제 | 입력 | 계산 | 주문 금액 |
|---|---|---|---|
| I1 | 20,000×1(재고 있음), 30,000×1(재고 0) | 20,000 + 10,000 | 30,000 |
| I2 | 20,000×1(재고 있음), 10,000×3(재고 2) | 20,000 + 10,000 | 30,000 |
| I3 | 20,000×1(재고 있음), 10,000×3(재고 3) | 50,000 + 10,000 | 60,000 |

**예제 F — 결제 실패 (규칙 13)**

| 예제 | 입력 | 결과 |
|---|---|---|
| F1 | 예제 1의 주문, 결제 실패 | 실패 결과 `결제에 실패했습니다`. 배송 0건, 알림 0건 |

## 원천과 다르게 결정한 것

| 항목 | 원천 | 결정 | 이유 |
|---|---|---|---|
| 클래스 이름 | `OrderService.processOrder` | `PlaceOrder.place` | 엔티티 이름 + Service는 그 엔티티의 모든 연산이 추가되는 이름이다. 유즈케이스 동사로 시작하고 접미사를 사용하지 않는다(vault `victor-rentea-package-by-feature-naming`, `spring-boot-project-standards-ktown4u` §4). 사용자 결정(2026-12-21) |
| 고객 할인율 | VIP 15%, 이력 5건 초과 10%, 품목 3개 초과 5% | VIP 15%만 | 세 조건이 같은 리팩토링(조건 추출, 이동)을 반복한다. 사용자 결정(2026-12-21) |
| 배송비 | 0원, 5,000원, 10,000원 | 0원, 10,000원 | 위와 같다 |
| 배송비 기준 금액 | 코드는 100. 주석은 10만원 | 100,000원 | 배송비 10,000원과 단위가 일치하는 쪽은 주석이다 |
| 금액 타입 | `double`, 할인율 0.15 | `long`(원 단위 정수), 할인율 % 정수 | 이 저장소의 금액은 원 단위 정수다(`CalculateCartTotal.md` 규칙 6) |
| 주문 일시 | `new Date()` | `Clock`을 생성자로 받는다 | 테스트가 주문 일시를 검증한다 |
| 메시지 | 영어 | 한글 | 이 저장소의 예외 메시지는 한글이다 |
| 주문 상태 | 문자열 `"CONFIRMED"` | enum `OrderStatus` | 이 저장소의 상태는 enum이다 |
| 인위적 죽은 코드 | `if (false)`, `unusedVariable`, `oldCalculationMethod`, 호출되지 않는 `calculateDiscount` | 절차적 구현에 포함하지 않는다 | 테스트를 통과시키는 구현에 존재할 이유가 없다. `calculateDiscount`는 실제로 호출되는 helper로 둔다. 이름과 동작이 일치하지 않는다 |
| 재고 확인과 금액 계산 | 루프 2개 | 절차적 구현은 루프 1개 | 한 루프가 두 가지 일을 하는 상태에서 Split Loop를 적용한다. 사용자 결정(2026-12-21) |

## 미확정

- 할인 후 원 미만 금액의 처리. 예제는 모두 원 단위 정수로 계산되는 값이다. 구현은 정수 나눗셈(버림)이다.
- 모든 품목의 재고가 부족한 주문. 원천 코드는 상품 금액 0원, 배송비 10,000원으로 확정하고 결제한다. 테스트하지 않는다.
- 결제가 실패한 주문의 상태. 원천 코드는 결제 전에 주문을 확정한다. 테스트하지 않는다.
- 금액이 `long` 범위를 넘는 입력.

## 진행 기록

브랜치 `example/tidying-place-order`의 커밋이다. 모든 `refactor` 커밋은 테스트를 수정하지 않는다. 각 커밋에서 테스트 23건이 통과한다.

**1. 실패하는 테스트**

| 커밋 | 내용 |
|---|---|
| `6151fae` | 테스트 23건, 데이터 타입, 포트 4개, 미구현 `PlaceOrder`. 23건 모두 실패한다 |

**2. 절차적 구현**

| 커밋 | 내용 |
|---|---|
| `e5df97e` | `place` 한 메서드에 구현한다. 변수 8개를 메서드 맨 위에 선언한다. 한 루프가 재고 확인과 금액 계산을 함께 수행한다. helper 5개는 한 줄이다 |

**3. Tidying** — 메서드 내부 정리 (단계와 순서는 msbaek-tdd 플러그인의 `tidying-process.md`를 따른다)

| 커밋 | 단계 | 내용 |
|---|---|---|
| `83f45ee` | 0. Guard Clauses | 결제 실패를 먼저 반환한다. 루프는 재고가 부족한 품목을 `continue`로 제외한다 |
| `44a6ddd` | 1. One Pile | helper 5개를 inline한다. `calculateDiscount`는 이름과 동작이 달랐다 |
| `b3209b4` | 2. Reorder (Reading Order) | 선언을 사용 위치로 이동한다 |
| `34e7c05` | 2. Reorder (Cohesion Order) | 할인율 결정을 VIP 판정 옆으로 이동한다 |
| `31ec2bf` | 3. Chunk Statements | 빈 라인으로 문단을 구분한다 |
| `c1a37cf` | 4. Explaining Comment | 조건식만으로 알 수 없는 규칙을 주석으로 기록한다 |
| `b501526` | 5. Extract Variable | 조건식을 변수로, 숫자를 상수로 추출한다. `totalAmount`를 `itemsAmount`로 변경한다 |
| `a1c4fb3` | 5. Split Variable | 재대입되는 `itemPrice`를 `basePrice`, `priceAfterBulkDiscount`, `priceAfterSaleDiscount`로 분리한다. 기본값 대입 뒤 재대입하던 변수 3개는 한 번의 초기화로 변경한다 |
| `e26ebfd` | 5.5 Split Loop | 루프를 복제해 유효 품목 수집과 상품 금액 합산을 별도 루프로 분리한다 |
| `4384fe8` | 6. Trimming | 항상 참인 조건, 중복 주석, 한 번만 사용하는 임시 변수를 제거한다 |
| `7d8befa` | 5. Extract Helper | 문단을 private 메서드로 추출한다. `place`는 단계만 나열한다 |

Split Variable과 Split Loop는 Extract Helper의 준비 단계다. 변수가 재대입되지 않고 루프가 한 가지 일만 하면 추출한 메서드는 값 하나를 반환한다.
2.5단계(Normalize Symmetries)는 별도 커밋이 없다. 기본값 대입 뒤 if로 재대입하는 형태와 if-else 형태의 차이는 Split Variable에서 제거됐다.
Extract Helper를 Trimming 뒤에 수행했다. 사용하지 않는 코드를 포함한 채 추출하면 그 코드가 추출된 메서드의 인자를 늘린다.

**4. System-wide Refactoring** — 클래스 경계를 넘는 이동 (기존 트랜잭션 스크립트 → 도메인 모델)

| 커밋 | 기법 | 내용 |
|---|---|---|
| `f4456d1` | Move Method | `isVip`, `discountRateOf` → `Customer.isVip`, `Customer.discountRate` |
| `d1660d5` | Move Method | `priceOf` → `OrderItem.price(boolean)` |
| `955eac2` | Move Method | `shippingCostOf` → `Address.shippingCostFor(long)` |
| `665af18` | Hide Delegate | `customer.address().shippingCostFor` → `Customer.shippingCostFor`. `Customer`가 `Address`에 위임한다 |
| `f928e19` | Split Phase | 재고 조회를 먼저 수행해 결과를 값(`Set<RequiredStock>`)으로 만든다. 그 뒤의 선별과 금액 계산은 값만 읽는다 |
| `e82a8d2` | First Class Collection | `OrderItems`를 도입한다. 루프 3개가 `requiredStocks`, `coveredBy`, `amount`로 이동한다 |
| `ffba0ac` | Tell, Don't Ask | `Order.confirm`이 금액을 계산하고 확정한다. setter 3개와 `getItems`를 제거하고 `OrderItems`를 package-private으로 변경한다 |

이 순서의 근거:

- Move Method 3개는 서로 독립이다. 데이터가 있는 객체로 계산을 이동한다(Feature Envy).
- Split Phase가 `Order.confirm`보다 먼저다. 조회가 금액 결정 안에 있는 채로 결정 로직을 `Order`로 이동하면 entity가 재고 포트를 호출하게 된다.
- First Class Collection이 `Order.confirm`보다 먼저다. `Order`가 품목 전체에 대한 연산을 위임할 대상이 필요하다.

**aggregate 경계**

`Order`와 그 품목(`OrderItems`, `OrderItem`)이 한 aggregate이고 `Order`가 root다. `PlaceOrder`는 `Order`의 메서드만 호출한다.
`Customer`와 `Address`도 같다. `PlaceOrder`는 `Customer`의 메서드만 호출한다.
남은 예외는 `shippingService.createShipment(order, customer.address())` 한 곳이다. `Address`는 값 객체이고 `PlaceOrder`는 그 메서드를 호출하지 않고 포트에 전달만 한다.

**DDD Trilemma** (도메인 모델의 completeness, purity, performance 중 둘만 완전히 만족할 수 있다)

버린 대안은 `Order.confirm(InventoryService, Customer, LocalDateTime)`이다. entity가 프로세스 밖의 협력자를 호출하므로 purity를 잃는다.
`PlaceOrder`가 `order.requiredStocks()`로 조회할 대상을 얻고, 충족된 것만 `Order.confirm`에 전달한다.
이 기능은 결정에 필요한 데이터를 결정 전에 모두 조회할 수 있다. 그래서 세 속성 중 어느 것도 잃지 않는다. 조회 횟수는 품목당 1회다.
`ordering` 패키지의 `Cart.checkOut(StockAvailability)`는 포트를 entity에 전달하는 형태로 남아 있다. 이 브랜치는 그 코드를 변경하지 않는다.

**탐지 확인** (`ffba0ac` 기준)

틀린 구현 10개를 하나씩 주입했다. 10개 모두 테스트가 실패했다. 주입한 것은 VIP 기준 값, 수량·금액의 경계 연산자(`>` → `>=`) 2곳, VIP의 세일 할인 제외, 세일 할인의 기준 금액(전자제품 할인 전 금액), 서울 제외 조건, 배송비의 기준 금액(고객 할인 후 금액), 배송비에 고객 할인 적용, 재고 조회 수량, 유효 품목 선별 생략이다.

**적용하지 않은 후보**

- `Product`의 카테고리 문자열을 enum으로 변경.
- `PlaceOrderResult.message`가 운송장 번호와 실패 사유를 함께 표현한다.
- 포트 `InventoryService`, `PaymentService`, `ShippingService`, `EmailService`의 이름. 원천 문서의 이름을 유지했다.
