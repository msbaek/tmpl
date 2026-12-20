package pe.msbaek.tmpl.ordering;

/// A coupon or mileage request value below 0 (rule 11).
public class NegativeAmountException extends RuntimeException {

    private NegativeAmountException(String message) {
        super(message);
    }

    public static NegativeAmountException coupon(long coupon) {
        return new NegativeAmountException("쿠폰은 0 이상이어야 합니다: coupon=" + coupon);
    }

    public static NegativeAmountException mileage(long mileage) {
        return new NegativeAmountException("마일리지는 0 이상이어야 합니다: mileage=" + mileage);
    }
}
