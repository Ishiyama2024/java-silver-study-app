package com.example.silversupport.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.example.silversupport.entity.Question;
import com.example.silversupport.enums.QuestionCategory;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    Optional<Question> findByQuestionCode(String questionCode);

    @Query("SELECT DISTINCT q FROM Question q LEFT JOIN FETCH q.choices WHERE q.category = :category")
    List<Question> findByCategoryWithChoices(QuestionCategory category);

    @Query("SELECT DISTINCT q FROM Question q LEFT JOIN FETCH q.choices")
    List<Question> findAllWithChoices();

    @Query("SELECT DISTINCT q FROM Question q LEFT JOIN FETCH q.choices WHERE q.isMockExam = true")
    List<Question> findMockExamQuestionsWithChoices();
}
