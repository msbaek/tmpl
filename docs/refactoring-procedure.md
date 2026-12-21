# 리팩터링 절차 — 절차적 구현에서 도메인 모델까지

이 문서는 한 기능을 구현하는 순서를 정의한다.
순서는 실패하는 테스트 → 절차적 구현 → Tidying → System-wide Refactoring이다.
예제는 `orderprocessing` 패키지의 `PlaceOrder`이고, 브랜치 `example/tidying-place-order`의 21개 커밋이 각 단계에 대응한다.

## 목적

| 목적 | 수단 |
|---|---|
| 규칙을 직관적으로 이해한다 | 구조를 결정하지 않고 한 메서드에 절차적(procedural)으로 구현한다. 코드를 위에서 아래로 읽으면 규칙의 적용 순서가 된다 |
| 가독성을 높인다 | 동작을 변경하지 않는 작은 정리(Tidying)를 정해진 순서로 적용한다 |
| 모든 개발자가 같은 절차를 사용한다 | 단계, 순서, 단계별 완료 조건, 커밋 단위를 이 문서로 고정한다 |

구조(클래스, 메서드 분할)는 구현 전에 결정하지 않는다.
동작하는 절차적 코드에서 정리와 이동을 수행해 구조를 얻는다.

## 전체 흐름

```mermaid
flowchart LR
    A[1. 실패하는 테스트] --> B[2. 절차적 구현]
    B --> C[3. Tidying<br/>메서드 내부 정리]
    C --> D[4. System-wide Refactoring<br/>클래스 사이의 이동]
```

| 단계 | 변경 범위 | 테스트 | 예제 커밋 수 |
|---|---|---|---|
| 1. 실패하는 테스트 | 테스트, 컴파일에 필요한 타입 | 모두 실패 | 1 |
| 2. 절차적 구현 | 메서드 하나 | 모두 통과 | 1 |
| 3. Tidying | 그 메서드 내부 | 수정하지 않는다. 모두 통과 | 11 |
| 4. System-wide Refactoring | 여러 클래스 | 수정하지 않는다. 모두 통과 | 7 |

## 공통 규칙

- 기법 하나가 커밋 하나다. 한 커밋에 두 기법을 적용하지 않는다.
- 3, 4단계의 커밋은 테스트를 수정하지 않는다. 테스트를 수정해야 통과하면 그 변경은 리팩터링이 아니다.
- 커밋마다 전체 테스트를 실행하고 통과를 확인한 뒤 커밋한다.
- 커밋 메시지에는 적용한 기법 이름, 변경한 이유, 버린 대안을 적는다.
- 동작 변경(규칙 추가, 버그 수정)은 리팩터링 커밋과 분리한다.
- 단계 순서를 변경하지 않는다. 순서의 근거는 각 단계의 "순서" 항목에 있다.

## 1. 실패하는 테스트

**하는 일**

1. 규칙과 예제 검산표를 문서로 작성한다(`PlaceOrder.md`).
2. 검산표의 예제를 테스트로 작성한다. 기대값은 검산표의 수치만 사용한다.
3. 테스트가 컴파일되도록 데이터 타입, 포트, 미구현 메서드를 추가한다.

**완료 조건**: 모든 테스트가 미구현 예외로 실패한다. 컴파일 오류로 실패하지 않는다.

**예제**: `6151fae`. 테스트 23건이 `UnsupportedOperationException`으로 실패한다.

## 2. 절차적 구현

**하는 일**

- 테스트를 통과시키는 것만 목표로 한 메서드에 구현한다.
- 규칙 문서의 순서대로 위에서 아래로 작성한다.
- 클래스 분할, 메서드 추출, 이름 개선을 이 단계에서 하지 않는다.

**완료 조건**: 모든 테스트가 통과한다.

**예제**: `e5df97e`. 변수 8개를 메서드 맨 위에 선언하고, 한 루프가 재고 확인과 금액 계산을 함께 수행한다.

