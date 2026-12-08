package com.example.silversupport.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.silversupport.entity.Choice;

public interface ChoiceRepository extends JpaRepository<Choice, Long> {
}
