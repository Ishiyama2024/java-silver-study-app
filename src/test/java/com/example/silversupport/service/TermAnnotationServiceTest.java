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
}
