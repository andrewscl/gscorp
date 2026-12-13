import { createSiteBarChart } from './../factories/site-bar-chart';
import { createSiteBarOption, trafficLight } from '../options/site-bar-options';
import { PatrolSiteCountDto } from '../../types/operations/patrols/patrol-site-count-dto';

export const initPatrolsBySiteBarChart = createSiteBarChart<PatrolSiteCountDto>({
    logName: 'PatrolsBySiteChart',
    emptyMessage: 'Sin rondas programadas',
    buildOption: (data) => createSiteBarOption(
        data.map(s => ({ name: s.siteName, done: s.completedRounds, base: s.dueRounds })),
        { doneLabel: 'Realizadas', restLabel: 'No realizadas', colorFor: trafficLight }),
});
