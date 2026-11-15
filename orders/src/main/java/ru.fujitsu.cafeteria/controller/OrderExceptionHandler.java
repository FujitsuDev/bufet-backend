package ru.fujitsu.cafeteria.controller;

import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.OptimisticLockException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.fujitsu.cafeteria.exception.InvalidOrderStatusUpdateException;
import ru.fujitsu.cafeteria.exception.OrderRequestException;

@RestControllerAdvice(assignableTypes = {ClientOrderController.class, SellerOrderController.class})
public class OrderExceptionHandler {

    @ExceptionHandler(OrderRequestException.class)
    public ProblemDetail handleRequest(OrderRequestException exception) {
        ProblemDetail problem = problem(exception.getStatus(), exception.getCode(), exception.getMessage());
        if (!exception.getShortages().isEmpty()) {
            problem.setProperty("shortages", exception.getShortages());
        }
        return problem;
    }

    @ExceptionHandler(InvalidOrderStatusUpdateException.class)
    public ProblemDetail handleInvalidTransition(InvalidOrderStatusUpdateException exception) {
        return problem(HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION", exception.getMessage());
    }

    @ExceptionHandler({ConcurrencyFailureException.class, OptimisticLockException.class})
    public ProblemDetail handleConflict() {
        return problem(HttpStatus.CONFLICT, "CONFLICT", "Конкурентное изменение заказа или остатков");
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ProblemDetail handleNotFound() {
        return problem(HttpStatus.NOT_FOUND, "NOT_FOUND", "Запрошенный объект не найден");
    }

    private ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
