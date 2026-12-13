import { createHourlyDonutGrid } from '../factories/hourly-donut-grid';
import { PatrolPlannedCountDto } from '../../types/operations/patrols/patrol-planned-count-dto';

export const initPatrolsIngressDonut = createHourlyDonutGrid<PatrolPlannedCountDto>({
    templateId: 'shifts-patrols-ingress-donut-card',
    emptyMessage: 'Sin rondas programadas',
    emptyTooltip: 'No hay rondas programadas',
    toView: (item) => {
        const due = item.dueRounds, done = Math.min(item.completedRounds, due);
        const pct = due === 0 ? 0 : Math.round((done * 1000) / due) / 10;
        return {
            valueText: String(done), metaText: String(due), centerLabel: `${pct}%`,
            slices: [{ name: 'Realizadas', value: done, color: '#10B981' },
                     { name: 'No realizadas', value: due - done, color: '#F59E0B' }],
            tooltip: (name) => name === 'Realizadas'
                ? `Realizadas: ${done} / ${due} (${pct}%)`
                : `No realizadas: ${due - done} / ${due} (${(100 - pct).toFixed(1)}%)`,
        };
    },
});