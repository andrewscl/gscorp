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
      data.map(s => ({
      name: s.siteName,
      done: s.plannedShifts ?? 0,
      base: s.validShifts ?? 0,
        links: [
          { label: 'Ver planificados',
            url: shiftsListUrl({ from: now, to, siteExternalId: s.siteExternalId, status: 'PLANNED' }) },
          { label: 'Ver por planificar',
            url: shiftsListUrl({ from: now, to, siteExternalId: s.siteExternalId, status: 'UNPLANNED' }) },
        ]
      })),
      { doneLabel: 'Planificados', restLabel: 'Por planificar', colorFor: trafficLight }
    );
  },
});
