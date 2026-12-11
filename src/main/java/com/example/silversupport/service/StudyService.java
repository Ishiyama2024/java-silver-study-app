package com.example.silversupport.service;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.silversupport.dto.StudySession;
import com.example.silversupport.dto.StudySetupForm;
import com.example.silversupport.entity.Choice;
import com.example.silversupport.entity.Question;
import com.example.silversupport.entity.StudyLog;
import com.example.silversupport.enums.StudyFilterType;
import com.example.silversupport.enums.StudyMode;
import com.example.silversupport.repository.QuestionRepository;
import com.example.silversupport.repository.StudyLogRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StudyService {

    private final QuestionRepository questionRepository;
    private final StudyLogRepository studyLogRepository;

    private static final double WEAK_ACCURACY_THRESHOLD = 0.60;

    /**
     * 条件に一致する問題IDリストをランダム順・指定件数で抽出する
     */
    @Transactional(readOnly = true)
    public List<Long> extractQuestionIds(StudySetupForm form) {
        List<Question> candidates = (form.getCategory() != null)
                ? questionRepository.findByCategoryWithChoices(form.getCategory())
                : questionRepository.findAllWithChoices();

        if (form.getFilterType() != StudyFilterType.ALL) {
            List<StudyLog> allLogs = studyLogRepository.findAllWithQuestionOrderByAnsweredAtDesc();
            Map<Long, List<StudyLog>> logsByQuestionId = allLogs.stream()
                    .collect(Collectors.groupingBy(sl -> sl.getQuestion().getId()));

            if (form.getFilterType() == StudyFilterType.UNANSWERED) {
                candidates = candidates.stream()
                        .filter(q -> !logsByQuestionId.containsKey(q.getId()))
                        .collect(Collectors.toList());
            } else if (form.getFilterType() == StudyFilterType.WEAK_ONLY) {
                candidates = candidates.stream()
                        .filter(q -> isWeakQuestion(logsByQuestionId.get(q.getId())))
                        .collect(Collectors.toList());
            }
        }

        Collections.shuffle(candidates);

        int limit = Math.max(1, form.getQuestionCount());
        return candidates.stream()
                .limit(limit)
                .map(Question::getId)
                .collect(Collectors.toList());
    }

    /**
     * REQ-09: 苦手問題判定（「正答率60%未満」OR「最新履歴の isUnconfident == true」）
     */
    public boolean isWeakQuestion(List<StudyLog> logsDesc) {
        if (logsDesc == null || logsDesc.isEmpty()) {
            return false;
        }
        // 降順ソート済みのため先頭が最新履歴
        boolean latestUnconfident = logsDesc.get(0).isUnconfident();
        if (latestUnconfident) {
            return true;
        }
        long correctCount = logsDesc.stream().filter(StudyLog::isCorrect).count();
        double accuracy = (double) correctCount / logsDesc.size();
        return accuracy < WEAK_ACCURACY_THRESHOLD;
    }

    /**
     * ID指定で問題と選択肢を取得
     */
    @Transactional(readOnly = true)
    public Question getQuestionWithChoices(Long questionId) {
        return questionRepository.findAllWithChoices().stream()
                .filter(q -> q.getId().equals(questionId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("問題が見つかりません: ID=" + questionId));
    }

    /**
     * 解答を採点し、study_logs に永続化してセッション状態を更新する
     */
    @Transactional
    public void submitAnswer(StudySession session, Question question, List<Integer> selectedOrdersList, boolean unconfident) {
        Set<Integer> selectedSet = (selectedOrdersList != null)
                ? new HashSet<>(selectedOrdersList)
                : Collections.emptySet();

        Set<Integer> correctSet = question.getChoices().stream()
                .filter(Choice::isCorrect)
                .map(Choice::getDisplayOrder)
                .collect(Collectors.toSet());

        boolean isCorrect = !selectedSet.isEmpty() && selectedSet.equals(correctSet);

        // 履歴の永続化（REQ-08）
        StudyLog log = new StudyLog();
        log.setQuestion(question);
        log.setStudyMode(StudyMode.LEARNING);
        log.setCorrect(isCorrect);
        log.setUnconfident(unconfident);
        studyLogRepository.save(log);

        // セッション結果更新
        session.setAnswered(true);
        session.setLastCorrect(isCorrect);
        session.setLastUnconfident(unconfident);
        session.setSelectedOrders(selectedSet);
        if (isCorrect) {
            session.setCorrectCount(session.getCorrectCount() + 1);
        }
    }
}