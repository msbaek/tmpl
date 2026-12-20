package pe.msbaek.tmpl.ordering;

public class CartNotFoundException extends RuntimeException {

    public CartNotFoundException(Long id) {
        super("장바구니를 찾을 수 없습니다: id=" + id);
    }
}
