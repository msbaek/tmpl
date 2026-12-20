package pe.msbaek.tmpl.ordering;

/// A check-out request that conflicts with the state of the cart. Mapped to 409.
public class CheckOutRejectedException extends RuntimeException {

    public CheckOutRejectedException(String message) {
        super(message);
    }
}
