package com.lablaw.authorhistory.service;

import com.lablaw.authorhistory.client.ArticleApiClient;
import com.lablaw.authorhistory.client.dto.Article;
import com.lablaw.authorhistory.client.dto.ArticleResponse;
import com.lablaw.authorhistory.client.dto.ArticleUser;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AuthorHistoryService {
    private final ArticleApiClient articleApiClient;

    public AuthorHistoryService(ArticleApiClient articleApiClient) {
        this.articleApiClient = articleApiClient;
    }

    public List<String> getAuthorHistory(String author) {
        List<String> authorHistory = new ArrayList<>();

        addAbout(author, authorHistory);
        addTitle(author, authorHistory);

        return authorHistory;
    }

    private void addAbout(String author, List<String> authorHistory) {
        List<ArticleUser> articleUsers = articleApiClient.getArticleUser(author).data();

        articleUsers.stream().map(ArticleUser::about)
                .filter(about -> about != null && !about.isBlank())
                .forEach(authorHistory::add);
    }

    private void addTitle(String author, List<String> authorHistory) {
        int page = 1;
        int totalPages = 1;

        do {
            ArticleResponse articleResponse = articleApiClient.getArticles(author, page);
            List<Article> articles = articleResponse.data();

            if (!articles.isEmpty()) {
                for (Article article : articles) {
                    if (article.title() != null && !article.title().isBlank()) {
                        authorHistory.add(article.title());
                    }
                    else  if (article.storyTitle() != null && !article.storyTitle().isBlank()) {
                        authorHistory.add(article.storyTitle());
                    }
                }
            }

            totalPages = articleResponse.totalPages();
            page++;
        } while (page <= totalPages);
    }
}
