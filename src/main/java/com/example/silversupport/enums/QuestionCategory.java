package com.example.silversupport.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum QuestionCategory {
    BASICS(1, "Javaの基本"),
    DATA_TYPES(2, "基本データ型と文字列操作"),
    OPERATORS(3, "演算子と判定構造"),
    LOOPS(4, "制御構造（ループ）"),
    ARRAYS(5, "配列の操作"),
    INSTANCES_METHODS(6, "インスタンスとメソッド"),
    INHERITANCE(7, "クラスの継承・インタフェース"),
    FUNCTIONAL_LAMBDA(8, "関数型インタフェースとラムダ式"),
    API_COLLECTIONS(9, "APIとコレクション操作"),
    EXCEPTIONS(10, "例外処理");

    private final int chapterNo;
    private final String displayName;
}
