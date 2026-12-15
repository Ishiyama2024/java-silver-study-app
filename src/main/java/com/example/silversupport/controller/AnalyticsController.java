package com.example.silversupport.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.example.silversupport.dto.AnalyticsDashboardDto;
import com.example.silversupport.service.AnalyticsService;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping
    public String showDashboard(Model model) {
        AnalyticsDashboardDto dashboard = analyticsService.buildDashboard();
        model.addAttribute("dashboard", dashboard);
        return "analytics/dashboard";
    }
}
