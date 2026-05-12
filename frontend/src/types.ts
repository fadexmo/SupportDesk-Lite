export type Role = "ADMIN" | "AGENT" | "CUSTOMER";
export type TicketPriority = "LOW" | "MEDIUM" | "HIGH" | "URGENT";
export type TicketStatus = "OPEN" | "IN_PROGRESS" | "RESOLVED" | "CLOSED";

export interface User {
  id: number;
  fullName: string;
  email: string;
  role: Role;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: "Bearer";
  expiresInMinutes: number;
  user: User;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface TicketSummary {
  id: number;
  title: string;
  priority: TicketPriority;
  status: TicketStatus;
  reporter: User;
  assignedAgent: User | null;
  dueAt: string;
  overdue: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface TicketComment {
  id: number;
  author: User;
  body: string;
  internalNote: boolean;
  createdAt: string;
}

export interface TicketStatusHistory {
  id: number;
  fromStatus: TicketStatus | null;
  toStatus: TicketStatus;
  changedBy: User;
  note: string | null;
  changedAt: string;
}

export interface TicketDetail {
  ticket: TicketSummary;
  description: string;
  resolvedAt: string | null;
  comments: TicketComment[];
  statusHistory: TicketStatusHistory[];
}

export interface DashboardMetrics {
  totalTickets: number;
  openTickets: number;
  overdueTickets: number;
  averageResolutionHours: number;
  ticketsByStatus: Record<TicketStatus, number>;
  ticketsByPriority: Record<TicketPriority, number>;
}

export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  validationErrors: Record<string, string>;
}
