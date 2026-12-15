package com.example.silversupport.dto;

import com.example.silversupport.enums.QuestionCategory;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class CategoryStatDto {

    private QuestionCategory category;
    private long totalAttempts;
    private long correctCount;
    private double accuracyRate;

    public String getFormattedRate() {
        return String.format("%.1f", accuracyRate);
    }

    public int getProgressPercent() {
        return (int) Math.round(accuracyRate);
    }
}
