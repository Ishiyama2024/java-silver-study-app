package com.example.silversupport.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.silversupport.dto.ExamQuestionResult;
import com.example.silversupport.dto.ExamSession;
import com.example.silversupport.entity.Choice;
import com.example.silversupport.entity.Question;
import com.example.silversupport.entity.StudyLog;
import com.example.silversupport.enums.StudyMode;
import com.example.silversupport.repository.QuestionRepository;
import com.example.silversupport.repository.StudyLogRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ExamService {

    private final QuestionRepository questionRepository;
    private final StudyLogRepository studyLogRepository;

    /**
     * 模試セッションを初期化する（isMockExam=true を優先し、不足分は全問題から補充）
     */
    @Transactional(readOnly = true)
    public ExamSession createExamSession(StudyMode mode) {
        if (mode == null || !mode.isExamTarget()) {
            mode = StudyMode.EXAM_FULL;
        }

        List<Question> mockQuestions = new ArrayList<>(questionRepository.findMockExamQuestionsWithChoices());
        Collections.shuffle(mockQuestions);

        List<Question> selected = new ArrayList<>(mockQuestions);

        // サンプルCSV等でもテストできるよう、目標問数に満たない場合は他の問題も補充する
        if (selected.size() < mode.getQuestionCount()) {
            Set<Long> existingIds = selected.stream().map(Question::getId).collect(Collectors.toSet());
            List<Question> others = questionRepository.findAllWithChoices().stream()
                    .filter(q -> !existingIds.contains(q.getId()))
                    .collect(Collectors.toList());
            Collections.shuffle(others);
            selected.addAll(others);
        }

        List<Long> questionIds = selected.stream()
                .limit(mode.getQuestionCount())
                .map(Question::getId)
                .collect(Collectors.toList());

        LocalDateTime now = LocalDateTime.now();
        ExamSession session = new ExamSession();
        session.setMode(mode);
        session.setQuestionIds(questionIds);
        session.setCurrentIndex(0);
        session.setStartedAt(now);
        session.setDeadlineAt(now.plusMinutes(mode.getTimeLimitMinutes()));

        return session;
    }

    @Transactional(readOnly = true)
    public Question getQuestionWithChoices(Long questionId) {
        return questionRepository.findAllWithChoices().stream()
                .filter(q -> q.getId().equals(questionId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("問題が見つかりません: ID=" + questionId));
    }

    /**
     * 一括採点・合否判定・study_logs 永続化を実行する（REQ-06, REQ-08）
     */
    @Transactional
    public void gradeAndSaveExam(ExamSession session) {
        if (session.isSubmitted()) {
            return;
        }

        Map<Long, Question> questionMap = questionRepository.findAllWithChoices().stream()
                .collect(Collectors.toMap(Question::getId, Function.identity()));

        List<ExamQuestionResult> resultList = new ArrayList<>();
        List<StudyLog> logsToSave = new ArrayList<>();
        int correctCount = 0;

        List<Long> ids = session.getQuestionIds();
        for (int i = 0; i < ids.size(); i++) {
            Question q = questionMap.get(ids.get(i));
            if (q == null) {
                continue;
            }

            Set<Integer> selectedSet = new HashSet<>(session.getAnswers().getOrDefault(i, Collections.emptyList()));
            Set<Integer> correctSet = q.getChoices().stream()
                    .filter(Choice::isCorrect)
                    .map(Choice::getDisplayOrder)
                    .collect(Collectors.toSet());

            boolean isCorrect = !selectedSet.isEmpty() && selectedSet.equals(correctSet);
            if (isCorrect) {
                correctCount++;
            }

            boolean flagged = session.getReviewFlags().contains(i);
            resultList.add(new ExamQuestionResult(i + 1, q, selectedSet, isCorrect, flagged));

            // 学習履歴の永続化（見直しフラグが立っていた問題は「自信なし」扱いとして復習対象に連携）
            StudyLog log = new StudyLog();
            log.setQuestion(q);
            log.setStudyMode(session.getMode());
            log.setCorrect(isCorrect);
            log.setUnconfident(flagged);
            logsToSave.add(log);
        }

        studyLogRepository.saveAll(logsToSave);

        int total = ids.size();
        double rate = total > 0 ? (double) correctCount / total : 0.0;
        boolean passed = rate >= StudyMode.PASSING_SCORE_RATE;

        session.setSubmitted(true);
        session.setCorrectCount(correctCount);
        session.setScoreRate(rate * 100.0);
        session.setPassed(passed);
        session.setResults(resultList);
    }
}
