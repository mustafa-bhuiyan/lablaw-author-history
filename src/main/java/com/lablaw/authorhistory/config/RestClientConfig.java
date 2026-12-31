package com.lablaw.authorhistory.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient articleRestClient(ArticleApiProperties properties) {
        return RestClient.builder().baseUrl(properties.baseUrl()).build();
    }
}
