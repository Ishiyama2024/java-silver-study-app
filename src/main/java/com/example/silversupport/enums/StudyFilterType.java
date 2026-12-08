package com.example.silversupport.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum StudyFilterType {
    ALL("すべての問題"),
    UNANSWERED("未解答の問題のみ"),
    WEAK_ONLY("苦手問題のみ");

    private final String displayName;
}
