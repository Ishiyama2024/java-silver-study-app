package com.example.silversupport.dto;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.example.silversupport.enums.StudyMode;

import lombok.Data;

@Data
public class ExamSession implements Serializable {

    private StudyMode mode;
    private List<Long> questionIds = new ArrayList<>();
    private int currentIndex = 0;

    // key: 問題インデックス(0始まり), value: 選択した選択肢番号(displayOrder)のリスト
    private Map<Integer, List<Integer>> answers = new HashMap<>();

    // 見直しフラグが立っている問題インデックスのセット
    private Set<Integer> reviewFlags = new HashSet<>();

    private LocalDateTime startedAt;
    private LocalDateTime deadlineAt;

    // 採点完了後のフラグと結果データ
    private boolean submitted = false;
    private int correctCount = 0;
    private double scoreRate = 0.0;
    private boolean passed = false;
    private List<ExamQuestionResult> results = new ArrayList<>();

    public int getTotalCount() {
        return questionIds != null ? questionIds.size() : 0;
    }

    public Long getCurrentQuestionId() {
        if (questionIds == null || currentIndex < 0 || currentIndex >= questionIds.size()) {
            return null;
        }
        return questionIds.get(currentIndex);
    }

    public List<Integer> getCurrentAnswers() {
        return answers.getOrDefault(currentIndex, Collections.emptyList());
    }

    public boolean isCurrentFlagged() {
        return reviewFlags.contains(currentIndex);
    }

    public boolean isAnswered(int index) {
        List<Integer> ans = answers.get(index);
        return ans != null && !ans.isEmpty();
    }

    public long getRemainingSeconds() {
        if (deadlineAt == null) {
            return 0;
        }
        long sec = Duration.between(LocalDateTime.now(), deadlineAt).getSeconds();
        return Math.max(0, sec);
    }

    public boolean isTimeUp() {
        return deadlineAt != null && LocalDateTime.now().isAfter(deadlineAt);
    }
}
