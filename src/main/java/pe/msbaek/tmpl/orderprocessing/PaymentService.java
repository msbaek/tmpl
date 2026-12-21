package pe.msbaek.tmpl.orderprocessing;

public interface PaymentService {

    PaymentResult processPayment(String paymentMethod, long amount);
}
