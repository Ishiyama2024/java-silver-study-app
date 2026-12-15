package com.example.silversupport.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.silversupport.entity.StudyLog;

@ExtendWith(MockitoExtension.class)
class StudyServiceTest {

    @InjectMocks
    private StudyService studyService;

    private StudyLog createLog(boolean isCorrect, boolean isUnconfident) {
        StudyLog log = new StudyLog();
        log.setCorrect(isCorrect);
        log.setUnconfident(isUnconfident);
        return log;
    }

    @Test
    @DisplayName("REQ-09境界値：正答率60%ちょうど（3/5問正解）かつ自信ありの場合は苦手問題にならない")
    void isWeakQuestion_boundary60Percent_false() {
        List<StudyLog> logsDesc = List.of(
                createLog(true, false),
                createLog(true, false),
                createLog(true, false),
                createLog(false, false),
                createLog(false, false)
        );
        assertFalse(studyService.isWeakQuestion(logsDesc));
    }

    @Test
    @DisplayName("REQ-09：正答率60%未満（2/5問正解）の場合は苦手問題と判定される")
    void isWeakQuestion_below60Percent_true() {
        List<StudyLog> logsDesc = List.of(
                createLog(true, false),
                createLog(true, false),
                createLog(false, false),
                createLog(false, false),
                createLog(false, false)
        );
        assertTrue(studyService.isWeakQuestion(logsDesc));
    }

    @Test
    @DisplayName("REQ-09：正答率100%でも最新履歴（先頭要素）が「自信なし」なら苦手問題と判定される")
    void isWeakQuestion_latestUnconfident_true() {
        List<StudyLog> logsDesc = List.of(
                createLog(true, true),  // 最新履歴：正解だが自信なし
                createLog(true, false)
        );
        assertTrue(studyService.isWeakQuestion(logsDesc));
    }
}
