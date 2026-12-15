package com.example.silversupport.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.silversupport.entity.Term;
import com.example.silversupport.enums.QuestionCategory;
import com.example.silversupport.repository.TermRepository;

@ExtendWith(MockitoExtension.class)
class TermAnnotationServiceTest {

    @Mock
    private TermRepository termRepository;

    @InjectMocks
    private TermAnnotationService termAnnotationService;

    @Test
    @DisplayName("REQ-12：ジェネリクス記号(<T>)がHTMLタグ崩れせずエスケープされ、長い用語名が優先置換されること")
    void annotateText_safeEscapeAndLongestMatch() {
        Term t1 = new Term();
        t1.setTermName("インタフェース");
        t1.setCategory(QuestionCategory.INHERITANCE);
        t1.setSummary("抽象メソッド等を定義する型");
        t1.setDetail("詳細1");

        Term t2 = new Term();
        t2.setTermName("関数型インタフェース");
        t2.setCategory(QuestionCategory.FUNCTIONAL_LAMBDA);
        t2.setSummary("抽象メソッドを1つだけ持つインタフェース");
        t2.setDetail("詳細2");

        when(termRepository.findAll()).thenReturn(List.of(t1, t2));

        String raw = "Predicate<T>は関数型インタフェースです。<script>alert(1)</script>";
        String result = termAnnotationService.annotateText(raw);

        // <T> や <script> がエスケープされていること
        assertTrue(result.contains("Predicate&lt;T&gt;"));
        assertFalse(result.contains("<script>"));
        // 長い方の「関数型インタフェース」が正しくspan化されていること
        assertTrue(result.contains("data-term-name=\"関数型インタフェース\""));
    }

    @Test
    @DisplayName("REQ-12：nullまたは空文字が渡された場合は空文字を返すこと")
    void annotateText_nullOrEmpty() {
        assertEquals("", termAnnotationService.annotateText(null));
        assertEquals("", termAnnotationService.annotateText(""));
    }

    @Test
    @DisplayName("REQ-13：用語集検索の4パターン分岐（カテゴリ＆キーワード／カテゴリのみ／キーワードのみ／全件）")
    void searchTerms_allBranches() {
        Term t = new Term();
        t.setTermName("StringBuilder");
        t.setCategory(QuestionCategory.BASICS);
        t.setSummary("可変文字列");
        t.setDetail("文字列結合に使用する");

        when(termRepository.findByCategoryOrderByTermNameAsc(QuestionCategory.BASICS))
                .thenReturn(List.of(t));
        when(termRepository.findByTermNameContainingIgnoreCaseOrDetailContainingIgnoreCaseOrderByTermNameAsc("String", "String"))
                .thenReturn(List.of(t));

        // 1. カテゴリ ＋ キーワード両方指定
        assertEquals(1, termAnnotationService.searchTerms(QuestionCategory.BASICS, "String").size());
        // 2. カテゴリのみ指定（キーワード空文字）
        assertEquals(1, termAnnotationService.searchTerms(QuestionCategory.BASICS, "").size());
        // 3. キーワードのみ指定（カテゴリnull）
        assertEquals(1, termAnnotationService.searchTerms(null, "String").size());
        // 4. 条件なし全件取得
        assertEquals(0, termAnnotationService.searchTerms(null, null).size());
    }
}