```java
public PlaceOrderResult place(Order order, Customer customer) {
    long totalAmount = 0;
    boolean isVipCustomer = false;
    List<OrderItem> validItems = new ArrayList<>();
    int discountRate = 0;
    long shippingCost = 0;
    // ... 3 more declarations

    if (customer.orderHistory().size() > 10) {
        isVipCustomer = true;
    }

    // stock check and price calculation
    for (OrderItem item : order.getItems()) {
        if (inventoryService.hasStock(item.product().id(), item.quantity())) {
            validItems.add(item);
            long itemPrice = item.product().price() * item.quantity();
            if (item.product().category().equals("ELECTRONICS") && item.quantity() > 2) {
                itemPrice = itemPrice * 90 / 100;
            }
            if (item.product().onSale() && !isVipCustomer) {
                itemPrice = itemPrice * 95 / 100;
            }
            totalAmount += itemPrice;
        }
    }
    // ... discount rate, shipping cost, confirm, payment, shipment, email
}
```

이 코드는 규칙을 순서대로 읽을 수 있다. 하지만 숫자의 의미, 변수의 유효 범위, 루프가 하는 일의 개수가 드러나지 않는다. 다음 단계가 이것을 정리한다.

## 3. Tidying — 메서드 내부 정리

Tidying은 한 메서드 안에서 동작을 변경하지 않고 수행하는 작은 정리다.
단계와 순서는 msbaek-tdd 플러그인의 `tidying-process.md`를 따른다.
해당 사항이 없는 단계는 건너뛴다.

| 순서 | 기법 | 하는 일 | 예제 커밋 |
|---|---|---|---|
| 1 | Guard Clauses | 예외 조건을 먼저 반환해 중첩을 제거한다. 루프는 `continue`로 제외 대상을 먼저 처리한다 | `83f45ee` |
| 2 | One Pile | 잘못 분할된 helper를 inline해 한 메서드로 합친다 | `44a6ddd` |
| 3 | Reorder (Reading Order) | 변수 선언을 처음 사용하는 위치로 이동한다 | `b3209b4` |
| 4 | Reorder (Cohesion Order) | 같은 대상을 다루는 문장을 인접하게 이동한다 | `34e7c05` |
| 5 | Chunk Statements | 빈 라인으로 문단을 구분한다 | `31ec2bf` |
| 6 | Explaining Comment | 조건식만으로 알 수 없는 규칙을 주석으로 기록한다 | `c1a37cf` |
| 7 | Extract Variable, Explaining Constants | 조건식을 변수로, 숫자를 상수로 추출한다 | `b501526` |
| 8 | Split Variable | 재대입되는 변수를 대입마다 별도 변수로 분리한다 | `a1c4fb3` |
| 9 | Split Loop | 두 가지 일을 하는 루프를 복제해 루프마다 한 가지 일만 남긴다 | `e26ebfd` |
| 10 | Trimming | 사용하지 않는 코드, 항상 참인 조건, 중복 주석을 제거한다 | `4384fe8` |
| 11 | Extract Helper | 문단을 private 메서드로 추출한다 | `7d8befa` |

**순서의 근거**

- One Pile이 앞이다. 잘못 분할된 helper가 남아 있으면 순서 변경과 문단 구분의 대상이 여러 메서드로 나뉜다. 예제의 `calculateDiscount`는 이름과 달리 할인 후 금액을 반환했다.
- Explaining Comment가 Extract Variable보다 앞이다. 주석이 추출할 변수·메서드 이름의 초안이다.
- Split Variable과 Split Loop가 Extract Helper보다 앞이다. 변수가 재대입되지 않고 루프가 한 가지 일만 하면 추출한 메서드는 값 하나를 반환한다.
- Trimming이 Extract Helper보다 앞이다. 사용하지 않는 코드를 포함한 채 추출하면 그 코드가 추출된 메서드의 인자를 늘린다.

**Split Variable 전후** (`a1c4fb3`)

```java
// before: itemPrice has three meanings
long itemPrice = item.product().price() * item.quantity();
if (isBulkElectronics) {
    itemPrice = itemPrice * 90 / 100;
}
if (getsSaleDiscount) {
    itemPrice = itemPrice * 95 / 100;
}

// after: one variable per meaning
long basePrice = item.product().price() * item.quantity();
long priceAfterBulkDiscount = isBulkElectronics
        ? basePrice * (100 - BULK_ELECTRONICS_DISCOUNT_RATE) / 100
        : basePrice;
long priceAfterSaleDiscount = getsSaleDiscount
        ? priceAfterBulkDiscount * (100 - SALE_DISCOUNT_RATE) / 100
        : priceAfterBulkDiscount;
```

**완료 조건**: 공개 메서드가 단계만 나열한다(Composed Method). 추출한 메서드는 각각 값 하나를 반환한다.

