package com.example.silversupport.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum QuestionCategory {
    BASICS(1, "Javaの概要と簡単なJavaプログラムの作成"),
    DATA_TYPES(2, "Javaの基本データ型と文字列の操作"),
    OPERATORS_CONTROL(3, "演算子と制御構造"),
    CLASSES_INSTANCES(4, "クラスの定義とインスタンスの使用"),
    INHERITANCE(5, "継承とインタフェースの使用"),
    EXCEPTIONS(6, "例外処理"),
    MOCK_EXAM_1(7, "模擬問題①"),
    MOCK_EXAM_2(8, "模擬問題②");

    private final int chapterNo;
    private final String displayName;
}
