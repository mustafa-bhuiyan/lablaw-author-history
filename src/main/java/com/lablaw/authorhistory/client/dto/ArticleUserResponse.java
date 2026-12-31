package com.lablaw.authorhistory.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ArticleUserResponse(int page,
                                  @JsonProperty("per_page") int perPage,
                                  int total,
                                  @JsonProperty("total_pages") int totalPages,
                                  List<ArticleUser> data) {
}
