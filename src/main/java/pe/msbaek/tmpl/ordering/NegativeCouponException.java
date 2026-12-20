package pe.msbaek.tmpl.ordering;

public class NegativeCouponException extends RuntimeException {

    public NegativeCouponException(long coupon) {
        super("쿠폰은 0 이상이어야 합니다: coupon=" + coupon);
    }
}
