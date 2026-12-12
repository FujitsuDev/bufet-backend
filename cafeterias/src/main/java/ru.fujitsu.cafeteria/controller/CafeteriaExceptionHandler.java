package ru.fujitsu.cafeteria.controller;

import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.OptimisticLockException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import ru.fujitsu.cafeteria.service.ProductCategoryNotFoundException;
import ru.fujitsu.cafeteria.storage.ProductImageException;

@RestControllerAdvice(basePackages = "ru.fujitsu.cafeteria.controller.cafeteria",
        assignableTypes = CategoriesController.class)
public class CafeteriaExceptionHandler {
    @ExceptionHandler(EntityNotFoundException.class)
    public ProblemDetail notFound() {
        return problem(HttpStatus.NOT_FOUND, "NOT_FOUND", "Requested resource was not found");
    }

    @ExceptionHandler({ConcurrencyFailureException.class, OptimisticLockException.class,
            DataIntegrityViolationException.class})
    public ProblemDetail conflict() {
        return problem(HttpStatus.CONFLICT, "CONFLICT", "Resource state conflicts with this operation");
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, ConstraintViolationException.class,
            HttpMessageNotReadableException.class, MissingServletRequestPartException.class})
    public ProblemDetail invalidRequest() {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Invalid request body");
    }

    @ExceptionHandler(ProductCategoryNotFoundException.class)
    public ProblemDetail invalidProductCategory(ProductCategoryNotFoundException exception) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", exception.getMessage());
    }

    @ExceptionHandler(ProductImageException.class)
    public ProblemDetail imageError(ProductImageException exception) {
        HttpStatus status = switch (exception.reason()) {
            case INVALID_IMAGE -> HttpStatus.BAD_REQUEST;
            case IMAGE_TOO_LARGE -> HttpStatus.CONTENT_TOO_LARGE;
            case UNSUPPORTED_IMAGE_FORMAT -> HttpStatus.UNSUPPORTED_MEDIA_TYPE;
            case STORAGE_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
        return problem(status, exception.reason().name(), exception.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail forbidden() {
        return problem(HttpStatus.FORBIDDEN, "FORBIDDEN", "Seller has no current cafeteria assignment");
    }

    private ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
