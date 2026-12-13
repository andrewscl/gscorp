// charts/site-coverage/site-bar-chart.ts
import type { EChartsType } from 'echarts/core';
import { safeSetNoData } from '../../utils/chart-uiutils';
import type { ChartController } from '../../types/chart-types';
import type { ProjectSiteShiftsSummaryDto } from '../../types/ProjectSiteShiftsSummaryDto';

export type SiteBarChartConfig<T> = {
    logName: string;
    emptyMessage: string;
    buildOption: (data: T[]) => any;
};

export function createSiteBarChart<T = ProjectSiteShiftsSummaryDto>(config: SiteBarChartConfig<T>) {
    return async function init(
        selector: string,
        options: { mkChart: (el: HTMLElement) => EChartsType | null }
    ): Promise<ChartController<T[]> | null> {

        const container = document.querySelector<HTMLElement>(selector);
        if (!container) return null;

        const chart = options.mkChart(container);
        if (!chart) return null;

        chart.showLoading({ text: 'Cargando datos...' });

        const render = (data?: T[]) => {
            try {
                container.querySelector('.chart-placeholder')?.remove();
                chart.hideLoading();
                if (!data?.length) {
                    safeSetNoData(chart, container, config.emptyMessage);
                    return;
                }
                chart.setOption(config.buildOption(data), true);
            } catch (error) {
                chart.hideLoading();
                console.error(`[${config.logName}] Error renderizando ${selector}:`, error);
            }
        };

        return {
            render,
            chart,
            container,
            destroy: () => chart.dispose(),
            resize: () => chart.resize(),
        };
    };
}