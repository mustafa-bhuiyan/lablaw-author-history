package com.lablaw.authorhistory.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Article(String title, String author,
                      @JsonProperty("story_title") String storyTitle) {
}
