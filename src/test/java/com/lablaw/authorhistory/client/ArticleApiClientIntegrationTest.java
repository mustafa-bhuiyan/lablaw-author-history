package com.lablaw.authorhistory.client;

import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.lablaw.authorhistory.client.dto.Article;
import com.lablaw.authorhistory.client.dto.ArticleUser;
import com.lablaw.authorhistory.exception.ArticleApiException;
import com.lablaw.authorhistory.exception.ArticleApiTimeoutException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class ArticleApiClientIntegrationTest {

    @RegisterExtension
    static final WireMockExtension server = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void apiProperties(DynamicPropertyRegistry registry) {
        registry.add("hackerrank.api.base-url", server::baseUrl);
        // Different values, so that mixing up the two timeouts is caught.
        registry.add("hackerrank.api.connection-timeout", () -> 10);
        registry.add("hackerrank.api.read-timeout", () -> 1);
    }

    @Autowired
    private ArticleApiClient client;

    @Test
    void returnsTheArticleUser() {
        server.stubFor(get("/article_users?username=epaga").willReturn(okJson("""
                {"page":1,"per_page":10,"total":1,"total_pages":1,
                 "data":[{"id":1,"username":"epaga","about":"Java developer"}]}
                """)));

        assertThat(client.getArticleUser("epaga").data())
                .containsExactly(new ArticleUser(1, "epaga", "Java developer"));
    }

    @Test
    void returnsTheRequestedPageOfArticles() {
        server.stubFor(get("/articles?author=epaga&page=2").willReturn(okJson("""
                {"page":2,"per_page":10,"total":11,"total_pages":2,
                 "data":[{"title":"Title","author":"epaga","story_title":"Story title"}]}
                """)));

        var response = client.getArticles("epaga", 2);

        assertThat(response.totalPages()).isEqualTo(2);
        assertThat(response.data()).containsExactly(new Article("Title", "epaga", "Story title"));
    }

    @Test
    void encodesSpecialCharactersInTheName() {
        server.stubFor(get(anyUrl()).willReturn(okJson("""
                {"data":[],"page":1,"per_page":10,"total":0,"total_pages":0}
                """)));

        client.getArticleUser("a&b c");

        server.verify(getRequestedFor(urlPathEqualTo("/article_users"))
                .withQueryParam("username", equalTo("a&b c")));
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 404, 429})
    void wrapsClientErrors(int status) {
        server.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(status)));

        assertBothCallsFail(HttpClientErrorException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {500, 503})
    void wrapsServerErrors(int status) {
        server.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(status)));

        assertBothCallsFail(HttpServerErrorException.class);
    }

    @Test
    void wrapsMalformedResponses() {
        server.stubFor(get(anyUrl()).willReturn(okJson("{\"page\":1,")));

        assertBothCallsFail(RestClientException.class);
    }

    @Test
    void wrapsConnectionResets() {
        server.stubFor(get(anyUrl()).willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));

        assertBothCallsFail(RestClientException.class);
    }

    @Test
    void reportsATimeoutWhenTheResponseIsSlow() {
        server.stubFor(get(anyUrl()).willReturn(ok().withFixedDelay(2000)));

        assertBothCallsTimeOut();
    }

    @Test
    void reportsATimeoutWhenTheResponseBodyStalls() {
        // Headers arrive at once; the body is then spread over 4 seconds.
        server.stubFor(get(anyUrl()).willReturn(okJson("""
                {"data":[],"page":1,"per_page":10,"total":0,"total_pages":0}
                """).withChunkedDribbleDelay(2, 4000)));

        assertBothCallsTimeOut();
    }

    @Test
    void reportsEmptyResponseBodies() {
        server.stubFor(get(anyUrl()).willReturn(ok().withHeader("Content-Type", "application/json")));

        assertThatThrownBy(() -> client.getArticleUser("epaga"))
                .hasMessage("Empty response body from Article User API.");
        assertThatThrownBy(() -> client.getArticles("epaga", 1))
                .hasMessage("Empty response body from Article API.");
    }

    @Test
    void rejectsBlankNamesWithoutCallingTheApi() {
        assertThatThrownBy(() -> client.getArticleUser(" "))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> client.getArticles(" ", 1))
                .isInstanceOf(ConstraintViolationException.class);

        assertThat(server.getAllServeEvents()).isEmpty();
    }

    private void assertBothCallsTimeOut() {
        assertThatThrownBy(() -> client.getArticleUser("epaga"))
                .isExactlyInstanceOf(ArticleApiTimeoutException.class);
        assertThatThrownBy(() -> client.getArticles("epaga", 1))
                .isExactlyInstanceOf(ArticleApiTimeoutException.class);
    }

    private void assertBothCallsFail(Class<? extends Throwable> cause) {
        assertThatThrownBy(() -> client.getArticleUser("epaga"))
                .isExactlyInstanceOf(ArticleApiException.class)
                .hasCauseInstanceOf(cause);
        assertThatThrownBy(() -> client.getArticles("epaga", 1))
                .isExactlyInstanceOf(ArticleApiException.class)
                .hasCauseInstanceOf(cause);
    }
}
