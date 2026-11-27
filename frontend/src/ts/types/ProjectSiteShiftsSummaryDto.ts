export interface ProjectSiteShiftsSummaryDto {
    projectExternalId: string;
    projectName: string;
    siteExternalId: string;
    siteName: string;
    shifts: number;
    validShifts: number;
    coveredShifts: number;
    uncoveredShifts: number;
    coveredPercentage: number;
    uncoveredPercentage: number;
    plannedShifts: number;
    inProgressShifts: number;
    completedShifts: number;
    cancelledShifts: number;
}
