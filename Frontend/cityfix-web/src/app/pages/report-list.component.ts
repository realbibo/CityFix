import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, signal, effect } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { CATEGORIES, Category, FeedbackStats, PRIORITIES, Report, STATUSES, Status } from '../core/models';
import { MapComponent } from '../shared/map.component';

@Component({
  selector: 'app-report-list',
  standalone: true,
  imports: [DatePipe, FormsModule, RouterLink, MapComponent],
  template: `
    <div class="page-head">
      <div>
        <h1>{{ mine() ? 'Mes signalements' : 'Signalements de la ville' }}</h1>
        @if (stats(); as s) {
          <p class="muted">
            @if (s.count) { Satisfaction : {{ s.average!.toFixed(1) }} / 5 sur {{ s.count }} note(s) }
            @else { Aucune réparation notée pour le moment }
          </p>
        }
      </div>
      <a class="btn primary" routerLink="/nouveau">Signaler un problème</a>
    </div>

    @if (!mine()) {
      <div class="filters">
        <label>Statut
          <select [ngModel]="status()" (ngModelChange)="status.set($event)">
            <option value="">Tous</option>
            @for (s of statusKeys; track s) { <option [value]="s">{{ statuses[s] }}</option> }
          </select>
        </label>
        <label>Catégorie
          <select [ngModel]="category()" (ngModelChange)="category.set($event)">
            <option value="">Toutes</option>
            @for (c of categoryKeys; track c) { <option [value]="c">{{ categories[c] }}</option> }
          </select>
        </label>
      </div>
    }

    @if (error()) { <p class="alert" role="alert">{{ error() }}</p> }

    <div class="split">
      <section>
        @if (loading()) { <p class="muted">Chargement…</p> }
        @else if (!reports().length && !error()) {
          <div class="empty">
            <p>Aucun signalement ici.</p>
            <a routerLink="/nouveau">Créer le premier</a>
          </div>
        }
        @for (r of reports(); track r.id) {
          <a class="report" [routerLink]="['/signalements', r.id]">
            <div class="row">
              <strong>{{ r.title }}</strong>
              <span class="tag" [class]="'tag s-' + r.status">{{ statuses[r.status] }}</span>
            </div>
            <p class="muted">
              {{ r.category ? categories[r.category] : 'Classification en cours' }}
              @if (r.priority) { · Priorité {{ priorities[r.priority].toLowerCase() }} }
              · {{ r.createdAt | date: 'dd/MM/yyyy HH:mm' }}
            </p>
          </a>
        }
      </section>
      <app-map [points]="points()" (opened)="open($event)" />
    </div>
  `,
})
export class ReportListComponent {
  mine = input(false);

  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  readonly categories = CATEGORIES;
  readonly priorities = PRIORITIES;
  readonly statuses = STATUSES;
  readonly statusKeys = Object.keys(STATUSES) as Status[];
  readonly categoryKeys = Object.keys(CATEGORIES) as Category[];

  readonly status = signal<Status | ''>('');
  readonly category = signal<Category | ''>('');
  readonly reports = signal<Report[]>([]);
  readonly stats = signal<FeedbackStats | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly points = computed(() =>
    this.reports().map(r => ({ id: r.id, lat: r.latitude, lng: r.longitude, label: r.title })));

  constructor() {
    this.api.stats().subscribe({ next: s => this.stats.set(s), error: () => this.stats.set(null) });
    effect(onCleanup => {
      const request = this.mine() ? this.api.myReports() : this.api.reports(this.status(), this.category());
      const subscription = request.subscribe({
        next: list => { this.reports.set(list); this.error.set(''); this.loading.set(false); },
        error: e => { this.reports.set([]); this.error.set(errorMessage(e)); this.loading.set(false); },
      });
      onCleanup(() => subscription.unsubscribe());
    }, { allowSignalWrites: true });
  }

  open(id: string): void {
    this.router.navigate(['/signalements', id]);
  }
}
