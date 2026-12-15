package com.example.silversupport.dto;

import com.example.silversupport.entity.Question;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class WeakQuestionDto {

    private Question question;
    private long attemptCount;
    private long correctCount;
    private double accuracyRate;
    private boolean latestUnconfident;

    public String getFormattedRate() {
        return String.format("%.1f", accuracyRate);
    }

    public String getWeakReasonLabel() {
        boolean lowAccuracy = accuracyRate < 60.0;
        if (lowAccuracy && latestUnconfident) {
            return "正答率60%未満 ＆ 前回「自信なし」";
        } else if (lowAccuracy) {
            return "正答率60%未満";
        } else {
            return "前回「自信なし」チェック";
        }
    }
}
