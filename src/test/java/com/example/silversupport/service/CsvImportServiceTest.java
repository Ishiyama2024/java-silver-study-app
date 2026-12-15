package com.example.silversupport.service;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.example.silversupport.entity.Question;
import com.example.silversupport.exception.CsvImportException;
import com.example.silversupport.repository.QuestionRepository;
import com.example.silversupport.repository.StudyLogRepository;
import com.example.silversupport.repository.TermRepository;

@SpringBootTest
class CsvImportServiceTest {

    @Autowired
    private CsvImportService csvImportService;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private TermRepository termRepository;

    @Autowired
    private StudyLogRepository studyLogRepository;

    @BeforeEach
    void setUp() {
        studyLogRepository.deleteAll();
        questionRepository.deleteAll();
        termRepository.deleteAll();
    }

    @Test
    @DisplayName("正常系：問題CSVが正しく取り込まれ選択肢と正解フラグが設定されること")
    void importQuestions_success() {
        String csv = """
                question_code,category,question_text,code_snippet,explanation,is_mock_exam,is_multiple_choice,choices_pipe,correct_indices_pipe
                TEST_01,BASICS,問題文1,int a = 1;,解説文1,true,false,選択肢A|選択肢B,2
                """;
        ByteArrayInputStream is = new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8));

        int count = csvImportService.importQuestions(is, "test_questions.csv");

        assertEquals(1, count);
        List<Question> saved = questionRepository.findAllWithChoices();
        assertEquals(1, saved.size());
        assertEquals("TEST_01", saved.get(0).getQuestionCode());
        assertEquals(2, saved.get(0).getChoices().size());
        assertTrue(saved.get(0).getChoices().get(1).isCorrect());
    }

    @Test
    @DisplayName("異常系（REQ-11）：2行目でフォーマット不正が発生した場合、1行目を含め全件ロールバックされること")
    void importQuestions_rollbackOnInvalidRow() {
        String invalidCsv = """
                question_code,category,question_text,code_snippet,explanation,is_mock_exam,is_multiple_choice,choices_pipe,correct_indices_pipe
                TEST_OK,BASICS,正常な1行目,,解説1,true,false,A|B,1
                TEST_NG,INVALID_CATEGORY,不正なカテゴリの2行目,,解説2,true,false,A|B,1
                """;
        ByteArrayInputStream is = new ByteArrayInputStream(invalidCsv.getBytes(StandardCharsets.UTF_8));

        CsvImportException ex = assertThrows(CsvImportException.class,
                () -> csvImportService.importQuestions(is, "invalid.csv"));

        assertTrue(ex.getMessage().contains("3行目"));
        // トランザクションのロールバックにより1行目もDBに保存されていないことを確認
        assertEquals(0, questionRepository.count());
    }
    
    @Test
    @DisplayName("用語CSVの正常取込および不正行時のロールバック検証")
    void importTerms_successAndRollback() {
        String validTerms = """
                term_name,category,summary,detail
                ポリモーフィズム,INHERITANCE,多態性のこと,詳細説明テキスト
                """;
        int count = csvImportService.importTerms(
                new ByteArrayInputStream(validTerms.getBytes(StandardCharsets.UTF_8)), "terms.csv");
        assertEquals(1, count);

        String invalidTerms = """
                term_name,category,summary,detail
                正常用語,BASICS,要約,詳細
                不正用語,UNKNOWN_CAT,要約,詳細
                """;
        assertThrows(CsvImportException.class, () -> csvImportService.importTerms(
                new ByteArrayInputStream(invalidTerms.getBytes(StandardCharsets.UTF_8)), "invalid_terms.csv"));
        // ロールバックにより件数が1件のまま増えていないこと
        assertEquals(1, termRepository.count());
    }

}
