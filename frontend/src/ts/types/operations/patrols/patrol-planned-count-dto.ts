export interface PatrolPlannedCountDto {
    startTs: string;
    dueRounds: number;
    completedRounds: number;
    inProgressRounds: number;
    missedRounds: number;
}