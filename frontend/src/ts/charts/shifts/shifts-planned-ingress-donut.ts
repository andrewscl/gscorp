import { createHourlyDonutGrid } from '../factories/hourly-donut-grid';

export const initShiftsPlannedIngressDonut = createHourlyDonutGrid({
    templateId: 'shifts-planned-ingress-donut-card',
    emptyMessage: 'Sin turnos por comenzar disponibles',
    emptyTooltip: 'Sin turnos válidos',
    toView: (item) => {
        const base = item.validShifts ?? 0; // excluye cancelados
        // "listo" = planificado, o ya iniciado por marcación anticipada
        const ready = Math.min(
            (item.plannedShifts ?? 0) + (item.inProgressShifts ?? 0) + (item.completedShifts ?? 0),
            base
        );
        const toPlan = base - ready;
        const readyPct = base === 0 ? 0 : Math.round((ready / base) * 100);
        const toPlanPct = base === 0 ? 0 : 100 - readyPct;

        return {
            valueText: String(ready),
            metaText: String(base),
            centerLabel: `${readyPct}%`,
            slices: [
                { name: 'Planificado', value: ready, color: '#10B981' },
                { name: 'Por planificar', value: toPlan, color: '#F59E0B' },
            ],
            tooltip: (name) => name === 'Planificado'
                ? `Planificados: ${ready} / ${base} (${readyPct}%)`
                : `Por planificar: ${toPlan} / ${base} (${toPlanPct}%)`,
        };
    },
});