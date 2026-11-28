import { createSiteBarChart } from '../site-coverage/site-bar-chart';
import { createSiteBarOption, trafficLight } from '../options/site-bar-options';
import { shiftsListUrl } from '../../lib/shift-links';

export const initSitePlannedBarChart = createSiteBarChart({
  logName: 'SitePlannedChart',
  emptyMessage: 'Sin turnos por comenzar',
  buildOption: (data) => {
    const now = new Date();
    const to = new Date(now.getTime() + 24 * 3600_000);
    return createSiteBarOption(
      data.map(s => {
        const name = s.siteName;
        const done = s.plannedShifts ?? 0;
        const base = s.validShifts ?? 0;
        const toPlan = Math.max(base - done, 0);

        const links = [];
        if (done > 0) links.push({ label: 'Ver planificados',
              url: shiftsListUrl({ from: now, to, siteExternalId: s.siteExternalId, status: 'PLANNED' })
        });
        if (toPlan > 0) links.push({ label: 'Ver por planificar',
              url: shiftsListUrl({ from: now, to, siteExternalId: s.siteExternalId, status: 'UNPLANNED' })
        });
        return { name, done, base, links };
      }),
      { doneLabel: 'Planificados', restLabel: 'Por planificar', colorFor: trafficLight }
    );
  },
});
