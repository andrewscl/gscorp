import { safeSetNoData } from '../../utils/chart-uiutils';
import type { ChartController } from '../../types/chart-types';
import type { ShiftsCountDto } from '../../types/ops-dashboard-types';
import type { EChartsType } from 'echarts/core';

export type SummaryDonutConfig<T> = {
  emptyMessage: string;
  noBaseMessage: string;
  doneSlice: { name: string; color: string };
  restSlice: { name: string; color: string };
  totals: (data: T) => { done: number; base: number };
};

export function createSummaryDonut<T = ShiftsCountDto[]>(config: SummaryDonutConfig<T>) {
  return async function init(
                        selector: string,
                        options: { mkChart: (el: HTMLElement) => EChartsType | null }
  ): Promise<ChartController<T> | null> {
    const element = document.querySelector<HTMLElement>(selector);
    if (!element) return null;
    const instance = options.mkChart(element);
    if (!instance) return null;

    const container: HTMLElement = element;
    const chart: EChartsType = instance;

    function setTotals(done: number | string, base: number | string) {
      const wrapper = container.closest('.ops-summary-donut-wrapper');
      const totalNode = wrapper?.querySelector('.total-value');
      const metaNode = wrapper?.querySelector('.meta-value');
      if (totalNode) totalNode.textContent = String(done);
      if (metaNode) metaNode.textContent = String(base);
    }

    function render(dataList?: T) {
      chart.clear();
      container.querySelector('.chart-placeholder')?.remove();
      if (dataList == null || (Array.isArray(dataList) && dataList.length === 0)) {
        setTotals(0, '-');
        safeSetNoData(chart, container, config.emptyMessage);
        return;
      }
      const { done, base } = config.totals(dataList);
      if (!Number.isFinite(done) || !Number.isFinite(base)
          || done < 0 || base < 0 || done > base) {
        console.error('Datos inválidos', dataList);
        setTotals(0, '-');
        safeSetNoData(chart, container, 'Error en los datos');
        return;
      }
      if (base === 0) {
        setTotals(0, 0);
        safeSetNoData(chart, container, config.noBaseMessage);
        return;
      }
      setTotals(done, base);
      const percentage = (done / base * 100).toFixed(1);
      chart.setOption({
        tooltip: {
          trigger: 'item',
          formatter: (p: any) => `${p.marker} ${p.name}: ${p.value} / ${base} (${p.percent}%)`,
        },
        series: [{
          name: config.doneSlice.name,
          type: 'pie',
          radius: ['62%', '82%'],
          label: { show: true, position: 'center', formatter: `${percentage}%`, fontSize: 20, fontWeight: 700 },
          labelLine: { show: false },
          data: [
            { value: done, name: config.doneSlice.name, itemStyle: { color: config.doneSlice.color } },
            { value: base - done, name: config.restSlice.name, itemStyle: { color: config.restSlice.color } },
          ]
        }]
      });
    }

    return {
      render,
      destroy() {
        chart.dispose();
        container.querySelector('.chart-placeholder')?.remove();
      },
      resize: () => chart.resize(),
      chart,
      container
    };
  };
}

