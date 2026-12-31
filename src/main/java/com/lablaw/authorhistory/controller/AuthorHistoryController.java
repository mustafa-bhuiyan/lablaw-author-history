package com.lablaw.authorhistory.controller;

import com.lablaw.authorhistory.service.AuthorHistoryService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RequestMapping("/api")
@RestController
public class AuthorHistoryController {
    private final AuthorHistoryService authorHistoryService;

    public AuthorHistoryController(AuthorHistoryService authorHistoryService) {
        this.authorHistoryService = authorHistoryService;
    }

    @GetMapping("/author-history")
    public List<String> getAuthorHistory(@RequestParam("author") @NotBlank String author) {
        return authorHistoryService.getAuthorHistory(author);
    }
}
