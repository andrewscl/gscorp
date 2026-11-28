import type { ProjectSiteShiftsSummaryDto } from "./ProjectSiteShiftsSummaryDto";

export interface OperationsDashboardResponse {
    projectSiteShiftRequestsSummary: ProjectSiteShiftRequestsSummaryDto[];
    projectSiteAttendancesSummary: ProjectSiteAttendancesSummaryDto[];
    projectSiteShiftsSummary: ProjectSiteShiftsSummaryDto[];
    shiftsCountLast24Hours: ShiftsCountDto[];
}

export interface OpsCoverageDashboardResponse {
    projectSiteShiftRequestsSummary: ProjectSiteShiftRequestsSummaryDto[];
    projectSiteAttendancesSummary: ProjectSiteAttendancesSummaryDto[];
    projectSiteShiftsSummary: ProjectSiteShiftsSummaryDto[];
    shiftsCountLast24Hours: ShiftsCountDto[];
}

export interface OpsPlanDashboardResponse {
    projectSiteShiftsNext24Hours: ProjectSiteShiftsSummaryDto[];
    shiftsCountNext24Hours: ShiftsCountDto[];
}

export interface ProjectSiteShiftRequestsSummaryDto {
    projectId: number;
    projectName: string;
    siteId: number;
    siteName: string;
    totalShiftsToday: number;
}
export interface ProjectSiteAttendancesSummaryDto {
    projectId: number; 
    projectName: string;
    siteId: number;
    siteName: string;
    attendanceCount: number;
}

export interface ShiftsCountDto {
    totalShifts: number;
    unplannedShifts: number;
    plannedShifts: number;
    inProgressShifts: number;
    completedShifts: number;
    cancelledShifts: number;
    pendingShifts: number;
    coveredShifts: number;
    uncoveredShifts: number;
    validShifts: number;
    coveredPct: number;
    uncoveredPct: number;
    startTs: string;
}
