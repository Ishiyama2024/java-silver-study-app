package com.example.silversupport.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.silversupport.entity.Term;
import com.example.silversupport.enums.QuestionCategory;

public interface TermRepository extends JpaRepository<Term, Long> {

    Optional<Term> findByTermName(String termName);

    List<Term> findByCategoryOrderByTermNameAsc(QuestionCategory category);

    List<Term> findByTermNameContainingIgnoreCaseOrDetailContainingIgnoreCaseOrderByTermNameAsc(
            String termNameKeyword, String detailKeyword);
}
