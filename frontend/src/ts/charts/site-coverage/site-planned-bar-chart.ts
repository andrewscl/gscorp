import { createSiteBarChart } from '../site-coverage/site-bar-chart';
import { createSiteBarOption, trafficLight } from '../options/site-bar-options';

export const initSitePlannedBarChart = createSiteBarChart({
  logName: 'SitePlannedChart',
  emptyMessage: 'Sin turnos por comenzar',
  buildOption: (data) => createSiteBarOption(
    data.map(s => ({
      name: s.siteName,
      done: s.plannedShifts ?? 0,
      base: s.validShifts ?? 0,
    })),
    { doneLabel: 'Planificados', restLabel: 'Por planificar', colorFor: trafficLight }
  ),
});