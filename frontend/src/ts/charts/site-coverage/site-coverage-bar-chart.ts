import { createSiteBarChart } from './../factories/site-bar-chart';
import { createSiteBarOption, trafficLight } from '../options/site-bar-options';
import type { SiteBarLink } from '../options/site-bar-options';
import { shiftsListUrl } from '../../lib/shift-links';

export const initSiteCoverageBarChart = createSiteBarChart({
  logName: 'SiteCoverageChart',
  emptyMessage: 'Sin datos de cobertura',
  buildOption: (data) => {
    const to = new Date();
    const from = new Date(to.getTime() - 24 * 3600_000);

    return createSiteBarOption(
      data.map(s => {
        const base = s.validShifts ?? 0;
        const done = s.coveredShifts ?? 0;

        const links: SiteBarLink[] = [];
        const add = (label: string, n: number, status: string) => {
          if (n > 0) links.push({
            label: `${label} (${n})`,
            url: shiftsListUrl({ from, to, siteExternalId: s.siteExternalId, status }),
          });
        };
        add('Ver en curso', s.inProgressShifts ?? 0, 'IN_PROGRESS');
        add('Ver completados', s.completedShifts ?? 0, 'COMPLETED');
        add('Ver descubiertos', s.uncoveredShifts ?? 0, 'UNCOVERED');

        return { name: s.siteName, done, base, links };
      }),
      { doneLabel: 'Cubiertos', restLabel: 'Descubiertos', colorFor: trafficLight }
    );
  },
});