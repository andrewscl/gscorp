// charts/shifts/shifts-planned-donut.ts
import { createSummaryDonut } from './summary-donut';
import { planningCounts } from './planning-counts';

export const initShiftsPlannedDonut = createSummaryDonut({
  wrapperSelector: '.shifts-planned-donut-wrapper',
  emptyMessage: 'Sin turnos por comenzar',
  noBaseMessage: 'Sin turnos válidos',
  doneSlice: { name: 'Planificado', color: '#10B981' },
  restSlice: { name: 'Por planificar', color: '#F59E0B' },
  totals: (list) => list.reduce(
    (acc, item) => {
      const c = planningCounts(item);
      return { done: acc.done + c.ready, base: acc.base + c.base };
    },
    { done: 0, base: 0 }
  ),
});