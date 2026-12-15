package com.example.silversupport.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.silversupport.entity.StudyLog;
import com.example.silversupport.repository.QuestionRepository;
import com.example.silversupport.repository.StudyLogRepository;

@ExtendWith(MockitoExtension.class)
class StudyServiceTest {

    // 1. DBアクセスをする脇役（Repository）は「偽物」として用意する
    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private StudyLogRepository studyLogRepository;
	
    // 2. テストしたい主役（StudyService）は「本物」を作り、上の偽物2つを自動注入する
	@InjectMocks
    private StudyService studyService;

    private StudyLog createLog(boolean isCorrect, boolean isUnconfident) {
        StudyLog log = new StudyLog();
        log.setCorrect(isCorrect);
        log.setUnconfident(isUnconfident);
        return log;
    }

    @Test
    @DisplayName("REQ-09境界値：正答率60%ちょうど（3/5問正解）かつ自信ありの場合は苦手問題にならない")
    void isWeakQuestion_boundary60Percent_false() {
        List<StudyLog> logsDesc = List.of(
                createLog(true, false),
                createLog(true, false),
                createLog(true, false),
                createLog(false, false),
                createLog(false, false)
        );
        assertFalse(studyService.isWeakQuestion(logsDesc));
    }

    @Test
    @DisplayName("REQ-09：正答率60%未満（2/5問正解）の場合は苦手問題と判定される")
    void isWeakQuestion_below60Percent_true() {
        List<StudyLog> logsDesc = List.of(
                createLog(true, false),
                createLog(true, false),
                createLog(false, false),
                createLog(false, false),
                createLog(false, false)
        );
        assertTrue(studyService.isWeakQuestion(logsDesc));
    }

    @Test
    @DisplayName("REQ-09：正答率100%でも最新履歴（先頭要素）が「自信なし」なら苦手問題と判定される")
    void isWeakQuestion_latestUnconfident_true() {
        List<StudyLog> logsDesc = List.of(
                createLog(true, true),  // 最新履歴：正解だが自信なし
                createLog(true, false)
        );
        assertTrue(studyService.isWeakQuestion(logsDesc));
    }
    
    @Test
    @DisplayName("問題抽出および解答採点・履歴保存の分岐テスト")
    void extractAndSubmitAnswer() {
        com.example.silversupport.entity.Question q = new com.example.silversupport.entity.Question();
        q.setId(10L);
        com.example.silversupport.entity.Choice c1 = new com.example.silversupport.entity.Choice();
        c1.setDisplayOrder(1);
        c1.setCorrect(true);
        q.setChoices(List.of(c1));

        org.mockito.Mockito.when(questionRepository.findByCategoryWithChoices(com.example.silversupport.enums.QuestionCategory.BASICS))
                .thenReturn(List.of(q));
        org.mockito.Mockito.when(studyLogRepository.findAllWithQuestionOrderByAnsweredAtDesc())
                .thenReturn(List.of());

        com.example.silversupport.dto.StudySetupForm form = new com.example.silversupport.dto.StudySetupForm();
        form.setCategory(com.example.silversupport.enums.QuestionCategory.BASICS);
        form.setFilterType(com.example.silversupport.enums.StudyFilterType.UNANSWERED);
        form.setQuestionCount(5);

        List<Long> ids = studyService.extractQuestionIds(form);
        assertEquals(List.of(10L), ids);

        // 解答採点（正解パターン）
        com.example.silversupport.dto.StudySession session = new com.example.silversupport.dto.StudySession();
        studyService.submitAnswer(session, q, List.of(1), true);
        assertTrue(session.isLastCorrect());
        assertTrue(session.isLastUnconfident());
        assertEquals(1, session.getCorrectCount());
    }

}
