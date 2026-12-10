package com.example.silversupport.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.example.silversupport.entity.StudyLog;
import com.example.silversupport.repository.QuestionRepository;
import com.example.silversupport.repository.StudyLogRepository;
import com.example.silversupport.repository.TermRepository;

import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final QuestionRepository questionRepository;
    private final TermRepository termRepository;
    private final StudyLogRepository studyLogRepository;

    @GetMapping("/")
    public String index(Model model) {
        long totalQuestions = questionRepository.count();
        long totalTerms = termRepository.count();
        List<StudyLog> allLogs = studyLogRepository.findAll();

        long totalAttempts = allLogs.size();
        long correctCount = allLogs.stream().filter(StudyLog::isCorrect).count();
        double accuracyRate = totalAttempts > 0 ? (double) correctCount / totalAttempts * 100.0 : 0.0;

        model.addAttribute("totalQuestions", totalQuestions);
        model.addAttribute("totalTerms", totalTerms);
        model.addAttribute("totalAttempts", totalAttempts);
        model.addAttribute("accuracyRate", String.format("%.1f", accuracyRate));

        return "index";
    }
}
