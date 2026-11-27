import { createSummaryDonut } from './summary-donut';

export const initShiftsCoverageDonut = createSummaryDonut({
  wrapperSelector: '.shifts-coverage-donut-wrapper',
  emptyMessage: 'Sin datos de cobertura',
  noBaseMessage: 'Sin turnos válidos',
  doneSlice: { name: 'Cubiertos', color: '#10B981' },
  restSlice: { name: 'Sin cubrir', color: '#E5E7EB' },
  totals: (list) => ({
    done: list.reduce((s, i) => s + (i.coveredShifts ?? 0), 0),
    base: list.reduce((s, i) => s + (i.validShifts ?? 0), 0),
  }),
});
