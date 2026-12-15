package com.example.silversupport.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.silversupport.dto.ExamSession;
import com.example.silversupport.entity.Choice;
import com.example.silversupport.entity.Question;
import com.example.silversupport.enums.QuestionCategory;
import com.example.silversupport.enums.StudyMode;
import com.example.silversupport.repository.QuestionRepository;
import com.example.silversupport.repository.StudyLogRepository;

@ExtendWith(MockitoExtension.class)
class ExamServiceTest {

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private StudyLogRepository studyLogRepository;

    @InjectMocks
    private ExamService examService;

    private Question createSampleQuestion(Long id, int correctOrder) {
        Question q = new Question();
        q.setId(id);
        q.setQuestionCode("Q_" + id);
        q.setCategory(QuestionCategory.BASICS);
        q.setQuestionText("問題" + id);
        q.setExplanation("解説" + id);

        Choice c1 = new Choice();
        c1.setDisplayOrder(1);
        c1.setChoiceText("選択肢1");
        c1.setCorrect(correctOrder == 1);

        Choice c2 = new Choice();
        c2.setDisplayOrder(2);
        c2.setChoiceText("選択肢2");
        c2.setCorrect(correctOrder == 2);

        q.setChoices(List.of(c1, c2));
        return q;
    }

    @Test
    @DisplayName("模試セッション生成：模試対象問題が不足する場合に通常問題から補充されること")
    void createExamSession_supplementQuestions() {
        Question q1 = createSampleQuestion(1L, 1);
        Question q2 = createSampleQuestion(2L, 2);

        when(questionRepository.findMockExamQuestionsWithChoices()).thenReturn(List.of(q1));
        when(questionRepository.findAllWithChoices()).thenReturn(List.of(q1, q2));

        ExamSession session = examService.createExamSession(StudyMode.EXAM_HALF);

        assertEquals(StudyMode.EXAM_HALF, session.getMode());
        assertEquals(2, session.getTotalCount());
        assertNotNull(session.getDeadlineAt());
    }

    @Test
    @DisplayName("一括採点・合否判定：正答率63%以上で合格、未満で不合格となり履歴保存されること")
    void gradeAndSaveExam_passAndFail() {
        Question q1 = createSampleQuestion(1L, 1);
        Question q2 = createSampleQuestion(2L, 2);
        when(questionRepository.findAllWithChoices()).thenReturn(List.of(q1, q2));

        // 2問中2問正解（100% -> 合格）
        ExamSession passSession = new ExamSession();
        passSession.setMode(StudyMode.EXAM_FULL);
        passSession.setQuestionIds(List.of(1L, 2L));
        passSession.getAnswers().put(0, List.of(1));
        passSession.getAnswers().put(1, List.of(2));
        passSession.getReviewFlags().add(0);

        examService.gradeAndSaveExam(passSession);

        assertTrue(passSession.isSubmitted());
        assertTrue(passSession.isPassed());
        assertEquals(2, passSession.getCorrectCount());
        assertEquals(100.0, passSession.getScoreRate());
        verify(studyLogRepository, times(1)).saveAll(anyList());

        // 二重採点ガードの確認（2回目は何もしない）
        examService.gradeAndSaveExam(passSession);
        verify(studyLogRepository, times(1)).saveAll(anyList());

        // 2問中1問正解（50% -> 63%未満で不合格）
        ExamSession failSession = new ExamSession();
        failSession.setMode(StudyMode.EXAM_HALF);
        failSession.setQuestionIds(List.of(1L, 2L));
        failSession.getAnswers().put(0, List.of(1));
        failSession.getAnswers().put(1, List.of(1)); // 不正解

        examService.gradeAndSaveExam(failSession);

        assertFalse(failSession.isPassed());
        assertEquals(1, failSession.getCorrectCount());
    }
}
