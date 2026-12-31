package com.lablaw.authorhistory.exception;

public class ArticleApiException extends RuntimeException {
    public ArticleApiException(String message, Throwable cause) {
        super(message, cause);
    }

    public ArticleApiException(String message) {
        super(message);
    }
}
