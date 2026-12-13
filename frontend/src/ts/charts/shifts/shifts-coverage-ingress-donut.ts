import { createHourlyDonutGrid } from '../factories/hourly-donut-grid';

export const initShiftCoverageIngressDonuts = createHourlyDonutGrid({
    templateId: 'shifts-coverage-ingress-donut-card',
    emptyMessage: 'Sin turnos disponibles',
    emptyTooltip: 'Sin turnos válidos',
    toView: (item) => {
        const base = item.validShifts ?? 0; // excluye cancelados
        // "listo" = planificado, o ya iniciado por marcación anticipada
        const ready = Math.min(
            (item.inProgressShifts ?? 0) + (item.completedShifts ?? 0),
            base
        );
        const toCover = base - ready;
        const readyPct = base === 0 ? 0 : Math.round((ready / base) * 100);
        const toCoverPct = base === 0 ? 0 : 100 - readyPct;

        return {
            valueText: String(ready),
            metaText: String(base),
            centerLabel: `${readyPct}%`,
            slices: [
                { name: 'Cubierto', value: ready, color: '#10B981' },
                { name: 'Por cubrir', value: toCover, color: '#F59E0B' },
            ],
            tooltip: (name) => name === 'Cubierto'
                ? `Cubiertos: ${ready} / ${base} (${readyPct}%)`
                : `Por cubrir: ${toCover} / ${base} (${toCoverPct}%)`,
        };
    },
});