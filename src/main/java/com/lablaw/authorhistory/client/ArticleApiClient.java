package com.lablaw.authorhistory.client;

import com.lablaw.authorhistory.client.dto.ArticleResponse;
import com.lablaw.authorhistory.client.dto.ArticleUserResponse;
import com.lablaw.authorhistory.exception.ArticleApiException;
import com.lablaw.authorhistory.exception.ArticleApiTimeoutException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;

@Validated
@Component
public class ArticleApiClient {
    private final RestClient articleRestClient;

    public ArticleApiClient(RestClient articleRestClient) {
        this.articleRestClient = articleRestClient;
    }

    public ArticleUserResponse getArticleUser(@Valid @NotBlank String userName) {
        ArticleUserResponse articleUserResponse;

        try {
            articleUserResponse = articleRestClient.get()
                    .uri("/article_users?username={userName}", userName)
                    .accept(MediaType.APPLICATION_JSON).retrieve().body(ArticleUserResponse.class);
        } catch (RestClientException rEx) {
            throw toArticleApiException(rEx);
        }

        if (articleUserResponse == null) {
            throw new ArticleApiException("Empty response body from Article User API.");
        }

        return articleUserResponse;
    }

    public ArticleResponse getArticles(@Valid @NotBlank String authorName, int page) {
        ArticleResponse articleResponse;

        try {
            articleResponse = articleRestClient.get()
                    .uri("/articles?author={authorName}&page={page}", authorName, page)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve().body(ArticleResponse.class);
        } catch (RestClientException rEx) {
            throw toArticleApiException(rEx);
        }

        if (articleResponse == null) {
            throw new ArticleApiException("Empty response body from Article API.");
        }

        return articleResponse;
    }

    private ArticleApiException toArticleApiException(RestClientException rEx) {
        if (rEx.contains(HttpTimeoutException.class) || rEx.contains(SocketTimeoutException.class)) {
            return new ArticleApiTimeoutException(rEx.getMessage(), rEx);
        }
        return new ArticleApiException(rEx.getMessage(), rEx);
    }
}
