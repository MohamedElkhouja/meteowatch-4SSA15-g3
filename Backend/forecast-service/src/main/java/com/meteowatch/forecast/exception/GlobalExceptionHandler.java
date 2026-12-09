
package com.meteowatch.forecast.exception;

import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleResourceNotFound(
            ResourceNotFoundException exception) {

        return problem(
                HttpStatus.NOT_FOUND,
                "Resource not found",
                exception.getMessage()
        );
    }

    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentNotValidException.class,
            IllegalArgumentException.class
    })
    public ProblemDetail handleBadRequest(Exception exception) {

        return problem(
                HttpStatus.BAD_REQUEST,
                "Bad request",
                exception.getMessage()
        );
    }

    @ExceptionHandler(ExternalApiException.class)
    public ProblemDetail handleExternalApiFailure(
            ExternalApiException exception) {

        ProblemDetail problem = problem(
                HttpStatus.BAD_GATEWAY,
                "External API error",
                exception.getMessage()
        );

        problem.setProperty(
                "lastStoredForecasts",
                exception.getLastStoredForecasts()
        );

        return problem;
    }

    @ExceptionHandler(FeignException.class)
    public ProblemDetail handleFeignFailure(FeignException exception) {

        return problem(
                HttpStatus.BAD_GATEWAY,
                "Service unavailable",
                "A dependent service could not be reached."
        );
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpectedError(Exception exception) {

        return problem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal server error",
                "An unexpected error occurred."
        );
    }

    private ProblemDetail problem(
            HttpStatus status,
            String title,
            String detail) {

        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(status, detail);

        problem.setTitle(title);

        return problem;
    }
}
