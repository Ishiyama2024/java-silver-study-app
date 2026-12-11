package com.example.silversupport.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.silversupport.entity.Term;
import com.example.silversupport.enums.QuestionCategory;
import com.example.silversupport.service.TermAnnotationService;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/terms")
@RequiredArgsConstructor
public class TermController {

    private final TermAnnotationService termAnnotationService;

    @GetMapping
    public String listTerms(@RequestParam(name = "category", required = false) QuestionCategory category,
                            @RequestParam(name = "keyword", required = false) String keyword,
                            Model model) {
        List<Term> terms = termAnnotationService.searchTerms(category, keyword);

        model.addAttribute("terms", terms);
        model.addAttribute("categories", QuestionCategory.values());
        model.addAttribute("selectedCategory", category);
        model.addAttribute("keyword", keyword != null ? keyword : "");

        return "terms/list";
    }
}
