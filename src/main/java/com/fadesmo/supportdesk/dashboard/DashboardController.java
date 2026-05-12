package com.fadesmo.supportdesk.dashboard;

import com.fadesmo.supportdesk.security.CurrentUser;
import com.fadesmo.supportdesk.user.User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/metrics")
    public DashboardMetricsResponse metrics(@CurrentUser User currentUser) {
        return dashboardService.metrics(currentUser);
    }
}
