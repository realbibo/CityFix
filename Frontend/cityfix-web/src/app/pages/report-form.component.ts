import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { CATEGORIES, Category, PRIORITIES, Suggestion } from '../core/models';
import { MapComponent, MapPoint } from '../shared/map.component';

@Component({
  selector: 'app-report-form',
  standalone: true,
  imports: [ReactiveFormsModule, MapComponent],
  template: `
    <h1>Signaler un problème</h1>
    <form class="split" [formGroup]="form" (ngSubmit)="submit()">
      <section class="fields">
        <label>Titre
          <input formControlName="title" maxlength="120" placeholder="Lampadaire éteint" />
        </label>
        <label>Description
          <textarea formControlName="description" rows="5" maxlength="2000"
                    placeholder="Ce qui ne va pas, depuis quand, est-ce dangereux ?"></textarea>
        </label>
        <div class="row">
          <button type="button" class="btn" (click)="suggest()"
                  [disabled]="form.controls.title.invalid || form.controls.description.invalid || suggesting()">
            {{ suggesting() ? 'Analyse…' : "Demander l'avis de l'IA" }}
          </button>
          @if (suggestion(); as s) {
            <span>{{ categories[s.category] }}, priorité {{ priorities[s.priority].toLowerCase() }}
              <span class="muted">(confiance {{ (s.confidence * 100).toFixed(0) }} %)</span></span>
          }
        </div>
        @if (aiError()) { <p class="muted" role="status">{{ aiError() }}</p> }
        <label>Catégorie
          <select formControlName="category">
            <option [ngValue]="null">Laisser l'IA choisir</option>
            @for (c of categoryKeys; track c) { <option [ngValue]="c">{{ categories[c] }}</option> }
          </select>
        </label>
        <label>Adresse (facultatif)
          <input formControlName="address" maxlength="200" />
        </label>
        @if (error()) { <p class="alert" role="alert">{{ error() }}</p> }
        <button class="btn primary" [disabled]="form.invalid || !position().length || sending()">
          {{ sending() ? 'Envoi…' : 'Envoyer le signalement' }}
        </button>
      </section>
      <section>
        <div class="row">
          <span>{{ position().length ? 'Position choisie' : 'Cliquez sur la carte pour placer le problème' }}</span>
          <button type="button" class="btn" (click)="locate()">Ma position</button>
        </div>
        <app-map [points]="position()" (picked)="position.set([$event])" />
      </section>
    </form>
  `,
})
export class ReportFormComponent {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  readonly categories = CATEGORIES;
  readonly priorities = PRIORITIES;
  readonly categoryKeys = Object.keys(CATEGORIES) as Category[];

  readonly form = inject(FormBuilder).nonNullable.group({
    title: ['', [Validators.required, Validators.pattern(/\S/)]],
    description: ['', [Validators.required, Validators.pattern(/\S/)]],
    category: [null as Category | null],
    address: [''],
  });
  readonly position = signal<MapPoint[]>([]);
  readonly suggestion = signal<Suggestion | null>(null);
  readonly suggesting = signal(false);
  readonly sending = signal(false);
  readonly error = signal('');
  readonly aiError = signal('');

  suggest(): void {
    const { title, description } = this.form.getRawValue();
    this.suggesting.set(true);
    this.aiError.set('');
    this.api.suggest(title, description).subscribe({
      next: s => {
        this.suggestion.set(s);
        this.form.controls.category.setValue(s.category);
        this.suggesting.set(false);
      },
      error: () => {
        this.suggestion.set(null);
        this.aiError.set("L'IA ne répond pas : choisissez la catégorie vous-même.");
        this.suggesting.set(false);
      },
    });
  }

  locate(): void {
    navigator.geolocation.getCurrentPosition(
      p => this.position.set([{ lat: p.coords.latitude, lng: p.coords.longitude }]),
      () => this.error.set('Position indisponible : cliquez sur la carte.'),
    );
  }

  submit(): void {
    const [point] = this.position();
    if (this.form.invalid || !point) return;
    this.sending.set(true);
    this.error.set('');
    this.api.createReport({ ...this.form.getRawValue(), latitude: point.lat, longitude: point.lng }).subscribe({
      next: r => this.router.navigate(['/signalements', r.id]),
      error: e => { this.error.set(errorMessage(e)); this.sending.set(false); },
    });
  }
}
