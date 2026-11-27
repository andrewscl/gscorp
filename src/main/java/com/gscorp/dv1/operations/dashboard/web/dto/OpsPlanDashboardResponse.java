package com.gscorp.dv1.operations.dashboard.web.dto;

import java.util.List;

import com.gscorp.dv1.operations.shifts.web.dto.statistics.ProjectSiteShiftsSummaryDto;
import com.gscorp.dv1.operations.shifts.web.dto.statistics.ShiftsCountDto;

public record OpsPlanDashboardResponse (
    List<ProjectSiteShiftsSummaryDto> projectSiteShiftsNext24Hours,
    List<ShiftsCountDto> shiftsCountNext24Hours
){}
