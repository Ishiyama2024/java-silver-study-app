package com.example.silversupport.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.silversupport.dto.AnalyticsDashboardDto;
import com.example.silversupport.entity.Question;
import com.example.silversupport.entity.StudyLog;
import com.example.silversupport.entity.Term;
import com.example.silversupport.enums.QuestionCategory;
import com.example.silversupport.repository.QuestionRepository;
import com.example.silversupport.repository.StudyLogRepository;
import com.example.silversupport.repository.TermRepository;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private StudyLogRepository studyLogRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private TermRepository termRepository;

    @Mock
    private StudyService studyService;

    @InjectMocks
    private AnalyticsService analyticsService;

    @Test
    @DisplayName("ダッシュボード集計：履歴0件の場合でも例外なく初期値0で返却されること")
    void buildDashboard_emptyLogs() {
        when(studyLogRepository.findAllWithQuestionOrderByAnsweredAtDesc()).thenReturn(Collections.emptyList());
        when(questionRepository.findAllWithChoices()).thenReturn(Collections.emptyList());

        AnalyticsDashboardDto dto = analyticsService.buildDashboard();

        assertEquals(0, dto.getTotalAttempts());
        assertEquals(0.0, dto.getOverallAccuracy());
        assertTrue(dto.getWeakQuestions().isEmpty());
        assertTrue(dto.getTopWeakKeywords().isEmpty());
        assertEquals(QuestionCategory.values().length, dto.getCategoryStats().size());
    }

    @Test
    @DisplayName("ダッシュボード集計：章別正答率・苦手問題・弱点キーワードTOP5が正しく集計されること")
    void buildDashboard_withLogsAndWeakKeywords() {
        Question q1 = new Question();
        q1.setId(1L);
        q1.setCategory(QuestionCategory.BASICS);
        q1.setQuestionText("ポリモーフィズムに関する問題");
        q1.setExplanation("オーバーライドが重要です");

        StudyLog log1 = new StudyLog();
        log1.setQuestion(q1);
        log1.setCorrect(false);
        log1.setUnconfident(true);

        Term term = new Term();
        term.setTermName("ポリモーフィズム");
        term.setCategory(QuestionCategory.INHERITANCE);
        term.setSummary("多態性");

        when(studyLogRepository.findAllWithQuestionOrderByAnsweredAtDesc()).thenReturn(List.of(log1));
        when(questionRepository.findAllWithChoices()).thenReturn(List.of(q1));
        when(studyService.isWeakQuestion(List.of(log1))).thenReturn(true);
        when(termRepository.findAll()).thenReturn(List.of(term));

        AnalyticsDashboardDto dto = analyticsService.buildDashboard();

        assertEquals(1, dto.getTotalAttempts());
        assertEquals(0, dto.getTotalCorrect());
        assertEquals(1, dto.getWeakQuestionCount());
        assertEquals(1, dto.getTopWeakKeywords().size());
        assertEquals("ポリモーフィズム", dto.getTopWeakKeywords().get(0).getTerm().getTermName());
    }
}
