// utils/planning-counts.ts
import type { ShiftsCountDto } from '../../types/ops-dashboard-types';

export function planningCounts(item: ShiftsCountDto) {
  const base = item.validShifts ?? 0;
  const ready = Math.min(
    (item.plannedShifts ?? 0) + (item.inProgressShifts ?? 0) + (item.completedShifts ?? 0),
    base
  );
  return { base, ready, toPlan: base - ready };
}