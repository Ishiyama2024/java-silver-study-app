package com.example.silversupport.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AnalyticsDashboardDto {

    private long totalAttempts;
    private long totalCorrect;
    private double overallAccuracy;
    private long weakQuestionCount;
    private List<CategoryStatDto> categoryStats;
    private List<WeakQuestionDto> weakQuestions;
    private List<WeakKeywordDto> topWeakKeywords;

    public String getFormattedOverallAccuracy() {
        return String.format("%.1f", overallAccuracy);
    }
}
