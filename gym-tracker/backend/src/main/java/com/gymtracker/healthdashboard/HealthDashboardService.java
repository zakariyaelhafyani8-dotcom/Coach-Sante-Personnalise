package com.gymtracker.healthdashboard;

import com.gymtracker.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HealthDashboardService {

    private final HealthOverviewService healthOverviewService;

    public HealthDashboardService(HealthOverviewService healthOverviewService) {
        this.healthOverviewService = healthOverviewService;
    }

    @Transactional(readOnly = true)
    public HealthDashboardDto dashboard(User user, HealthPeriodResolver.HealthPeriod period, String timezone) {
        HealthOverviewDto overview = healthOverviewService.overview(user, period, timezone);
        return new HealthDashboardDto(overview.period(), overview.nutrition(), overview.workouts(), overview.bodyProgress(), overview.goals(), overview.adherence(), overview.trendsAvailable(), overview.availability());
    }
}
