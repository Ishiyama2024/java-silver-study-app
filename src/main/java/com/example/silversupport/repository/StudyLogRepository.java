package com.example.silversupport.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.example.silversupport.entity.StudyLog;

public interface StudyLogRepository extends JpaRepository<StudyLog, Long> {

    @Query("SELECT sl FROM StudyLog sl JOIN FETCH sl.question ORDER BY sl.answeredAt DESC")
    List<StudyLog> findAllWithQuestionOrderByAnsweredAtDesc();
}
