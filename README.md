# lablaw-author-history

Lablaw Take Home Assessment

A Spring Boot REST API that returns an author's history: the author's "about" text followed by the titles of their articles, read from the [HackerRank mock API](https://jsonmock.hackerrank.com/api/article_users).

## Requirements

- JDK 21
- Internet access (the first build downloads Maven and dependencies, and the app calls the mock API)

## Run

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

The app starts on port 8080.

## API

```
GET /api/author-history?author={author}
```

```bash
curl "http://localhost:8080/api/author-history?author=epaga"
```

The response is a JSON array of strings.

| Status | Meaning |
|---|---|
| 200 | History returned (empty array if nothing is found) |
| 400 | `author` is missing or blank |
| 502 | The Article API request failed |
| 504 | The Article API request timed out |
| 500 | Unexpected error |

Errors use the Problem Details format (`application/problem+json`).

## Rules

- The "about" text comes first and is skipped if empty.
- For each article, `title` is used, or `story_title` if `title` is empty. Articles with neither are skipped.
- All pages of articles are fetched.

## Configuration

Set in `src/main/resources/application.yaml`:

| Property | Default | Description |
|---|---|---|
| `hackerrank.api.base-url` | `https://jsonmock.hackerrank.com/api` | Upstream API |
| `hackerrank.api.connection-timeout` | `3` | Seconds |
| `hackerrank.api.read-timeout` | `5` | Seconds |

## Tests

```bash
./mvnw test
```

| Test class | Covers |
|---|---|
| `AuthorHistoryServiceTest` | Business rules, with a mocked client |
| `AuthorHistoryControllerIntegrationTest` | The REST API through MockMvc, with a mocked client |
| `ArticleApiClientIntegrationTest` | HTTP behaviour against a WireMock server: success, errors, timeouts |
| `AuthorHistoryApplicationTests` | The application context starts |
