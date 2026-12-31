package com.lablaw.authorhistory.exception;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@ControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleValidationException(ConstraintViolationException exception) {
        logger.error("Validation error occurred! Error Message: "+ exception.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "A validation exception occurred! Error message: "+ exception.getMessage());
    }

    @ExceptionHandler(ArticleApiException.class)
    public ProblemDetail handleArticleApiException(ArticleApiException exception) {
        logger.error("Article API error occurred! Error Message: "+ exception.getMessage(), exception);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "The Article API request failed!");
    }

    @ExceptionHandler(ArticleApiTimeoutException.class)
    public  ProblemDetail handleArticleApiTimeoutException(ArticleApiTimeoutException exception) {
        logger.error("Article API timeout occurred! Error Message: "+ exception.getMessage(), exception);
        return  ProblemDetail.forStatusAndDetail(HttpStatus.GATEWAY_TIMEOUT, "The Article API request timed out!");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpectedException(Exception exception) {
        logger.error("Unexpected error occurred! Error Message: "+ exception.getMessage(), exception);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
    }
}
