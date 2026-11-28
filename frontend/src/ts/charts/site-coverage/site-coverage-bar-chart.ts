import { createSiteBarChart } from '../site-coverage/site-bar-chart';
import { createSiteBarOption, trafficLight } from '../options/site-bar-options';
import { shiftsListUrl } from '../../lib/shift-links';

export const initSiteCoverageBarChart = createSiteBarChart({
  logName: 'SiteCoverageChart',
  emptyMessage: 'Sin turnos por comenzar',
  buildOption: (data) => {
    const now = new Date();
    const to = new Date(now.getTime() - 24 * 3600_000);
    return createSiteBarOption(
      data.map(s => {
        const name = s.siteName;
        const done = (s.inProgressShifts ?? 0) + (s.completedShifts ?? 0) + (s.coveredShifts ?? 0);;
        const base = s.validShifts ?? 0;
        const toCover = Math.max(base - done, 0);

        const links = [];
        if (done > 0) links.push({ label: 'Ver cubiertos',
              url: shiftsListUrl({ from: now, to, siteExternalId: s.siteExternalId, status: 'PLANNED' })
        });
        if (toCover > 0) links.push({ label: 'Ver descubiertos',
              url: shiftsListUrl({ from: now, to, siteExternalId: s.siteExternalId, status: 'UNPLANNED' })
        });
        return { name, done, base, links };
      }),
      { doneLabel: 'Cubiertos', restLabel: 'Descubiertos', colorFor: trafficLight }
    );
  },
});
