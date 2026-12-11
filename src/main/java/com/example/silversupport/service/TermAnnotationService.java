package com.example.silversupport.service;

import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import com.example.silversupport.entity.Term;
import com.example.silversupport.enums.QuestionCategory;
import com.example.silversupport.repository.TermRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TermAnnotationService {

    private final TermRepository termRepository;

    /**
     * 用語集画面用：カテゴリ絞り込み・キーワード検索
     */
    @Transactional(readOnly = true)
    public List<Term> searchTerms(QuestionCategory category, String keyword) {
        boolean hasKeyword = (keyword != null && !keyword.isBlank());
        String trimmedKeyword = hasKeyword ? keyword.trim() : null;

        if (category != null && hasKeyword) {
            String lower = trimmedKeyword.toLowerCase();
            return termRepository.findByCategoryOrderByTermNameAsc(category).stream()
                    .filter(t -> t.getTermName().toLowerCase().contains(lower)
                            || t.getDetail().toLowerCase().contains(lower)
                            || t.getSummary().toLowerCase().contains(lower))
                    .toList();
        } else if (category != null) {
            return termRepository.findByCategoryOrderByTermNameAsc(category);
        } else if (hasKeyword) {
            return termRepository
                    .findByTermNameContainingIgnoreCaseOrDetailContainingIgnoreCaseOrderByTermNameAsc(
                            trimmedKeyword, trimmedKeyword);
        } else {
            return termRepository.findAll(Sort.by(Sort.Direction.ASC, "termName"));
        }
    }

    /**
     * 解説文内の専門用語を検出し、Bootstrap Tooltip & Modal 連携用の安全なHTMLへ変換する（REQ-12）
     */
    @Transactional(readOnly = true)
    public String annotateText(String rawText) {
        if (rawText == null || rawText.isEmpty()) {
            return "";
        }

        // 1. 先に元テキストを完全にHTMLエスケープし、XSSおよび <T> 等のタグ崩れを防止
        String escapedText = HtmlUtils.htmlEscape(rawText);

        // 2. 長い用語名から順にマッチングさせる（「関数型インタフェース」より先に「インタフェース」が置換されるのを防ぐ）
        List<Term> terms = termRepository.findAll().stream()
                .sorted(Comparator.comparingInt((Term t) -> t.getTermName().length()).reversed())
                .toList();

        // プレースホルダー方式で置換（置換後のHTML属性値に別用語が再マッチする事故を防止）
        String workingText = escapedText;
        List<String> replacementTags = new java.util.ArrayList<>();

        for (Term term : terms) {
            String escapedTermName = HtmlUtils.htmlEscape(term.getTermName());
            if (escapedTermName.isEmpty()) {
                continue;
            }

            // 英単語の場合は前後が英数字でない境界のみマッチ（例: "var" が "variable" に誤爆しないようにする）
            String regex = buildSafeBoundaryRegex(escapedTermName);
            Pattern pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
            Matcher matcher = pattern.matcher(workingText);

            StringBuffer sb = new StringBuffer();
            boolean found = false;
            while (matcher.find()) {
                found = true;
                String matchedStr = matcher.group();
                String spanHtml = buildTermSpan(term, matchedStr);
                int tokenIndex = replacementTags.size();
                replacementTags.add(spanHtml);
                matcher.appendReplacement(sb, Matcher.quoteReplacement("@@TERM_TOKEN_" + tokenIndex + "@@"));
            }
            if (found) {
                matcher.appendTail(sb);
                workingText = sb.toString();
            }
        }

        // トークンを実際のHTMLスパンタグに復元
        for (int i = 0; i < replacementTags.size(); i++) {
            workingText = workingText.replace("@@TERM_TOKEN_" + i + "@@", replacementTags.get(i));
        }

        return workingText;
    }

    private String buildSafeBoundaryRegex(String escapedTermName) {
        char first = escapedTermName.charAt(0);
        char last = escapedTermName.charAt(escapedTermName.length() - 1);
        String prefix = isAsciiAlphaNum(first) ? "(?<![A-Za-z0-9_])" : "";
        String suffix = isAsciiAlphaNum(last) ? "(?![A-Za-z0-9_])" : "";
        return prefix + Pattern.quote(escapedTermName) + suffix;
    }

    private boolean isAsciiAlphaNum(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_';
    }

    private String buildTermSpan(Term term, String matchedDisplayHtml) {
        String safeSummary = HtmlUtils.htmlEscape(term.getSummary());
        String safeName = HtmlUtils.htmlEscape(term.getTermName());
        String safeCategory = HtmlUtils.htmlEscape(
                "第" + term.getCategory().getChapterNo() + "章：" + term.getCategory().getDisplayName());
        // 改行コードをデータ属性内で安全に保持するためエスケープ後に置換
        String safeDetail = HtmlUtils.htmlEscape(term.getDetail()).replace("\n", "&#10;");

        return String.format(
                "<span class=\"term-highlight\" role=\"button\" tabindex=\"0\" " +
                "data-bs-toggle=\"tooltip\" data-bs-placement=\"top\" title=\"%s\" " +
                "data-term-name=\"%s\" data-term-category=\"%s\" data-term-summary=\"%s\" data-term-detail=\"%s\">%s</span>",
                safeSummary, safeName, safeCategory, safeSummary, safeDetail, matchedDisplayHtml
        );
    }

}
