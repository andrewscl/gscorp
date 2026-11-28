export type SiteBarLink = { label: string; url: string };

export type SiteBarRow = { 
  name: string;
  done: number;
  base: number;
  links?: SiteBarLink[];
}

export type SiteBarStyle = {
  doneLabel: string;                      // 'Cubiertos' | 'Planificados'
  restLabel: string;                      // 'Sin cubrir' | 'Por planificar'
  colorFor: (pct: number) => string;
};

export const trafficLight = (pct: number) =>
  pct < 50 ? '#EF4444' : pct < 80 ? '#F59E0B' : '#10B981';

const esc = (s: string) => s.replace(/[&<>"']/g,
  c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]!));

export function createSiteBarOption(rows: SiteBarRow[], style: SiteBarStyle): any {
  const pct = (r: SiteBarRow) => (r.base === 0 ? 0 : (r.done / r.base) * 100);
  const sorted = [...rows].sort((a, b) => pct(b) - pct(a) || b.base - a.base);

  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      enterable: true,
      hideDelay: 400,
      position: (pt: number[]) => [pt[0] + 8, pt[1] - 12],
      appendToBody: true,
      confine: true,
      extraCssText: 'z-index: 99999; box-shadow: 0 8px 18px rgba(0,0,0,0.12); border-radius: 8px;',
        formatter: (params: any) => {
          const p = Array.isArray(params) ? params[0] : params;
          const r = sorted[p.dataIndex];
          if (!r) return '';
          const links = (r.links ?? [])
            .map(l => `<button type="button" data-path="${esc(l.url)}" `
                    + `style="all:unset; color:#2563EB; cursor:pointer">${esc(l.label)} →</button>`)
            .join(' &nbsp;·&nbsp; ');
          return `
            <div style="font-weight: 600; color: #1E293B; margin-bottom: 4px;">${esc(r.name)}</div>
            <div style="color: #475569; font-size: 13px;">
              ${style.doneLabel}: <b style="color: #0F172A;">${r.done}</b><br/>
              ${style.restLabel}: <b style="color: #0F172A;">${r.base - r.done}</b><br/>
              Total válidos: <b style="color: #0F172A;">${r.base}</b> (${pct(r).toFixed(1)}%)
            </div>
            ${links ? `<div style="margin-top: 8px; font-size: 12px;">${links}</div>` : ''}`;
        }
    },
    grid: { left: '3%', right: 110, bottom: '4%', top: '4%', containLabel: true },
    xAxis: {
      type: 'value',
      max: 100,
      axisLabel: { formatter: '{value}%', color: '#64748B' },
      splitLine: { lineStyle: { type: 'dashed', color: '#F1F5F9' } }
    },
    yAxis: {
      type: 'category',
      inverse: true,                      // la primera fila queda arriba
      data: sorted.map(r => r.name),
      axisTick: { show: false },
      axisLine: { lineStyle: { color: '#CBD5E1' } },
      axisLabel: { color: '#334155', fontWeight: '500' }
    },
    series: [{
      type: 'bar',
      barWidth: '50%',
      data: sorted.map(r => ({
        value: pct(r),
        itemStyle: { color: style.colorFor(pct(r)), borderRadius: [0, 6, 6, 0] }
      })),
      label: {
        show: true,
        position: 'right',
        fontWeight: 'bold',
        color: '#475569',
        formatter: (p: any) => {
          const r = sorted[p.dataIndex];
          return !r || r.base === 0 ? 'sin turnos' : `${r.done} / ${r.base} · ${pct(r).toFixed(1)}%`;
        }
      }
    }]
  };
}