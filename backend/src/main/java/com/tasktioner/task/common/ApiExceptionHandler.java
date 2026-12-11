package com.tasktioner.task.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Turns every error thrown by a controller into the same JSON shape, the RFC 9457 "problem detail":
 *
 * <pre>{@code
 * { "status": 409, "title": "Conflict", "detail": "The username \"demo\" is already taken." }
 * { "status": 400, "title": "Bad Request", "detail": "Some fields need fixing.",
 *   "errors": { "title": "Title is required." } }
 * }</pre>
 *
 * <p>Both clients rely on this shape: they show {@code detail} to the user and put each entry of
 * {@code errors} under the matching form field. Spring returns the {@link ProblemDetail}'s {@code status}
 * as the HTTP status code.</p>
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** Created by Spring, which finds this class through {@code @RestControllerAdvice}. */
    public ApiExceptionHandler() {
    }

    /**
     * A request body failed its {@code @Valid} checks (e.g. a blank title or an email without "@").
     *
     * @param ex the validation failure, with one entry per invalid field
     * @return {@code 400} with an {@code errors} map of field name to message (first message per field)
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        // LinkedHashMap keeps the fields in the order they were reported
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Some fields need fixing.");
        problem.setProperty("errors", errors);
        return problem;
    }

    /**
     * The body isn't valid JSON, a date isn't {@code yyyy-MM-dd}, or a URL parameter has the wrong type
     * (e.g. {@code ?status=SOMETIMES}).
     *
     * @param ex the parsing or conversion failure
     * @return {@code 400} with a generic message
     */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ProblemDetail handleUnreadable(Exception ex) {
        return problem(HttpStatus.BAD_REQUEST, "The request has an invalid format.");
    }

    /**
     * Something the user asked for doesn't exist or isn't theirs.
     *
     * @param ex the exception thrown by a service
     * @return {@code 404} with the exception's message
     */
    @ExceptionHandler(NotFoundException.class)
    ProblemDetail handleNotFound(NotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * The request would create a duplicate (username, email or category name).
     *
     * @param ex the exception thrown by a service
     * @return {@code 409} with the exception's message
     */
    @ExceptionHandler(ConflictException.class)
    ProblemDetail handleConflict(ConflictException ex) {
        return problem(HttpStatus.CONFLICT, ex.getMessage());
    }

    /**
     * Safety net for duplicates the services didn't catch, e.g. two people registering the same username
     * at the same instant: the database's unique constraint rejects the second insert.
     *
     * @param ex the constraint violation reported by the database
     * @return {@code 409} with a generic message
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
        return problem(HttpStatus.CONFLICT, "That value is already in use.");
    }

    /**
     * One field rejected by the server's own rules (e.g. a wrong password when deleting the account).
     *
     * @param ex the exception, carrying the field name and message
     * @return {@code 400} with an {@code errors} map holding that one field, like a validation failure
     */
    @ExceptionHandler(FieldErrorException.class)
    ProblemDetail handleFieldError(FieldErrorException ex) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setProperty("errors", Map.of(ex.getField(), ex.getMessage()));
        return problem;
    }

    /**
     * Wrong username or password when signing in.
     *
     * @param ex the exception thrown by {@code AuthService}
     * @return {@code 401} with the exception's message
     */
    @ExceptionHandler(InvalidCredentialsException.class)
    ProblemDetail handleInvalidCredentials(InvalidCredentialsException ex) {
        return problem(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    /**
     * Everything else. Spring MVC's own errors (unknown URL, wrong HTTP method...) already carry the right
     * status and are passed through; anything truly unexpected is logged and answered with a {@code 500}
     * that doesn't leak internal details.
     *
     * @param ex any exception not handled above
     * @return Spring's own problem detail, or {@code 500}
     */
    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception ex) {
        if (ex instanceof ErrorResponse springMvcError) {
            return springMvcError.getBody();
        }
        log.error("Unexpected error", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong on the server. Please try again.");
    }

    /**
     * Builds a problem detail whose {@code title} is the standard reason phrase ("Not Found", "Conflict"...).
     *
     * @param status HTTP status to answer with
     * @param detail message for the user
     * @return the problem detail
     */
    private static ProblemDetail problem(HttpStatus status, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(status.getReasonPhrase());
        return problem;
    }
}
