import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DestroyRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable, timer } from 'rxjs';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import {
  CATEGORIES, Comment, EngagementSummary, Feedback, NEXT_STATUSES, PRIORITIES, Report, STATUSES, Status,
} from '../core/models';
import { MapComponent } from '../shared/map.component';

@Component({
  selector: 'app-report-detail',
  standalone: true,
  imports: [DatePipe, FormsModule, MapComponent],
  template: `
    @if (error() || loadError(); as message) { <p class="alert" role="alert">{{ message }}</p> }
    @if (report(); as r) {
      <div class="page-head">
        <h1>{{ r.title }}</h1>
        <span class="tag" [class]="'tag s-' + r.status">{{ statuses[r.status] }}</span>
      </div>
      <div class="split">
        <section>
          <p>{{ r.description }}</p>
          <p class="muted">
            {{ r.category ? categories[r.category] : 'Classification en cours…' }}
            @if (r.priority) { · Priorité {{ priorities[r.priority].toLowerCase() }} }
            @if (r.address) { · {{ r.address }} }
          </p>

          @if (canManage && next().length) {
            <div class="row left">
              @for (s of next(); track s) {
                <button class="btn" [disabled]="busy()" (click)="move(s)">Passer à « {{ statuses[s] }} »</button>
              }
            </div>
          }

          @if (summary(); as s) {
            <h2>Votes</h2>
            <div class="votes">
              <span class="count">{{ s.votes }}</span>
              <div>
                <progress [value]="s.votes" [max]="s.priorityThreshold"></progress>
                <p class="muted">
                  {{ s.priorityBoosted ? 'La priorité a été relevée grâce aux votes.'
                                       : 'Priorité relevée à ' + s.priorityThreshold + ' votes.' }}
                </p>
              </div>
              @if (s.votedByMe) {
                <button class="btn" [disabled]="busy()" (click)="run(api.unvote(r.id))">Retirer mon vote</button>
              } @else if (!closed()) {
                <button class="btn primary" [disabled]="busy()" (click)="run(api.vote(r.id))">Voter</button>
              }
            </div>

            @if (r.status === 'RESOLVED' || s.feedbacks) {
              <h2>Satisfaction</h2>
              @if (s.averageRating !== null) {
                <p>{{ s.averageRating.toFixed(1) }} / 5 sur {{ s.feedbacks }} note(s)</p>
              }
              @if (myFeedback(); as f) {
                <p class="muted">Votre note : {{ f.rating }} / 5</p>
              } @else {
                <form class="fields" (ngSubmit)="rate()">
                  <fieldset class="stars">
                    <legend>Votre note</legend>
                    @for (n of [1, 2, 3, 4, 5]; track n) {
                      <label><input type="radio" name="rating" [value]="n" [(ngModel)]="rating" /> {{ n }}</label>
                    }
                  </fieldset>
                  <label>Un mot sur la réparation (facultatif)
                    <input name="note" [(ngModel)]="note" maxlength="2000" />
                  </label>
                  <button class="btn primary" [disabled]="!rating || busy()">Envoyer ma note</button>
                </form>
              }
            }
          }

          <h2>Commentaires ({{ comments().length }})</h2>
          <form class="row" (ngSubmit)="comment()">
            <input class="grow" name="text" [(ngModel)]="text" maxlength="2000" aria-label="Votre commentaire"
                   placeholder="Ajouter une information utile" />
            <button class="btn" [disabled]="!text.trim() || busy()">Publier</button>
          </form>
          @for (c of comments(); track c.id) {
            <article class="comment">
              <div class="row">
                <strong>{{ c.authorName || 'Citoyen' }}</strong>
                <span class="muted">{{ c.createdAt | date: 'dd/MM HH:mm' }}{{ c.updatedAt ? ' (modifié)' : '' }}</span>
              </div>
              @if (editing() === c.id) {
                <form class="row" (ngSubmit)="saveEdit(c)">
                  <input class="grow" name="edit" [(ngModel)]="draft" maxlength="2000" aria-label="Modifier" />
                  <button class="btn" [disabled]="!draft.trim() || busy()">Enregistrer</button>
                  <button type="button" class="link" (click)="editing.set(null)">Annuler</button>
                </form>
              } @else {
                <p>{{ c.content }}</p>
                @if (c.citizenId === auth.userId) {
                  <button class="link" (click)="draft = c.content; editing.set(c.id)">Modifier</button>
                }
                @if (c.citizenId === auth.userId || auth.hasRole('ADMIN')) {
                  <button class="link" [disabled]="busy()" (click)="run(api.deleteComment(c.id))">Supprimer</button>
                }
              }
            </article>
          }
        </section>

        <section>
          <app-map [points]="[{ lat: r.latitude, lng: r.longitude }]" />
          <h2>Suivi</h2>
          <ol class="timeline">
            @for (h of r.history; track $index) {
              <li><strong>{{ statuses[h.status] }}</strong>
                <span class="muted">{{ h.changedAt | date: 'dd/MM/yyyy HH:mm' }}</span></li>
            }
          </ol>
        </section>
      </div>
    }
  `,
})
export class ReportDetailComponent implements OnInit {
  id = input.required<string>();

  readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly categories = CATEGORIES;
  readonly priorities = PRIORITIES;
  readonly statuses = STATUSES;
  readonly canManage = this.auth.hasRole('AGENT', 'ADMIN');

  readonly report = signal<Report | null>(null);
  readonly summary = signal<EngagementSummary | null>(null);
  readonly comments = signal<Comment[]>([]);
  readonly feedbacks = signal<Feedback[]>([]);
  readonly editing = signal<number | null>(null);
  readonly busy = signal(false);
  readonly error = signal('');
  readonly loadError = signal('');
  readonly next = computed(() => NEXT_STATUSES[this.report()!.status]);
  readonly closed = computed(() => ['RESOLVED', 'REJECTED'].includes(this.report()?.status ?? ''));
  readonly myFeedback = computed(() => this.feedbacks().find(f => f.citizenId === this.auth.userId));

  text = '';
  draft = '';
  note = '';
  rating = 0;

  ngOnInit(): void {
    // L'IA et PriorityBoosted arrivent par RabbitMQ : relecture toutes les 4 s pour les voir s'afficher
    timer(0, 4000).pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => this.refresh());
  }

  private refresh(): void {
    const id = this.id();
    this.api.report(id).subscribe({
      next: r => { this.report.set(r); this.loadError.set(''); },
      error: e => this.loadError.set(errorMessage(e)),
    });
    this.api.summary(id).subscribe({ next: s => this.summary.set(s), error: () => this.summary.set(null) });
    this.api.comments(id).subscribe({ next: c => this.comments.set(c), error: () => this.comments.set([]) });
    this.api.feedbacks(id).subscribe({ next: f => this.feedbacks.set(f), error: () => this.feedbacks.set([]) });
  }

  /** Exécute une action, puis recharge la page ; done n'est appelé qu'en cas de succès. */
  run(action: Observable<unknown>, done: () => void = () => {}): void {
    this.busy.set(true);
    action.subscribe({
      next: () => { this.error.set(''); this.busy.set(false); done(); this.refresh(); },
      error: e => { this.error.set(errorMessage(e)); this.busy.set(false); },
    });
  }

  move(status: Status): void {
    this.run(this.api.changeStatus(this.id(), status));
  }

  comment(): void {
    this.run(this.api.addComment(this.id(), this.text), () => (this.text = ''));
  }

  saveEdit(c: Comment): void {
    this.run(this.api.editComment(c.id, this.draft), () => this.editing.set(null));
  }

  rate(): void {
    this.run(this.api.addFeedback(this.id(), this.rating, this.note));
  }
}
