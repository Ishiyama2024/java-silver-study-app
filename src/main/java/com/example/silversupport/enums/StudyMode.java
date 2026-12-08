package com.example.silversupport.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum StudyMode {
    LEARNING("学習モード", 0, 0, false),
    EXAM_FULL("テストモード（本番準拠フル模試）", 80, 180, true),
    EXAM_HALF("テストモード（ハーフ模試）", 40, 90, true);

    private final String displayName;
    private final int questionCount;
    private final int timeLimitMinutes;
    private final boolean examTarget;

    public static final double PASSING_SCORE_RATE = 0.63; // 合格ライン63%
}
