package com.aurenor.ledger.adapter.web;

import com.aurenor.ledger.domain.LedgerException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps ledger rule violations to RFC 9457 problem details with a stable "code" property. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(LedgerException.class)
    ProblemDetail ledger(LedgerException e) {
        HttpStatus status = switch (e.code()) {
            case UNKNOWN_ACCOUNT, UNKNOWN_HOLD -> HttpStatus.NOT_FOUND;
            case IDEMPOTENCY_CONFLICT -> HttpStatus.CONFLICT;
            default -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, e.getMessage());
        problem.setTitle("Ledger rule: " + e.code().name().toLowerCase().replace('_', ' '));
        problem.setProperty("code", e.code().name());
        return problem;
    }
}
