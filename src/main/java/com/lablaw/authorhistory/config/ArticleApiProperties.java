package com.lablaw.authorhistory.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("hackerrank.api")
public record ArticleApiProperties(@NotBlank String baseUrl,
                                   long connectionTimeout,
                                   long readTimeout) {
}
