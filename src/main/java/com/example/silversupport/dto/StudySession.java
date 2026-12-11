package com.example.silversupport.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import lombok.Data;

@Data
public class StudySession implements Serializable {

    private List<Long> questionIds = new ArrayList<>();
    private int currentIndex = 0;

    // 現在の問題に対する解答済み状態と結果
    private boolean answered = false;
    private boolean lastCorrect = false;
    private boolean lastUnconfident = false;
    private Set<Integer> selectedOrders = Set.of();

    // 今回のセッション通算成績
    private int correctCount = 0;

    public Long getCurrentQuestionId() {
        if (questionIds == null || currentIndex < 0 || currentIndex >= questionIds.size()) {
            return null;
        }
        return questionIds.get(currentIndex);
    }

    public int getTotalCount() {
        return questionIds != null ? questionIds.size() : 0;
    }

    public boolean hasNext() {
        return currentIndex + 1 < getTotalCount();
    }

    public void moveToNext() {
        currentIndex++;
        answered = false;
        lastCorrect = false;
        lastUnconfident = false;
        selectedOrders = Set.of();
    }
}