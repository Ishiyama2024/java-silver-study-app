package com.example.silversupport.config;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import com.example.silversupport.service.CsvImportService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final CsvImportService csvImportService;

    private static final Path LOCAL_QUESTIONS_PATH = Paths.get("local-data", "questions.csv");
    private static final Path LOCAL_TERMS_PATH = Paths.get("local-data", "terms.csv");

    private static final String SAMPLE_QUESTIONS_CLASSPATH = "data/sample_questions.csv";
    private static final String SAMPLE_TERMS_CLASSPATH = "data/sample_terms.csv";

    @Override
    public void run(String... args) throws Exception {
        log.info("=== 初期マスタデータの自動取込を開始します ===");

        // 1. Java専門用語マスタの取込（ローカル優先 -> サンプルフォールバック）
        if (Files.exists(LOCAL_TERMS_PATH)) {
            try (InputStream is = Files.newInputStream(LOCAL_TERMS_PATH)) {
                int count = csvImportService.importTerms(is, LOCAL_TERMS_PATH.toString());
                log.info("ローカル用語データを取り込みました: {} 件 ({})", count, LOCAL_TERMS_PATH);
            }
        } else {
            ClassPathResource resource = new ClassPathResource(SAMPLE_TERMS_CLASSPATH);
            try (InputStream is = resource.getInputStream()) {
                int count = csvImportService.importTerms(is, SAMPLE_TERMS_CLASSPATH);
                log.info("公開用サンプル用語データを取り込みました: {} 件", count);
            }
        }

        // 2. 問題マスタの取込（ローカル優先 -> サンプルフォールバック）
        if (Files.exists(LOCAL_QUESTIONS_PATH)) {
            try (InputStream is = Files.newInputStream(LOCAL_QUESTIONS_PATH)) {
                int count = csvImportService.importQuestions(is, LOCAL_QUESTIONS_PATH.toString());
                log.info("ローカル問題データを取り込みました: {} 件 ({})", count, LOCAL_QUESTIONS_PATH);
            }
        } else {
            ClassPathResource resource = new ClassPathResource(SAMPLE_QUESTIONS_CLASSPATH);
            try (InputStream is = resource.getInputStream()) {
                int count = csvImportService.importQuestions(is, SAMPLE_QUESTIONS_CLASSPATH);
                log.info("公開用サンプル問題データを取り込みました: {} 件", count);
            }
        }

        log.info("=== 初期マスタデータの自動取込が完了しました ===");
    }
}
