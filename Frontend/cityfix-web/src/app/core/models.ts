export type Category = 'ROADS' | 'LIGHTING' | 'WASTE' | 'WATER' | 'GREEN';
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type Status = 'SUBMITTED' | 'CLASSIFIED' | 'IN_PROGRESS' | 'RESOLVED' | 'REJECTED';

export interface StatusChange { status: Status; changedAt: string; changedBy: string; comment?: string; }

export interface Report {
  id: string; title: string; description: string; category?: Category; priority?: Priority;
  departmentCode?: string; aiConfidence?: number; latitude: number; longitude: number; address?: string;
  status: Status; history: StatusChange[]; citizenId: string; votes: number; slaBreached: boolean; createdAt: string;
}

export interface NewReport {
  title: string; description: string; category: Category | null; latitude: number; longitude: number; address: string;
}

export interface Suggestion { category: Category; priority: Priority; confidence: number; }

export interface EngagementSummary {
  reportId: string; votes: number; votedByMe: boolean; comments: number; feedbacks: number;
  averageRating: number | null; priorityThreshold: number; priorityBoosted: boolean;
}

export interface Comment {
  id: number; reportId: string; citizenId: string; authorName?: string; content: string;
  createdAt: string; updatedAt?: string;
}

export interface Feedback { id: number; reportId: string; citizenId: string; rating: number; comment?: string; }

export interface FeedbackStats { departmentCode: string | null; count: number; average: number | null; }

export const CATEGORIES: Record<Category, string> = {
  ROADS: 'Voirie', LIGHTING: 'Éclairage', WASTE: 'Déchets', WATER: 'Eau', GREEN: 'Espaces verts',
};
export const PRIORITIES: Record<Priority, string> = {
  LOW: 'Faible', MEDIUM: 'Moyenne', HIGH: 'Haute', CRITICAL: 'Critique',
};
export const STATUSES: Record<Status, string> = {
  SUBMITTED: 'Envoyé', CLASSIFIED: 'Classé', IN_PROGRESS: 'En cours', RESOLVED: 'Résolu', REJECTED: 'Rejeté',
};
/** Mêmes transitions que ReportStatus.nextAllowed() ; CLASSIFIED est réservé au service IA. */
export const NEXT_STATUSES: Record<Status, Status[]> = {
  SUBMITTED: ['IN_PROGRESS', 'REJECTED'], CLASSIFIED: ['IN_PROGRESS', 'REJECTED'],
  IN_PROGRESS: ['RESOLVED'], RESOLVED: [], REJECTED: [],
};
