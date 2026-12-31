package com.lablaw.authorhistory.service;

import com.lablaw.authorhistory.client.ArticleApiClient;
import com.lablaw.authorhistory.client.dto.Article;
import com.lablaw.authorhistory.client.dto.ArticleResponse;
import com.lablaw.authorhistory.client.dto.ArticleUser;
import com.lablaw.authorhistory.client.dto.ArticleUserResponse;
import com.lablaw.authorhistory.exception.ArticleApiException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthorHistoryServiceTest {

    private static final String AUTHOR = "epaga";

    @Mock
    private ArticleApiClient articleApiClient;

    @InjectMocks
    private AuthorHistoryService service;

    @Nested
    class About {

        @Test
        void isTheFirstEntryOfTheHistory() {
            givenAbout("Java developer");
            givenArticles(page(1, 1, article("First", null)));

            assertThat(service.getAuthorHistory(AUTHOR)).containsExactly("Java developer", "First");
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = "   ")
        void isNotStoredWhenMissing(String about) {
            givenAbout(about);
            givenArticles(page(1, 1, article("First", null)));

            assertThat(service.getAuthorHistory(AUTHOR)).containsExactly("First");
        }

        @Test
        void isNotStoredWhenNoUserIsFound() {
            when(articleApiClient.getArticleUser(AUTHOR))
                    .thenReturn(new ArticleUserResponse(1, 10, 0, 0, List.of()));
            givenArticles(page(1, 1, article("First", null)));

            assertThat(service.getAuthorHistory(AUTHOR)).containsExactly("First");
        }
    }

    @Nested
    class Titles {

        @Test
        void titleWinsOverStoryTitle() {
            givenAbout(null);
            givenArticles(page(1, 1, article("Title", "Story title")));

            assertThat(service.getAuthorHistory(AUTHOR)).containsExactly("Title");
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = "   ")
        void storyTitleIsUsedWhenTitleIsMissing(String title) {
            givenAbout(null);
            givenArticles(page(1, 1, article(title, "Story title")));

            assertThat(service.getAuthorHistory(AUTHOR)).containsExactly("Story title");
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = "   ")
        void recordIsIgnoredWhenBothTitlesAreMissing(String missing) {
            givenAbout(null);
            givenArticles(page(1, 1, article(missing, missing), article("Kept", null)));

            assertThat(service.getAuthorHistory(AUTHOR)).containsExactly("Kept");
        }

        @Test
        void historyIsEmptyWhenThereIsNothingToStore() {
            givenAbout(null);
            givenArticles(page(1, 0));

            assertThat(service.getAuthorHistory(AUTHOR)).isEmpty();
        }
    }

    @Nested
    class Pagination {

        @Test
        void collectsTitlesFromEveryPageInOrder() {
            givenAbout("About");
            givenPage(1, page(1, 3, article("One", null)));
            givenPage(2, page(2, 3, article(null, "Two")));
            givenPage(3, page(3, 3, article("Three", null)));

            assertThat(service.getAuthorHistory(AUTHOR)).containsExactly("About", "One", "Two", "Three");
            InOrder order = inOrder(articleApiClient);
            order.verify(articleApiClient).getArticles(AUTHOR, 1);
            order.verify(articleApiClient).getArticles(AUTHOR, 2);
            order.verify(articleApiClient).getArticles(AUTHOR, 3);
        }

        @ParameterizedTest
        @ValueSource(ints = {0, 1})
        void fetchesOnceWhenThereIsAtMostOnePage(int totalPages) {
            givenAbout(null);
            givenArticles(page(1, totalPages));

            service.getAuthorHistory(AUTHOR);

            verify(articleApiClient).getArticles(AUTHOR, 1);
            verify(articleApiClient, times(1)).getArticles(eq(AUTHOR), anyInt());
        }
    }

    @Nested
    class Dependencies {

        @Test
        void queriesTheUserBeforeTheArticlesWithTheGivenAuthor() {
            givenAbout("About");
            givenArticles(page(1, 1));

            service.getAuthorHistory(AUTHOR);

            InOrder order = inOrder(articleApiClient);
            order.verify(articleApiClient).getArticleUser(AUTHOR);
            order.verify(articleApiClient).getArticles(AUTHOR, 1);
            verifyNoMoreInteractions(articleApiClient);
        }

        @Test
        void userLookupFailurePropagatesAndSkipsArticles() {
            ArticleApiException failure = new ArticleApiException("users down");
            when(articleApiClient.getArticleUser(AUTHOR)).thenThrow(failure);

            assertThatThrownBy(() -> service.getAuthorHistory(AUTHOR)).isSameAs(failure);
            verify(articleApiClient).getArticleUser(AUTHOR);
            verifyNoMoreInteractions(articleApiClient);
        }

        @Test
        void failureOnALaterPagePropagatesInsteadOfReturningPartialHistory() {
            givenAbout("About");
            ArticleApiException failure = new ArticleApiException("page 2 failed");
            givenPage(1, page(1, 2, article("One", null)));
            when(articleApiClient.getArticles(AUTHOR, 2)).thenThrow(failure);

            assertThatThrownBy(() -> service.getAuthorHistory(AUTHOR)).isSameAs(failure);
        }
    }

    private void givenAbout(String about) {
        when(articleApiClient.getArticleUser(AUTHOR)).thenReturn(
                new ArticleUserResponse(1, 10, 1, 1, List.of(new ArticleUser(1, AUTHOR, about))));
    }

    private void givenArticles(ArticleResponse firstPage) {
        givenPage(1, firstPage);
    }

    private void givenPage(int number, ArticleResponse response) {
        when(articleApiClient.getArticles(AUTHOR, number)).thenReturn(response);
    }

    private static ArticleResponse page(int page, int totalPages, Article... articles) {
        return new ArticleResponse(page, 10, articles.length, totalPages, Arrays.asList(articles));
    }

    private static Article article(String title, String storyTitle) {
        return new Article(title, AUTHOR, storyTitle);
    }
}