**Tidying 완료 시점의 `place`** (`7d8befa`)

```java
public PlaceOrderResult place(Order order, Customer customer) {
    if (order == null) throw new IllegalArgumentException("주문이 null입니다");
    if (customer == null) throw new IllegalArgumentException("고객이 null입니다");

    boolean isVipCustomer = isVip(customer);
    List<OrderItem> validItems = itemsInStock(order);
    long itemsAmount = itemsAmountOf(validItems, isVipCustomer);
    // The shipping cost is decided by the items amount before the customer discount.
    long shippingCost = shippingCostOf(itemsAmount, customer.address());

    // The customer discount applies to the items amount only, not to the shipping cost.
    long discountedItemsAmount = itemsAmount * (100 - discountRateOf(customer)) / 100;
    order.setTotalAmount(discountedItemsAmount + shippingCost);
    order.setStatus(OrderStatus.CONFIRMED);
    order.setOrderDate(LocalDateTime.now(clock));
    // ... payment, shipment, email
}
```

이 시점의 클래스는 읽기 쉽다. 하지만 모든 규칙이 `PlaceOrder`에 있고, private 메서드들은 다른 객체의 데이터만 읽는다(Feature Envy). 다음 단계가 이것을 이동한다.

## 4. System-wide Refactoring — 클래스 사이의 이동

System-wide Refactoring은 클래스 경계를 넘는 구조 변경이다.
Tidying에서 추출한 메서드를 그 메서드가 읽는 데이터를 가진 객체로 이동한다.

| 순서 | 기법 | 하는 일 | 예제 커밋 |
|---|---|---|---|
| 1 | Move Method | 한 객체의 데이터만 읽는 메서드를 그 객체로 이동한다. 상수도 함께 이동한다 | `f4456d1` (`Customer`), `d1660d5` (`OrderItem`), `955eac2` (`Address`) |
| 2 | Hide Delegate | `a.b().method()` 형태의 호출을 `a.method()`로 변경하고 `a`가 `b`에 위임한다 | `665af18` |
| 3 | Split Phase | 외부 조회를 먼저 수행해 결과를 값으로 만든다. 그 뒤의 결정은 값만 읽는다 | `f928e19` |
| 4 | First Class Collection | 컬렉션과 그 컬렉션에 대한 루프를 한 타입으로 모은다 | `e82a8d2` |
| 5 | Tell, Don't Ask | 호출하는 쪽이 getter로 읽어 계산하고 setter로 대입하던 것을 aggregate root의 메서드 하나로 변경한다 | `ffba0ac` |

**순서의 근거**

- Move Method 3개는 서로 독립이다. 어느 것을 먼저 수행해도 된다.
- Split Phase가 Tell, Don't Ask보다 앞이다. 조회가 금액 결정 안에 있는 채로 결정 로직을 `Order`로 이동하면 entity가 재고 포트를 호출하게 된다.
- First Class Collection이 Tell, Don't Ask보다 앞이다. `Order`가 품목 전체에 대한 연산을 위임할 대상이 필요하다.

**이동할 때 지키는 경계**

- 사용처는 aggregate root의 메서드만 호출한다. `PlaceOrder`는 `Order`와 `Customer`의 메서드만 호출한다. `order.getItems()`와 setter는 제거한다.
- entity의 메서드에 포트를 인자로 전달하지 않는다. 사용처가 조회하고 결과를 값으로 전달한다(`Set<RequiredStock>`).
  - 버린 대안: `Order.confirm(InventoryService, ...)`. entity가 프로세스 밖의 협력자를 호출하므로 도메인 모델의 purity를 잃는다(DDD Trilemma).
- aggregate 내부 타입은 공개하지 않는다. `OrderItems`는 package-private이다.

**완료 조건**: 사용처(use case 클래스)에는 조회, 도메인 객체 호출, 부수효과(결제·배송·알림)만 남는다. 규칙과 상수는 도메인 객체에 있다.

**최종 `place`와 `Order.confirm`** (`ffba0ac`)

