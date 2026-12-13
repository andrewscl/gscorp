import { createSummaryDonut } from '../factories/summary-donut';
import type { PatrolPlannedCountDto } from '../../types/operations/patrols/patrol-planned-count-dto';

export const initPatrolsComplianceDonut = createSummaryDonut<PatrolPlannedCountDto[]>({
  emptyMessage: 'Sin datos de rondas',
  noBaseMessage: 'Sin datos de rondas',
  doneSlice: { name: 'Realizados', color: '#10B981' },
  restSlice: { name: 'Por realizar', color: '#E5E7EB' },
  totals: (list) => ({
    done: list.reduce((s, i) => s + (i.completedRounds ?? 0), 0),
    base: list.reduce((s, i) => s + (i.dueRounds ?? 0), 0),
  }),
});
