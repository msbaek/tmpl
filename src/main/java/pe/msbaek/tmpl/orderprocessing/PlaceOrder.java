package pe.msbaek.tmpl.orderprocessing;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/// Places an order: stock check, pricing, payment, shipment and notification.
/// The class is named after the use case, not after the entity: a class named after the entity
/// attracts every operation on that entity.
public class PlaceOrder {

    private static final Logger log = LoggerFactory.getLogger(PlaceOrder.class);

    private static final int VIP_PAST_ORDERS_THRESHOLD = 10;
    private static final int VIP_DISCOUNT_RATE = 15;

    private static final String ELECTRONICS = "ELECTRONICS";
    private static final int BULK_ELECTRONICS_QUANTITY_THRESHOLD = 2;
    private static final int BULK_ELECTRONICS_DISCOUNT_RATE = 10;
    private static final int SALE_DISCOUNT_RATE = 5;

    private static final String KOREA = "KOREA";
    private static final String SEOUL = "SEOUL";
    private static final long FREE_SHIPPING_AMOUNT_THRESHOLD = 100_000;
    private static final long SHIPPING_COST = 10_000;

    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final ShippingService shippingService;
    private final EmailService emailService;
    private final Clock clock;

    public PlaceOrder(InventoryService inventoryService, PaymentService paymentService,
            ShippingService shippingService, EmailService emailService, Clock clock) {
        this.inventoryService = inventoryService;
        this.paymentService = paymentService;
        this.shippingService = shippingService;
        this.emailService = emailService;
        this.clock = clock;
    }

    public PlaceOrderResult place(Order order, Customer customer) {
        if (order == null) throw new IllegalArgumentException("주문이 null입니다");
        if (customer == null) throw new IllegalArgumentException("고객이 null입니다");

        boolean isVipCustomer = false;
        if (customer.orderHistory().size() > VIP_PAST_ORDERS_THRESHOLD) {
            isVipCustomer = true;
        }
        int discountRate = 0;
        if (isVipCustomer) {
            discountRate = VIP_DISCOUNT_RATE;
        }

        // stock check and price calculation
        List<OrderItem> validItems = new ArrayList<>();
        long itemsAmount = 0;
        for (OrderItem item : order.getItems()) {
            // Only the items the stock covers are placed; the others are left out of the order amount.
            if (!inventoryService.hasStock(item.product().id(), item.quantity())) {
                continue;
            }
            validItems.add(item);

            long itemPrice = item.product().price() * item.quantity();

            // Bulk electronics discount: 10% off when more than 2 of the product are ordered.
            boolean isBulkElectronics = item.product().category().equals(ELECTRONICS)
                    && item.quantity() > BULK_ELECTRONICS_QUANTITY_THRESHOLD;
            if (isBulkElectronics) {
                itemPrice = itemPrice * (100 - BULK_ELECTRONICS_DISCOUNT_RATE) / 100;
            }

            // Sale discount: 5% off, applied to the price after the bulk electronics discount.
            // A VIP already gets the 15% customer discount, so the sale discount is not added.
            boolean getsSaleDiscount = item.product().onSale() && !isVipCustomer;
            if (getsSaleDiscount) {
                itemPrice = itemPrice * (100 - SALE_DISCOUNT_RATE) / 100;
            }

            itemsAmount += itemPrice;
        }

        // The shipping cost is decided by the items amount before the customer discount.
        // Free: above 100,000 won, in Korea, outside Seoul.
        boolean isKorea = customer.address().country().equals(KOREA);
        boolean isOutsideSeoul = !customer.address().city().equals(SEOUL);
        boolean qualifiesForFreeShipping = itemsAmount > FREE_SHIPPING_AMOUNT_THRESHOLD
                && isKorea && isOutsideSeoul && validItems.size() > 0;
        long shippingCost;
        if (qualifiesForFreeShipping) {
            shippingCost = 0;
        } else {
            shippingCost = SHIPPING_COST;
        }

        // The customer discount applies to the items amount only, not to the shipping cost.
        long discountedItemsAmount = itemsAmount * (100 - discountRate) / 100;
        order.setTotalAmount(discountedItemsAmount + shippingCost);
        order.setStatus(OrderStatus.CONFIRMED);
        LocalDateTime orderDate = LocalDateTime.now(clock);
        order.setOrderDate(orderDate);

        PaymentResult paymentResult = paymentService.processPayment(customer.paymentMethod(), order.getTotalAmount());
        if (!paymentResult.success()) {
            return new PlaceOrderResult(false, "결제에 실패했습니다");
        }

        String trackingNumber = shippingService.createShipment(order, customer.address());

        // send email
        String customerEmail = customer.email();
        emailService.send(customerEmail, "주문이 확정되었습니다: " + order.getId());

        // logging
        log.info("Order placed: {} for {}", order.getId(), customer.name());

        return new PlaceOrderResult(true, trackingNumber);
    }
}
