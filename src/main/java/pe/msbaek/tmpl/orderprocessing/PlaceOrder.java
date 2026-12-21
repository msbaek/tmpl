package pe.msbaek.tmpl.orderprocessing;

import java.time.Clock;

/// Places an order: stock check, pricing, payment, shipment and notification.
/// The class is named after the use case, not after the entity: a class named after the entity
/// attracts every operation on that entity.
public class PlaceOrder {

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
        throw new UnsupportedOperationException("not implemented yet");
    }
}
