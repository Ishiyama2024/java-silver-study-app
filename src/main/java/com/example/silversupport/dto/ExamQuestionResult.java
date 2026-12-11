package com.example.silversupport.dto;

import java.io.Serializable;
import java.util.Set;

import com.example.silversupport.entity.Question;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ExamQuestionResult implements Serializable {

    private int questionNumber;
    private Question question;
    private Set<Integer> selectedOrders;
    private boolean correct;
    private boolean flagged;
}
