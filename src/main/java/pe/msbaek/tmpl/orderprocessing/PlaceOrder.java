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
        long totalAmount = 0;
        boolean isVipCustomer = false;
        String customerEmail;
        List<OrderItem> validItems = new ArrayList<>();
        int discountRate = 0;
        long shippingCost = 0;
        String trackingNumber = null;
        LocalDateTime orderDate;

        validateOrder(order);
        checkCustomer(customer);

        customerEmail = customer.email();
        orderDate = LocalDateTime.now(clock);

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

        if (isVipCustomer) {
            discountRate = 15;
        }

        if (totalAmount > 100000 && customer.address().country().equals("KOREA")
                && !customer.address().city().equals("SEOUL") && validItems.size() > 0) {
            shippingCost = 0;
        } else {
            shippingCost = 10000;
        }

        order.setTotalAmount(calculateDiscount(totalAmount, discountRate) + shippingCost);
        order.setStatus(OrderStatus.CONFIRMED);
        order.setOrderDate(orderDate);

        PaymentResult paymentResult = paymentService.processPayment(customer.paymentMethod(), order.getTotalAmount());

        if (paymentResult.success()) {
            trackingNumber = shippingService.createShipment(order, customer.address());

            // send email
            sendEmail(customerEmail, order);

            // logging
            logOrder(order, customer);

            return new PlaceOrderResult(true, trackingNumber);
        } else {
            return new PlaceOrderResult(false, "결제에 실패했습니다");
        }
    }

    private void validateOrder(Order order) {
        if (order == null) throw new IllegalArgumentException("주문이 null입니다");
    }

    private void checkCustomer(Customer customer) {
        if (customer == null) throw new IllegalArgumentException("고객이 null입니다");
    }

    private long calculateDiscount(long amount, int discountRate) {
        return amount * (100 - discountRate) / 100;
    }

    private void sendEmail(String email, Order order) {
        emailService.send(email, "주문이 확정되었습니다: " + order.getId());
    }

    private void logOrder(Order order, Customer customer) {
        log.info("Order placed: {} for {}", order.getId(), customer.name());
    }
}
