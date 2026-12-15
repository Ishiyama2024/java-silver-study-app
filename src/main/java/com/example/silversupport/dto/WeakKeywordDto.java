package com.example.silversupport.dto;

import com.example.silversupport.entity.Term;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class WeakKeywordDto {

    private int rank;
    private Term term;
    private long missCount;
}
