import { Routes } from '@angular/router';
import { ReportDetailComponent } from './pages/report-detail.component';
import { ReportFormComponent } from './pages/report-form.component';
import { ReportListComponent } from './pages/report-list.component';

export const routes: Routes = [
  { path: '', component: ReportListComponent, title: 'CityFix · Signalements' },
  { path: 'mes-signalements', component: ReportListComponent, data: { mine: true }, title: 'CityFix · Mes signalements' },
  { path: 'nouveau', component: ReportFormComponent, title: 'CityFix · Signaler' },
  { path: 'signalements/:id', component: ReportDetailComponent, title: 'CityFix · Détail' },
  { path: '**', redirectTo: '' },
];
