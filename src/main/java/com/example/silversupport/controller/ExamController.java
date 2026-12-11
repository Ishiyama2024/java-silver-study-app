package com.example.silversupport.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.silversupport.dto.ExamSession;
import com.example.silversupport.entity.Question;
import com.example.silversupport.enums.StudyMode;
import com.example.silversupport.service.ExamService;
import com.example.silversupport.service.TermAnnotationService;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/exam")
@RequiredArgsConstructor
public class ExamController {

    private final ExamService examService;
    
    private final TermAnnotationService termAnnotationService;

    private static final String SESSION_KEY = "EXAM_SESSION";

    @GetMapping("/start")
    public String startExam(@RequestParam(name = "mode", defaultValue = "EXAM_FULL") String modeStr,
                            HttpSession httpSession,
                            RedirectAttributes redirectAttributes) {
        StudyMode mode;
        try {
            mode = StudyMode.valueOf(modeStr);
        } catch (IllegalArgumentException e) {
            mode = StudyMode.EXAM_FULL;
        }

        ExamSession examSession = examService.createExamSession(mode);
        if (examSession.getTotalCount() == 0) {
            redirectAttributes.addFlashAttribute("errorMessage", "出題可能な問題が登録されていません。");
            return "redirect:/";
        }

        httpSession.setAttribute(SESSION_KEY, examSession);
        return "redirect:/exam/question";
    }

    @GetMapping("/question")
    public String showQuestion(@RequestParam(name = "index", required = false) Integer index,
                               HttpSession httpSession,
                               Model model) {
        ExamSession examSession = (ExamSession) httpSession.getAttribute(SESSION_KEY);
        if (examSession == null || examSession.getTotalCount() == 0) {
            return "redirect:/";
        }

        if (examSession.isSubmitted()) {
            return "redirect:/exam/result";
        }

        // 時間切れチェック（超過していたら強制採点へ）
        if (examSession.isTimeUp()) {
            examService.gradeAndSaveExam(examSession);
            return "redirect:/exam/result";
        }

        // ナビゲーションからの直接ジャンプ指定があればインデックス更新
        if (index != null && index >= 0 && index < examSession.getTotalCount()) {
            examSession.setCurrentIndex(index);
        }

        Question question = examService.getQuestionWithChoices(examSession.getCurrentQuestionId());

        model.addAttribute("exam", examSession);
        model.addAttribute("question", question);
        model.addAttribute("currentNumber", examSession.getCurrentIndex() + 1);
        model.addAttribute("remainingSeconds", examSession.getRemainingSeconds());

        return "exam/question";
    }

    @PostMapping("/save")
    public String saveAndMove(@RequestParam(name = "selectedOrders", required = false) List<Integer> selectedOrders,
                              @RequestParam(name = "reviewFlag", defaultValue = "false") boolean reviewFlag,
                              @RequestParam(name = "action", defaultValue = "next") String action,
                              @RequestParam(name = "targetIndex", required = false) Integer targetIndex,
                              HttpSession httpSession) {
        ExamSession examSession = (ExamSession) httpSession.getAttribute(SESSION_KEY);
        if (examSession == null) {
            return "redirect:/";
        }

        if (examSession.isSubmitted()) {
            return "redirect:/exam/result";
        }

        int currentIdx = examSession.getCurrentIndex();

        // 現在の問題の回答を保存（未選択なら空リストで上書き）
        if (selectedOrders != null && !selectedOrders.isEmpty()) {
            examSession.getAnswers().put(currentIdx, selectedOrders);
        } else {
            examSession.getAnswers().remove(currentIdx);
        }

        // 見直しフラグの更新（REQ-07）
        if (reviewFlag) {
            examSession.getReviewFlags().add(currentIdx);
        } else {
            examSession.getReviewFlags().remove(currentIdx);
        }

        // 時間切れまたは「試験を終了して採点」押下時
        if (examSession.isTimeUp() || "submit".equals(action)) {
            examService.gradeAndSaveExam(examSession);
            return "redirect:/exam/result";
        }

        // 遷移先の決定
        if ("jump".equals(action) && targetIndex != null
                && targetIndex >= 0 && targetIndex < examSession.getTotalCount()) {
            examSession.setCurrentIndex(targetIndex);
        } else if ("prev".equals(action) && currentIdx > 0) {
            examSession.setCurrentIndex(currentIdx - 1);
        } else if ("next".equals(action) && currentIdx + 1 < examSession.getTotalCount()) {
            examSession.setCurrentIndex(currentIdx + 1);
        }

        return "redirect:/exam/question";
    }

    @GetMapping("/result")
    public String showResult(HttpSession httpSession, Model model) {
        ExamSession examSession = (ExamSession) httpSession.getAttribute(SESSION_KEY);
        if (examSession == null) {
            return "redirect:/";
        }

        if (!examSession.isSubmitted()) {
            examService.gradeAndSaveExam(examSession);
        }

        model.addAttribute("exam", examSession);
        model.addAttribute("scoreRateFormatted", String.format("%.1f", examSession.getScoreRate()));

        // 結果画面の解説文を自動注釈化（テスト実行中は無効、結果画面のみ有効：REQ-12）
        java.util.Map<Long, String> annotatedExplanations = new java.util.HashMap<>();
        for (var res : examSession.getResults()) {
            annotatedExplanations.put(
                    res.getQuestion().getId(),
                    termAnnotationService.annotateText(res.getQuestion().getExplanation()));
        }
        model.addAttribute("annotatedExplanations", annotatedExplanations);
        
        return "exam/result";
    }
}
