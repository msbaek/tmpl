package pe.msbaek.tmpl.orderprocessing;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
        if (order == null) throw new IllegalArgumentException("주문이 null입니다");
        if (customer == null) throw new IllegalArgumentException("고객이 null입니다");

        Set<RequiredStock> coveredStocks = stocksCoveredByInventory(order);

        boolean isVipCustomer = customer.isVip();
        List<OrderItem> validItems = itemsCoveredBy(coveredStocks, order);
        long itemsAmount = itemsAmountOf(validItems, isVipCustomer);
        // The shipping cost is decided by the items amount before the customer discount.
        long shippingCost = customer.shippingCostFor(itemsAmount);

        // The customer discount applies to the items amount only, not to the shipping cost.
        long discountedItemsAmount = itemsAmount * (100 - customer.discountRate()) / 100;
        order.setTotalAmount(discountedItemsAmount + shippingCost);
        order.setStatus(OrderStatus.CONFIRMED);
        order.setOrderDate(LocalDateTime.now(clock));

        PaymentResult paymentResult = paymentService.processPayment(customer.paymentMethod(), order.getTotalAmount());
        if (!paymentResult.success()) {
            return new PlaceOrderResult(false, "결제에 실패했습니다");
        }

        String trackingNumber = shippingService.createShipment(order, customer.address());
        emailService.send(customer.email(), "주문이 확정되었습니다: " + order.getId());
        log.info("Order placed: {} for {}", order.getId(), customer.name());

        return new PlaceOrderResult(true, trackingNumber);
    }

    private Set<RequiredStock> stocksCoveredByInventory(Order order) {
        Set<RequiredStock> coveredStocks = new HashSet<>();
        for (OrderItem item : order.getItems()) {
            RequiredStock stock = item.requiredStock();
            if (inventoryService.hasStock(stock.productId(), stock.quantity())) {
                coveredStocks.add(stock);
            }
        }
        return coveredStocks;
    }

    /// Only the items the stock covers are placed; the others are left out of the order amount.
    private List<OrderItem> itemsCoveredBy(Set<RequiredStock> coveredStocks, Order order) {
        List<OrderItem> validItems = new ArrayList<>();
        for (OrderItem item : order.getItems()) {
            if (!coveredStocks.contains(item.requiredStock())) {
                continue;
            }
            validItems.add(item);
        }
        return validItems;
    }

    private long itemsAmountOf(List<OrderItem> items, boolean isVipCustomer) {
        long itemsAmount = 0;
        for (OrderItem item : items) {
            itemsAmount += item.price(isVipCustomer);
        }
        return itemsAmount;
    }
}
