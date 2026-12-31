package com.lablaw.authorhistory.controller;

import com.lablaw.authorhistory.client.ArticleApiClient;
import com.lablaw.authorhistory.client.dto.Article;
import com.lablaw.authorhistory.client.dto.ArticleResponse;
import com.lablaw.authorhistory.client.dto.ArticleUser;
import com.lablaw.authorhistory.client.dto.ArticleUserResponse;
import com.lablaw.authorhistory.exception.ArticleApiException;
import com.lablaw.authorhistory.exception.ArticleApiTimeoutException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.net.http.HttpTimeoutException;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Runs the controller, service and exception handler together; only the outbound client is mocked. */
@SpringBootTest
@AutoConfigureMockMvc
class AuthorHistoryControllerIntegrationTest {

    private static final String URL = "/api/author-history";
    private static final String AUTHOR = "epaga";
    // Stands for an upstream or internal message that must never reach the caller.
    private static final String INTERNAL_DETAIL = "I/O error on GET http://internal-host/secret";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ArticleApiClient articleApiClient;

    @Test
    void returnsTheHistoryAsAJsonArray() throws Exception {
        givenUser("About me");
        when(articleApiClient.getArticles(AUTHOR, 1)).thenReturn(new ArticleResponse(1, 10, 3, 1, List.of(
                new Article("Title", AUTHOR, null),
                new Article(null, AUTHOR, "Story title"),
                new Article(null, AUTHOR, null))));

        mockMvc.perform(get(URL).param("author", AUTHOR))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        ["About me", "Title", "Story title"]
                        """, org.springframework.test.json.JsonCompareMode.STRICT));
    }

    @Test
    void returnsAnEmptyArrayForAnUnknownAuthor() throws Exception {
        when(articleApiClient.getArticleUser(AUTHOR))
                .thenReturn(new ArticleUserResponse(1, 10, 0, 0, List.of()));
        when(articleApiClient.getArticles(AUTHOR, 1))
                .thenReturn(new ArticleResponse(1, 10, 0, 0, List.of()));

        mockMvc.perform(get(URL).param("author", AUTHOR))
                .andExpect(status().isOk())
                .andExpect(content().json("[]", org.springframework.test.json.JsonCompareMode.STRICT));
    }

    @Test
    void rejectsAMissingAuthor() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(articleApiClient);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void rejectsABlankAuthor(String author) throws Exception {
        mockMvc.perform(get(URL).param("author", author))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value(containsString("author: must not be blank")));
        verifyNoInteractions(articleApiClient);
    }

    @Test
    void reportsAnUpstreamFailureOnUserLookupAsBadGateway() throws Exception {
        when(articleApiClient.getArticleUser(AUTHOR)).thenThrow(new ArticleApiException(INTERNAL_DETAIL));

        expectBadGateway();
    }

    @Test
    void reportsAnUpstreamFailureOnArticlesAsBadGateway() throws Exception {
        givenUser("About me");
        when(articleApiClient.getArticles(AUTHOR, 1)).thenThrow(new ArticleApiException(INTERNAL_DETAIL));

        expectBadGateway();
    }

    @Test
    void reportsAnUpstreamTimeoutAsGatewayTimeout() throws Exception {
        when(articleApiClient.getArticleUser(AUTHOR))
                .thenThrow(new ArticleApiTimeoutException(INTERNAL_DETAIL, new HttpTimeoutException("timed out")));

        mockMvc.perform(get(URL).param("author", AUTHOR))
                .andExpect(status().isGatewayTimeout())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(504))
                .andExpect(jsonPath("$.detail").value("The Article API request timed out!"));
    }

    @Test
    void reportsAnUnexpectedErrorAsInternalServerError() throws Exception {
        when(articleApiClient.getArticleUser(AUTHOR)).thenThrow(new IllegalStateException(INTERNAL_DETAIL));

        mockMvc.perform(get(URL).param("author", AUTHOR))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred"));
    }

    @Test
    void rejectsOtherHttpMethods() throws Exception {
        mockMvc.perform(post(URL).param("author", AUTHOR))
                .andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(articleApiClient);
    }

    private void givenUser(String about) {
        when(articleApiClient.getArticleUser(AUTHOR)).thenReturn(
                new ArticleUserResponse(1, 10, 1, 1, List.of(new ArticleUser(1, AUTHOR, about))));
    }

    private void expectBadGateway() throws Exception {
        mockMvc.perform(get(URL).param("author", AUTHOR))
                .andExpect(status().isBadGateway())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.detail").value("The Article API request failed!"));
    }
}
