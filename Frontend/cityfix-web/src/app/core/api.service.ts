import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from '../../environments/environment';
import {
  Category, Comment, EngagementSummary, Feedback, FeedbackStats, NewReport, Report, Status, Suggestion,
} from './models';

const API = `${environment.gatewayUrl}/api`;

/** Tous les appels passent par la Gateway ; Angular ne connaît aucun port de microservice. */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  // report-service
  reports(status: Status | '', category: Category | '') {
    const params: Record<string, string> = { size: '100' };
    if (status) params['status'] = status;
    if (category) params['category'] = category;
    return this.http.get<Report[]>(`${API}/reports`, { params });
  }
  myReports() { return this.http.get<Report[]>(`${API}/reports/me`); }
  report(id: string) { return this.http.get<Report>(`${API}/reports/${id}`); }
  createReport(body: NewReport) { return this.http.post<Report>(`${API}/reports`, body); }
  changeStatus(id: string, status: Status) {
    return this.http.patch<Report>(`${API}/reports/${id}/status`, { status });
  }

  // ai-classification-service
  suggest(title: string, description: string) {
    return this.http.post<Suggestion>(`${API}/ai/classify`, { title, description });
  }

  // engagement-service
  summary(reportId: string) { return this.http.get<EngagementSummary>(`${API}/engagement/${reportId}`); }
  vote(reportId: string) { return this.http.post(`${API}/votes`, { reportId }); }
  unvote(reportId: string) { return this.http.delete(`${API}/votes/${reportId}`); }
  comments(reportId: string) { return this.http.get<Comment[]>(`${API}/comments/reports/${reportId}`); }
  addComment(reportId: string, content: string) {
    return this.http.post<Comment>(`${API}/comments`, { reportId, content });
  }
  editComment(id: number, content: string) { return this.http.put<Comment>(`${API}/comments/${id}`, { content }); }
  deleteComment(id: number) { return this.http.delete(`${API}/comments/${id}`); }
  feedbacks(reportId: string) { return this.http.get<Feedback[]>(`${API}/feedbacks/reports/${reportId}`); }
  addFeedback(reportId: string, rating: number, comment: string) {
    return this.http.post<Feedback>(`${API}/feedbacks`, { reportId, rating, comment });
  }
  stats(dept?: Category) {
    return this.http.get<FeedbackStats>(`${API}/feedbacks/stats`, { params: dept ? { dept } : {} });
  }
}

/** Texte à afficher : les services répondent en Problem Details (champ detail). */
export function errorMessage(error: unknown): string {
  if (!(error instanceof HttpErrorResponse)) return 'Erreur inattendue.';
  if (error.status === 0) return 'API Gateway injoignable. Vérifiez que la plateforme est démarrée.';
  if (error.status === 403 && !error.error?.detail) return 'Votre rôle ne permet pas cette action (403).';
  return error.error?.detail ?? `Erreur ${error.status}.`;
}
