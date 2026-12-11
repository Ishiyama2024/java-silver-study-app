package com.example.silversupport.dto;

import com.example.silversupport.enums.QuestionCategory;
import com.example.silversupport.enums.StudyFilterType;

import lombok.Data;

@Data
public class StudySetupForm {

    // null の場合は「全ジャンル」扱い
    private QuestionCategory category;

    // 出題数（デフォルト10問）
    private int questionCount = 10;

    // 対象フィルタ（デフォルト全問）
    private StudyFilterType filterType = StudyFilterType.ALL;
}