package pe.msbaek.tmpl.orderprocessing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pe.msbaek.tmpl.orderprocessing.CustomerBuilder.aCustomer;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/// Unit tests of PlaceOrder. No Spring context, no database; the four ports are fakes.
/// The expected amounts are the figures of the example table in PlaceOrder.md.
///
/// Test list (degenerate -> general)
/// - [x] 주문이 null이면 거부한다
/// - [x] 고객이 null이면 거부한다
/// - [x] 주문 금액, 상태, 주문 일시를 주문에 기록한다 (예제 1)
/// - [x] 고객의 결제 수단으로 주문 금액을 결제한다 (예제 1)
/// - [x] 배송을 생성하고 확정 알림을 보내고 운송장 번호를 반환한다 (예제 1)
/// - [x] 상품 금액과 배송지로 배송비를 정한다 (예제 S1~S4)
/// - [x] VIP는 상품 금액의 15%를 할인한다 (예제 D1, D2)
/// - [x] 전자제품은 수량이 2개를 초과하면 10% 할인한다 (예제 P1~P3)
/// - [x] 세일 상품은 5% 할인한다 (예제 P4)
/// - [x] 세일 할인은 VIP에게 적용하지 않는다 (예제 P5)
/// - [x] 전자제품 할인을 먼저, 세일 할인을 다음에 적용한다 (예제 P6)
/// - [x] 배송비는 고객 할인을 적용하기 전의 상품 금액으로 정한다 (예제 S5)
/// - [x] 배송비는 품목 할인을 적용한 뒤의 상품 금액으로 정한다 (예제 S6)
/// - [x] 재고가 없는 품목은 제외한다 (예제 I1)
/// - [x] 재고가 주문 수량보다 적은 품목은 제외한다 (예제 I2, I3)
/// - [x] 결제가 실패하면 배송과 알림을 수행하지 않는다 (예제 F1)
class PlaceOrderTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 12, 10, 30);
    private static final long ORDER_ID = 1L;
    private static final int VIP_PAST_ORDERS = 11;

    private final Map<Long, Integer> stockByProductId = new HashMap<>();
    private final List<String> payments = new ArrayList<>();
    private final List<String> shipments = new ArrayList<>();
    private final List<String> emails = new ArrayList<>();
    private boolean paymentSucceeds = true;
    private long nextProductId = 1;

    private final PlaceOrder placeOrder = new PlaceOrder(
            // A product without a registered stock has enough stock.
            (productId, quantity) -> stockByProductId.getOrDefault(productId, Integer.MAX_VALUE) >= quantity,
            (paymentMethod, amount) -> {
                payments.add(paymentMethod + " " + amount);
                return new PaymentResult(paymentSucceeds);
            },
            (order, address) -> {
                shipments.add(order.getId() + " -> " + address.country() + "/" + address.city());
                return "TRK-" + order.getId();
            },
            (to, message) -> emails.add(to + " | " + message),
            Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE));

    @Test
    @DisplayName("주문이 null이면 거부한다")
    void rejectsNullOrder() {
        assertThatThrownBy(() -> placeOrder.place(null, aCustomer().build()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("주문이 null입니다");
    }

    @Test
    @DisplayName("고객이 null이면 거부한다")
    void rejectsNullCustomer() {
        Order order = orderOf(item(book(20_000), 1));

        assertThatThrownBy(() -> placeOrder.place(order, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("고객이 null입니다");
    }

    @Test
    @DisplayName("주문 금액, 상태, 주문 일시를 주문에 기록한다")
    void recordsAmountStatusAndDateOnOrder() {
        // Example 1: 20,000 + shipping 10,000.
        Order order = orderOf(item(book(20_000), 1));

        placeOrder.place(order, aCustomer().build());

        assertThat(order.getTotalAmount()).isEqualTo(30_000);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.getOrderDate()).isEqualTo(NOW);
    }

    @Test
    @DisplayName("고객의 결제 수단으로 주문 금액을 결제한다")
    void paysOrderAmountWithPaymentMethodOfCustomer() {
        Order order = orderOf(item(book(20_000), 1));

        placeOrder.place(order, aCustomer().build());

        assertThat(payments).containsExactly("CARD 30000");
    }

    @Test
    @DisplayName("배송을 생성하고 확정 알림을 보내고 운송장 번호를 반환한다")
    void shipsNotifiesAndReturnsTrackingNumber() {
        Order order = orderOf(item(book(20_000), 1));

        PlaceOrderResult result = placeOrder.place(order, aCustomer().build());

        assertThat(result).isEqualTo(new PlaceOrderResult(true, "TRK-1"));
        assertThat(shipments).containsExactly("1 -> KOREA/BUSAN");
        assertThat(emails).containsExactly("hong@example.com | 주문이 확정되었습니다: 1");
    }

    @ParameterizedTest(name = "S{index}: 상품 금액 {0}원, 배송지 {1}/{2} → 주문 금액 {3}원")
    @DisplayName("상품 금액과 배송지로 배송비를 정한다")
    @CsvSource({
            "100000, KOREA, BUSAN, 110000",
            "100001, KOREA, BUSAN, 100001",
            "100001, KOREA, SEOUL, 110001",
            "100001, JAPAN, TOKYO, 110001",
    })
    void decidesShippingCostByItemsAmountAndAddress(long itemsAmount, String country, String city, long expected) {
        Order order = orderOf(item(book(itemsAmount), 1));

        placeOrder.place(order, aCustomer().livingIn(country, city).build());

        assertThat(order.getTotalAmount()).isEqualTo(expected);
    }

    @ParameterizedTest(name = "D{index}: 주문 이력 {0}건 → 주문 금액 {1}원")
    @DisplayName("VIP는 상품 금액의 15%를 할인한다")
    @CsvSource({
            "10, 30000",
            "11, 27000",
    })
    void discountsItemsAmountForVip(int pastOrders, long expected) {
        // One 20,000 won book; the shipping cost is 10,000 in both rows.
        Order order = orderOf(item(book(20_000), 1));

        placeOrder.place(order, aCustomer().withPastOrders(pastOrders).build());

        assertThat(order.getTotalAmount()).isEqualTo(expected);
    }

    @ParameterizedTest(name = "P{index}: {0} 30,000원 × {1}개 → 주문 금액 {2}원")
    @DisplayName("전자제품은 수량이 2개를 초과하면 10% 할인한다")
    @CsvSource({
            "ELECTRONICS, 3, 91000",
            "ELECTRONICS, 2, 70000",
            "BOOK, 3, 100000",
    })
    void discountsBulkElectronics(String category, int quantity, long expected) {
        // The shipping cost is 10,000 in every row.
        Order order = orderOf(item(product(category, 30_000, false), quantity));

        placeOrder.place(order, aCustomer().build());

        assertThat(order.getTotalAmount()).isEqualTo(expected);
    }

    @Test
    @DisplayName("세일 상품은 5% 할인한다")
    void discountsProductOnSale() {
        // Example P4: 20,000 x 95% + shipping 10,000.
        Order order = orderOf(item(product("BOOK", 20_000, true), 1));

        placeOrder.place(order, aCustomer().build());

        assertThat(order.getTotalAmount()).isEqualTo(29_000);
    }

    @Test
    @DisplayName("세일 할인은 VIP에게 적용하지 않는다")
    void doesNotDiscountProductOnSaleForVip() {
        // Example P5: 20,000 x 85% + shipping 10,000. With the sale discount it would be 26,150.
        Order order = orderOf(item(product("BOOK", 20_000, true), 1));

        placeOrder.place(order, aCustomer().withPastOrders(VIP_PAST_ORDERS).build());

        assertThat(order.getTotalAmount()).isEqualTo(27_000);
    }

    @Test
    @DisplayName("전자제품 할인을 먼저, 세일 할인을 다음에 적용한다")
    void appliesBulkElectronicsDiscountThenSaleDiscount() {
        // Example P6: 90,000 x 90% = 81,000, 81,000 x 95% = 76,950, + shipping 10,000.
        Order order = orderOf(item(product("ELECTRONICS", 30_000, true), 3));

        placeOrder.place(order, aCustomer().build());

        assertThat(order.getTotalAmount()).isEqualTo(86_950);
    }

    @Test
    @DisplayName("배송비는 고객 할인을 적용하기 전의 상품 금액으로 정한다")
    void decidesShippingCostBeforeCustomerDiscount() {
        // Example S5: 110,000 is above 100,000, so shipping is free. 110,000 x 85% = 93,500.
        // Deciding by the discounted 93,500 would add shipping 10,000.
        Order order = orderOf(item(book(110_000), 1));

        placeOrder.place(order, aCustomer().withPastOrders(VIP_PAST_ORDERS).build());

        assertThat(order.getTotalAmount()).isEqualTo(93_500);
    }

    @Test
    @DisplayName("배송비는 품목 할인을 적용한 뒤의 상품 금액으로 정한다")
    void decidesShippingCostAfterItemDiscount() {
        // Example S6: 105,000 x 90% = 94,500 is not above 100,000, so shipping is 10,000.
        Order order = orderOf(item(product("ELECTRONICS", 35_000, false), 3));

        placeOrder.place(order, aCustomer().build());

        assertThat(order.getTotalAmount()).isEqualTo(104_500);
    }

    @Test
    @DisplayName("재고가 없는 품목은 제외한다")
    void excludesItemWithoutStock() {
        // Example I1: only the 20,000 item is in stock, + shipping 10,000.
        OrderItem inStock = item(book(20_000), 1);
        OrderItem withoutStock = item(book(30_000), 1);
        stockByProductId.put(withoutStock.product().id(), 0);
        Order order = orderOf(inStock, withoutStock);

        placeOrder.place(order, aCustomer().build());

        assertThat(order.getTotalAmount()).isEqualTo(30_000);
    }

    @ParameterizedTest(name = "수량 3개, 재고 {0}개 → 주문 금액 {1}원")
    @DisplayName("재고가 주문 수량보다 적은 품목은 제외한다")
    @CsvSource({
            "2, 30000",
            "3, 60000",
    })
    void excludesItemWhoseStockIsShortOfQuantity(int stock, long expected) {
        // Examples I2, I3: a 20,000 item in stock and 10,000 x 3 of a product with the given stock.
        OrderItem inStock = item(book(20_000), 1);
        OrderItem threeOfLimitedStock = item(book(10_000), 3);
        stockByProductId.put(threeOfLimitedStock.product().id(), stock);
        Order order = orderOf(inStock, threeOfLimitedStock);

        placeOrder.place(order, aCustomer().build());

        assertThat(order.getTotalAmount()).isEqualTo(expected);
    }

    @Test
    @DisplayName("결제가 실패하면 배송과 알림을 수행하지 않는다")
    void doesNotShipOrNotifyWhenPaymentFails() {
        // Example F1.
        paymentSucceeds = false;
        Order order = orderOf(item(book(20_000), 1));

        PlaceOrderResult result = placeOrder.place(order, aCustomer().build());

        assertThat(result).isEqualTo(new PlaceOrderResult(false, "결제에 실패했습니다"));
        assertThat(shipments).isEmpty();
        assertThat(emails).isEmpty();
    }

    private Order orderOf(OrderItem... items) {
        return new Order(ORDER_ID, List.of(items));
    }

    private OrderItem item(Product product, int quantity) {
        return new OrderItem(product, quantity);
    }

    private Product book(long price) {
        return product("BOOK", price, false);
    }

    private Product product(String category, long price, boolean onSale) {
        return new Product(nextProductId++, price, category, onSale);
    }
}