```java
// PlaceOrder: query -> decide -> side effects
public PlaceOrderResult place(Order order, Customer customer) {
    if (order == null) throw new IllegalArgumentException("주문이 null입니다");
    if (customer == null) throw new IllegalArgumentException("고객이 null입니다");

    Set<RequiredStock> coveredStocks = stocksCoveredByInventory(order);
    order.confirm(coveredStocks, customer, LocalDateTime.now(clock));

    PaymentResult paymentResult = paymentService.processPayment(customer.paymentMethod(), order.getTotalAmount());
    if (!paymentResult.success()) {
        return new PlaceOrderResult(false, "결제에 실패했습니다");
    }

    String trackingNumber = shippingService.createShipment(order, customer.address());
    emailService.send(customer.email(), "주문이 확정되었습니다: " + order.getId());
    return new PlaceOrderResult(true, trackingNumber);
}

// Order: decides with values only
public void confirm(Set<RequiredStock> coveredStocks, Customer customer, LocalDateTime orderDate) {
    long itemsAmount = items.coveredBy(coveredStocks).amount(customer.isVip());
    long shippingCost = customer.shippingCostFor(itemsAmount);
    long discountedItemsAmount = itemsAmount * (100 - customer.discountRate()) / 100;
    this.totalAmount = discountedItemsAmount + shippingCost;
    this.status = OrderStatus.CONFIRMED;
    this.orderDate = orderDate;
}
```

**규칙의 최종 위치**

| 규칙 | 절차적 구현 | 최종 |
|---|---|---|
| VIP 판정, 고객 할인율 | `PlaceOrder.place` | `Customer.isVip`, `Customer.discountRate` |
| 품목 금액과 품목 할인 | `PlaceOrder.place`의 루프 | `OrderItem.price` |
| 배송비 | `PlaceOrder.place` | `Address.shippingCostFor` |
| 유효 품목 선별, 상품 금액 합산 | `PlaceOrder.place`의 루프 | `OrderItems.coveredBy`, `OrderItems.amount` |
| 주문 금액과 확정 | `PlaceOrder.place`의 setter 호출 | `Order.confirm` |
| 재고 조회, 결제, 배송, 알림 | `PlaceOrder.place` | `PlaceOrder.place` |

## 테스트의 탐지 능력 확인

리팩터링의 안전성은 테스트가 틀린 구현을 탐지하는지에 의존한다.
절차를 마친 뒤 틀린 구현을 하나씩 주입하고 테스트가 실패하는지 확인한다.
주입 대상은 경계 연산자(`>` → `>=`), 기준 값, 조건의 누락, 계산의 기준 금액이다.
예제는 10개를 주입했고 10개 모두 테스트가 실패했다(`PlaceOrder.md`의 "탐지 확인").

## 예제를 읽는 방법

```bash
# list the 21 commits in order
git log --reverse --oneline main..example/tidying-place-order

# read one step: message (technique, reason, rejected alternative) and diff
git show 83f45ee

# follow one file through every step
git log --reverse -p main..example/tidying-place-order -- \
    src/main/java/pe/msbaek/tmpl/orderprocessing/PlaceOrder.java

# run the example tests (no docker needed)
APPROVAL_TESTS_USE_REPORTER=QuietReporter ./gradlew test \
    --tests 'pe.msbaek.tmpl.orderprocessing.*' -PwithoutSuites
```

관련 문서:

- [`PlaceOrder.md`](../src/test/java/pe/msbaek/tmpl/orderprocessing/PlaceOrder.md): 규칙, 예제 검산표, 미확정, 커밋별 진행 기록
- [`PlaceOrder.java`](../src/main/java/pe/msbaek/tmpl/orderprocessing/PlaceOrder.java), [`Order.java`](../src/main/java/pe/msbaek/tmpl/orderprocessing/Order.java): 최종 코드

## 적용 체크리스트

- [ ] 규칙과 예제 검산표를 문서로 작성했다
- [ ] 모든 테스트가 미구현 예외로 실패하는 커밋이 있다
- [ ] 절차적 구현 커밋에서 모든 테스트가 통과한다
- [ ] Tidying을 표의 순서로 적용했고 기법마다 커밋이 있다
- [ ] Tidying 완료 시점에 공개 메서드가 단계만 나열한다
- [ ] 규칙과 상수가 데이터를 가진 도메인 객체에 있다
- [ ] 사용처가 aggregate root의 메서드만 호출한다
- [ ] entity의 메서드가 포트를 인자로 받지 않는다
- [ ] 리팩터링 커밋이 테스트를 수정하지 않았다
- [ ] 틀린 구현을 주입해 테스트가 실패하는지 확인했다
