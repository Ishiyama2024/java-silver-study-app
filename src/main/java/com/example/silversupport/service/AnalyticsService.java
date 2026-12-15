package com.example.silversupport.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.silversupport.dto.AnalyticsDashboardDto;
import com.example.silversupport.dto.CategoryStatDto;
import com.example.silversupport.dto.WeakKeywordDto;
import com.example.silversupport.dto.WeakQuestionDto;
import com.example.silversupport.entity.Question;
import com.example.silversupport.entity.StudyLog;
import com.example.silversupport.entity.Term;
import com.example.silversupport.enums.QuestionCategory;
import com.example.silversupport.repository.QuestionRepository;
import com.example.silversupport.repository.StudyLogRepository;
import com.example.silversupport.repository.TermRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final StudyLogRepository studyLogRepository;
    private final QuestionRepository questionRepository;
    private final TermRepository termRepository;
    private final StudyService studyService;

    @Transactional(readOnly = true)
    public AnalyticsDashboardDto buildDashboard() {
        // 最新の解答履歴から降順で全件取得
        List<StudyLog> allLogs = studyLogRepository.findAllWithQuestionOrderByAnsweredAtDesc();

        long totalAttempts = allLogs.size();
        long totalCorrect = allLogs.stream().filter(StudyLog::isCorrect).count();
        double overallAccuracy = totalAttempts > 0 ? (double) totalCorrect / totalAttempts * 100.0 : 0.0;

        // 1. ジャンル別習熟度（第1章〜第10章の定義順で集計）
        Map<QuestionCategory, List<StudyLog>> logsByCategory = allLogs.stream()
                .collect(Collectors.groupingBy(sl -> sl.getQuestion().getCategory()));

        List<CategoryStatDto> categoryStats = new ArrayList<>();
        for (QuestionCategory cat : QuestionCategory.values()) {
            List<StudyLog> catLogs = logsByCategory.getOrDefault(cat, Collections.emptyList());
            long attempts = catLogs.size();
            long correct = catLogs.stream().filter(StudyLog::isCorrect).count();
            double rate = attempts > 0 ? (double) correct / attempts * 100.0 : 0.0;
            categoryStats.add(new CategoryStatDto(cat, attempts, correct, rate));
        }

        // 2. 苦手問題一覧の抽出（REQ-09: 正答率60%未満 OR 最新履歴の isUnconfident == true）
        Map<Long, List<StudyLog>> logsByQuestionId = allLogs.stream()
                .collect(Collectors.groupingBy(sl -> sl.getQuestion().getId()));

        List<Question> allQuestions = questionRepository.findAllWithChoices();
        List<WeakQuestionDto> weakQuestions = new ArrayList<>();

        for (Question q : allQuestions) {
            List<StudyLog> qLogs = logsByQuestionId.get(q.getId());
            if (studyService.isWeakQuestion(qLogs)) {
                long attempts = qLogs.size();
                long correct = qLogs.stream().filter(StudyLog::isCorrect).count();
                double rate = (double) correct / attempts * 100.0;
                boolean latestUnconfident = qLogs.get(0).isUnconfident();
                weakQuestions.add(new WeakQuestionDto(q, attempts, correct, rate, latestUnconfident));
            }
        }
        // 正答率が低い順にソート
        weakQuestions.sort(Comparator.comparingDouble(WeakQuestionDto::getAccuracyRate));

        // 3. 弱点キーワードTOP5（不正解または「自信なし」履歴に紐づく問題・解説内の登録用語出現頻度を集計）
        List<WeakKeywordDto> topWeakKeywords = calculateTopWeakKeywords(allLogs);

        return new AnalyticsDashboardDto(
                totalAttempts,
                totalCorrect,
                overallAccuracy,
                weakQuestions.size(),
                categoryStats,
                weakQuestions,
                topWeakKeywords
        );
    }

    private List<WeakKeywordDto> calculateTopWeakKeywords(List<StudyLog> allLogs) {
        List<StudyLog> weakLogs = allLogs.stream()
                .filter(sl -> !sl.isCorrect() || sl.isUnconfident())
                .toList();

        if (weakLogs.isEmpty()) {
            return Collections.emptyList();
        }

        List<Term> allTerms = termRepository.findAll();
        Map<Term, Long> termHitCounts = new HashMap<>();

        for (StudyLog log : weakLogs) {
            Question q = log.getQuestion();
            String combinedText = (q.getQuestionText() + "\n" + q.getExplanation()).toLowerCase();

            for (Term term : allTerms) {
                String termLower = term.getTermName().toLowerCase();
                if (!termLower.isEmpty() && combinedText.contains(termLower)) {
                    termHitCounts.merge(term, 1L, Long::sum);
                }
            }
        }

        List<Map.Entry<Term, Long>> sortedEntries = termHitCounts.entrySet().stream()
                .sorted(Map.Entry.<Term, Long>comparingByValue().reversed()
                        .thenComparing(e -> e.getKey().getTermName()))
                .limit(5)
                .toList();

        List<WeakKeywordDto> ranking = new ArrayList<>();
        int rank = 1;
        for (Map.Entry<Term, Long> entry : sortedEntries) {
            ranking.add(new WeakKeywordDto(rank++, entry.getKey(), entry.getValue()));
        }
        return ranking;
    }
}
