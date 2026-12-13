import type { EChartsType } from 'echarts/core';
import { safeSetNoData } from '../../utils/chart-uiutils';
import type { ChartController } from '../../types/chart-types';
import type { ShiftsCountDto } from '../../types/ops-dashboard-types';

export type DonutSlide = { name: string; value: number ; color: string };

export type DonutView = {
    valueText: string;
    metaText: string;
    centerLabel: string;
    slices: DonutSlide[];
    tooltip: (sliceName: string) => string;
};

export type HourlyDonutConfig <T extends { startTs: string } >= {
    templateId: string;
    emptyMessage: string;
    emptyTooltip: string;
    toView: (item: T) => DonutView;
};

function formatHour(ts: string): string {
  const d = new Date(ts);
  return isNaN(d.getTime())
    ? ts
    : d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', hour12: false });
}

const MONTHS = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];

function formatDay(ts: string): string {
  const d = new Date(ts);
  if (isNaN(d.getTime())) return '';
  return `${String(d.getDate()).padStart(2, '0')}/${MONTHS[d.getMonth()]}`;   // 09/oct
}

export function createHourlyDonutGrid<T extends { startTs: string } = ShiftsCountDto>(config: HourlyDonutConfig<T>) {
  return async function init(
    selector: string,
    options: { mkChart: (el: HTMLElement) => EChartsType | null }
  ): Promise<ChartController<T[]> | null> {
    const found = document.querySelector(selector) as HTMLElement | null;
    if (!found) return null;
    const grid: HTMLElement = found;

    const charts: EChartsType[] = [];

    function clear() {
      charts.forEach(c => c.dispose());
      charts.length = 0;
      grid.querySelectorAll('.card[data-card="hourly-shift-node"]').forEach(c => c.remove());
    }

    function render(dataList?: T[]) {
      clear();
      if (!dataList || dataList.length === 0) {
        safeSetNoData(null, grid, config.emptyMessage);
        return;
      }
      const template = document.getElementById(config.templateId) as HTMLTemplateElement | null;
      if (!template) {
        console.error(`No se encontró el template #${config.templateId}`);
        return;
      }

      try {
        const ordered = [...dataList].sort((a, b) => Date.parse(a.startTs) - Date.parse(b.startTs));
        ordered.forEach((item) => {
          const view = config.toView(item);
          const hasData = view.slices.some(s => s.value > 0);

          const clone = template.content.cloneNode(true) as DocumentFragment;
          const donutEl = clone.querySelector('.hourly-donut') as HTMLElement | null;
          if (!donutEl) return;

          const title = clone.querySelector('.block-title');
          const value = clone.querySelector('.total-value');
          const meta = clone.querySelector('.meta-value');
          const dateNode = clone.querySelector('.block-date');
          if (title) title.textContent = `${formatHour(item.startTs)} hrs`;
          if (value) value.textContent = view.valueText;
          if (meta) meta.textContent = view.metaText;
          if (dateNode) dateNode.textContent = formatDay(item.startTs);

          grid.appendChild(clone); // donutEl sigue siendo el mismo nodo, ya dentro del DOM

          const cs = getComputedStyle(donutEl);
          if (donutEl.offsetWidth === 0 && (!cs.width || cs.width === '0px')) {
            donutEl.style.width = '100%';
            donutEl.style.height = '110px';
          }

          const chart = options.mkChart(donutEl);
          if (!chart) return;
          charts.push(chart);

          chart.setOption({
            tooltip: {
              trigger: 'item',
              appendToBody: true,
              confine: true,
              extraCssText: 'z-index: 99999; box-shadow: 0 8px 18px rgba(0,0,0,0.12);',
              position: () => {
                const r = donutEl.getBoundingClientRect();
                return [Math.round(r.left + r.width / 2), Math.round(r.top + r.height / 2) - 12];
              },
              formatter: (p: any) => {
                const d = Array.isArray(p) ? p[0] : p;
                if (!hasData) return config.emptyTooltip ?? 'Sin datos';
                return `${d.marker || ''} ${view.tooltip(d.name)}`;
              }
            },
            series: [{
              name: 'Donut',
              type: 'pie',
              radius: ['62%', '82%'],
              avoidLabelOverlap: false,
              emphasis: { scale: false },
              label: {
                show: true,
                position: 'center',
                formatter: hasData ? view.centerLabel : '—',
                fontSize: 15,
                fontWeight: 700,
                color: '#485572'
              },
              labelLine: { show: false },
              data: hasData
                ? view.slices.map(s => ({ value: s.value, name: s.name, itemStyle: { color: s.color } }))
                : [{ value: 1, name: 'Sin meta', itemStyle: { color: '#E5E7EB' } }]
            }]
          });
          try { chart.resize(); } catch (_) {}
        });

      } catch (error) {
        console.error('Error renderizando donuts por hora:', error);
        clear();
        safeSetNoData(null, grid, 'Error al cargar el gráfico');
      }
    }

    return {
      render,
      destroy: clear,
      container: grid,
      chart: null,
      resize() { charts.forEach(c => c.resize()); }
    };
  };
}

