package pe.msbaek.tmpl.orderprocessing;

public interface ShippingService {

    /// Creates a shipment of the order to the address and returns its tracking number.
    String createShipment(Order order, Address address);
}
