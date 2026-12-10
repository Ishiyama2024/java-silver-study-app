package com.example.silversupport.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.silversupport.entity.Choice;
import com.example.silversupport.entity.Question;
import com.example.silversupport.entity.Term;
import com.example.silversupport.enums.QuestionCategory;
import com.example.silversupport.exception.CsvImportException;
import com.example.silversupport.repository.QuestionRepository;
import com.example.silversupport.repository.TermRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class CsvImportService {

    private final QuestionRepository questionRepository;
    private final TermRepository termRepository;

    /**
     * 問題CSVを一括取込（UPSERT）する。異常データ検知時は全件ロールバックする。
     */
    @Transactional(rollbackFor = Exception.class)
    public int importQuestions(InputStream inputStream, String sourceName) {
        List<String> lines = readAllLines(inputStream, sourceName);
        int count = 0;

        for (int i = 1; i < lines.size(); i++) { // 0行目はヘッダーのためスキップ
            int lineNum = i + 1;
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }

            List<String> cols = parseCsvLine(line);
            if (cols.size() < 9) {
                throw new CsvImportException(
                        String.format("[%s %d行目] カラム数が不足しています（必要: 9列, 実際: %d列）", sourceName, lineNum, cols.size()));
            }

            String questionCode = cols.get(0).trim();
            String categoryStr = cols.get(1).trim();
            String questionText = unescapeNewline(cols.get(2).trim());
            String codeSnippet = unescapeNewline(cols.get(3).trim());
            String explanation = unescapeNewline(cols.get(4).trim());
            String isMockStr = cols.get(5).trim();
            String isMultiStr = cols.get(6).trim();
            String choicesPipe = cols.get(7).trim();
            String correctIndicesPipe = cols.get(8).trim();

            if (questionCode.isEmpty() || questionText.isEmpty() || explanation.isEmpty()) {
                throw new CsvImportException(
                        String.format("[%s %d行目] 必須項目（question_code / question_text / explanation）が空です", sourceName, lineNum));
            }

            QuestionCategory category;
            try {
                category = QuestionCategory.valueOf(categoryStr);
            } catch (IllegalArgumentException e) {
                throw new CsvImportException(
                        String.format("[%s %d行目] 不正なカテゴリ値です: %s", sourceName, lineNum, categoryStr));
            }

            boolean isMockExam = parseBooleanStrict(isMockStr, sourceName, lineNum, "is_mock_exam");
            boolean isMultipleChoice = parseBooleanStrict(isMultiStr, sourceName, lineNum, "is_multiple_choice");

            String[] choiceTexts = choicesPipe.split("\\|", -1);
            if (choiceTexts.length < 2) {
                throw new CsvImportException(
                        String.format("[%s %d行目] 選択肢は2つ以上必要です", sourceName, lineNum));
            }

            Set<Integer> correctIndices;
            try {
                correctIndices = Arrays.stream(correctIndicesPipe.split("\\|"))
                        .map(String::trim)
                        .map(Integer::parseInt)
                        .collect(Collectors.toSet());
            } catch (NumberFormatException e) {
                throw new CsvImportException(
                        String.format("[%s %d行目] 正解番号（correct_indices_pipe）が数値ではありません: %s", sourceName, lineNum, correctIndicesPipe));
            }

            if (correctIndices.isEmpty()) {
                throw new CsvImportException(
                        String.format("[%s %d行目] 正解番号が1つも指定されていません", sourceName, lineNum));
            }

            // 業務キー（questionCode）で既存検索し、あれば更新・なければ新規作成（UPSERT）
            Question question = questionRepository.findByQuestionCode(questionCode)
                    .orElseGet(Question::new);

            question.setQuestionCode(questionCode);
            question.setCategory(category);
            question.setQuestionText(questionText);
            question.setCodeSnippet(codeSnippet.isEmpty() ? null : codeSnippet);
            question.setExplanation(explanation);
            question.setMockExam(isMockExam);
            question.setMultipleChoice(isMultipleChoice);

            // 選択肢をクリアして再構築
            question.getChoices().clear();
            for (int cIdx = 0; cIdx < choiceTexts.length; cIdx++) {
                int displayOrder = cIdx + 1;
                Choice choice = new Choice();
                choice.setDisplayOrder(displayOrder);
                choice.setChoiceText(unescapeNewline(choiceTexts[cIdx].trim()));
                choice.setCorrect(correctIndices.contains(displayOrder));
                question.addChoice(choice);
            }

            questionRepository.save(question);
            count++;
        }
        return count;
    }

    /**
     * Java専門用語CSVを一括取込（UPSERT）する。異常データ検知時は全件ロールバックする。
     */
    @Transactional(rollbackFor = Exception.class)
    public int importTerms(InputStream inputStream, String sourceName) {
        List<String> lines = readAllLines(inputStream, sourceName);
        int count = 0;

        for (int i = 1; i < lines.size(); i++) {
            int lineNum = i + 1;
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }

            List<String> cols = parseCsvLine(line);
            if (cols.size() < 4) {
                throw new CsvImportException(
                        String.format("[%s %d行目] カラム数が不足しています（必要: 4列, 実際: %d列）", sourceName, lineNum, cols.size()));
            }

            String termName = cols.get(0).trim();
            String categoryStr = cols.get(1).trim();
            String summary = unescapeNewline(cols.get(2).trim());
            String detail = unescapeNewline(cols.get(3).trim());

            if (termName.isEmpty() || summary.isEmpty() || detail.isEmpty()) {
                throw new CsvImportException(
                        String.format("[%s %d行目] 必須項目（term_name / summary / detail）が空です", sourceName, lineNum));
            }

            QuestionCategory category;
            try {
                category = QuestionCategory.valueOf(categoryStr);
            } catch (IllegalArgumentException e) {
                throw new CsvImportException(
                        String.format("[%s %d行目] 不正なカテゴリ値です: %s", sourceName, lineNum, categoryStr));
            }

            Term term = termRepository.findByTermName(termName)
                    .orElseGet(Term::new);
            term.setTermName(termName);
            term.setCategory(category);
            term.setSummary(summary);
            term.setDetail(detail);

            termRepository.save(term);
            count++;
        }
        return count;
    }

    private List<String> readAllLines(InputStream is, String sourceName) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            return reader.lines().toList();
        } catch (IOException e) {
            throw new CsvImportException("CSVファイルの読み込みに失敗しました: " + sourceName, e);
        }
    }

    private boolean parseBooleanStrict(String val, String sourceName, int lineNum, String colName) {
        if ("true".equalsIgnoreCase(val)) {
            return true;
        }
        if ("false".equalsIgnoreCase(val)) {
            return false;
        }
        throw new CsvImportException(
                String.format("[%s %d行目] %s は true または false で指定してください: %s", sourceName, lineNum, colName, val));
    }

    private String unescapeNewline(String text) {
        return text.replace("\\n", "\n");
    }

    /**
     * ダブルクォーテーション囲み・エスケープ（""）に対応したRFC4180準拠CSV1行パーサー
     */
    private List<String> parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == ',') {
                    result.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(ch);
                }
            }
        }
        result.add(current.toString());
        return result;
    }
}
