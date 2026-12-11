package com.example.silversupport.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.silversupport.dto.StudySession;
import com.example.silversupport.dto.StudySetupForm;
import com.example.silversupport.entity.Question;
import com.example.silversupport.enums.QuestionCategory;
import com.example.silversupport.enums.StudyFilterType;
import com.example.silversupport.service.StudyService;
import com.example.silversupport.service.TermAnnotationService;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/study")
@RequiredArgsConstructor
public class StudyController {

    private final StudyService studyService;

    private final TermAnnotationService termAnnotationService;

    private static final String SESSION_KEY = "STUDY_SESSION";
    
    @GetMapping("/setup")
    public String showSetup(Model model) {
        if (!model.containsAttribute("setupForm")) {
            model.addAttribute("setupForm", new StudySetupForm());
        }
        model.addAttribute("categories", QuestionCategory.values());
        model.addAttribute("filterTypes", StudyFilterType.values());
        return "study/setup";
    }

    @PostMapping("/start")
    public String startStudy(@ModelAttribute("setupForm") StudySetupForm setupForm,
                             HttpSession httpSession,
                             RedirectAttributes redirectAttributes) {
        List<Long> questionIds = studyService.extractQuestionIds(setupForm);
        if (questionIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "指定された条件に一致する問題がありませんでした。条件を変更して再度お試しください。");
            redirectAttributes.addFlashAttribute("setupForm", setupForm);
            return "redirect:/study/setup";
        }

        StudySession studySession = new StudySession();
        studySession.setQuestionIds(questionIds);
        httpSession.setAttribute(SESSION_KEY, studySession);

        return "redirect:/study/question";
    }

    @GetMapping("/question")
    public String showQuestion(HttpSession httpSession, Model model, RedirectAttributes redirectAttributes) {
        StudySession studySession = (StudySession) httpSession.getAttribute(SESSION_KEY);
        if (studySession == null || studySession.getCurrentQuestionId() == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "学習セッションが見つかりません。条件を設定して開始してください。");
            return "redirect:/study/setup";
        }

        Question question = studyService.getQuestionWithChoices(studySession.getCurrentQuestionId());

        model.addAttribute("sessionData", studySession);
        model.addAttribute("question", question);
        model.addAttribute("currentNumber", studySession.getCurrentIndex() + 1);
        model.addAttribute("totalCount", studySession.getTotalCount());
        
        // 解答済みの場合のみ解説文を自動注釈化（REQ-12）
        if (studySession.isAnswered()) {
            model.addAttribute("annotatedExplanation",
                    termAnnotationService.annotateText(question.getExplanation()));
        }
        return "study/question";
    }

    @PostMapping("/answer")
    public String submitAnswer(@RequestParam(name = "selectedOrders", required = false) List<Integer> selectedOrders,
                               @RequestParam(name = "unconfident", defaultValue = "false") boolean unconfident,
                               HttpSession httpSession,
                               RedirectAttributes redirectAttributes) {
        StudySession studySession = (StudySession) httpSession.getAttribute(SESSION_KEY);
        if (studySession == null || studySession.getCurrentQuestionId() == null) {
            return "redirect:/study/setup";
        }

        // 未選択送信ガード
        if (selectedOrders == null || selectedOrders.isEmpty()) {
            redirectAttributes.addFlashAttribute("validationError", "選択肢を1つ以上選んでから解答してください。");
            return "redirect:/study/question";
        }

        // 二重送信防止（既に解答済みの場合はそのまま再表示）
        if (!studySession.isAnswered()) {
            Question question = studyService.getQuestionWithChoices(studySession.getCurrentQuestionId());
            studyService.submitAnswer(studySession, question, selectedOrders, unconfident);
        }

        return "redirect:/study/question";
    }

    @PostMapping("/next")
    public String nextQuestion(HttpSession httpSession) {
        StudySession studySession = (StudySession) httpSession.getAttribute(SESSION_KEY);
        if (studySession == null) {
            return "redirect:/study/setup";
        }

        if (studySession.hasNext()) {
            studySession.moveToNext();
            return "redirect:/study/question";
        } else {
            // 全問終了時は完了画面または結果サマリー表示へ
            return "redirect:/study/complete";
        }
    }

    @GetMapping("/complete")
    public String completeStudy(HttpSession httpSession, Model model) {
        StudySession studySession = (StudySession) httpSession.getAttribute(SESSION_KEY);
        if (studySession == null) {
            return "redirect:/study/setup";
        }

        int total = studySession.getTotalCount();
        int correct = studySession.getCorrectCount();
        double rate = total > 0 ? (double) correct / total * 100.0 : 0.0;

        model.addAttribute("totalCount", total);
        model.addAttribute("correctCount", correct);
        model.addAttribute("accuracyRate", String.format("%.1f", rate));

        httpSession.removeAttribute(SESSION_KEY);
        return "study/complete";
    }
}
