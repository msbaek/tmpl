package pe.msbaek.tmpl.web;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pe.msbaek.tmpl.member.MemberNotFoundException;
import pe.msbaek.tmpl.ordering.CartNotFoundException;
import pe.msbaek.tmpl.ordering.CheckOutRejectedException;
import pe.msbaek.tmpl.ordering.NegativeAmountException;

/// Error handling is separated from controllers from the start: one place per status,
/// instead of @ExceptionHandler methods scattered across controllers as they multiply.
/// Handlers return ProblemDetail (RFC 9457), the same body format Spring uses for its own errors.
/// Spring MVC's own exceptions (e.g. a path variable that does not convert, 400) are not handled here:
/// spring.mvc.problemdetails.enabled: true registers Spring Boot's ProblemDetailsExceptionHandler for them.
/// That advice is ordered before this class (@Order(0); this class has no @Order),
/// so a handler for one of those exceptions here would have no effect.
/// One way to customize them is to extend ResponseEntityExceptionHandler, which replaces Boot's advice
/// (Boot registers it only while no ResponseEntityExceptionHandler bean exists).
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MemberNotFoundException.class)
    public ProblemDetail notFound(MemberNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(CartNotFoundException.class)
    public ProblemDetail notFound(CartNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(NegativeAmountException.class)
    public ProblemDetail badRequest(NegativeAmountException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(CheckOutRejectedException.class)
    public ProblemDetail conflict(CheckOutRejectedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    /// An optimistic lock conflict: another request changed the same data first.
    /// The exception message names the entity and its id, so it is not passed to the client.
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail conflict(OptimisticLockingFailureException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "다른 요청이 같은 데이터를 먼저 변경했습니다");
    }
}
