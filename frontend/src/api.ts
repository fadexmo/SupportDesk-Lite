import type {
  AuthResponse,
  DashboardMetrics,
  Page,
  Role,
  TicketDetail,
  TicketPriority,
  TicketStatus,
  TicketSummary,
  User
} from "./types";

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? "";

type RequestOptions = {
  token?: string | null;
  method?: string;
  body?: unknown;
  query?: Record<string, string | number | undefined | null>;
};

export class ApiClient {
  private async request<T>(path: string, options: RequestOptions = {}): Promise<T> {
    const url = new URL(`${API_BASE}${path}`, window.location.origin);
    Object.entries(options.query ?? {}).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== "") {
        url.searchParams.set(key, String(value));
      }
    });

    const headers = new Headers();
    headers.set("Accept", "application/json");
    if (options.body !== undefined) {
      headers.set("Content-Type", "application/json");
    }
    if (options.token) {
      headers.set("Authorization", `Bearer ${options.token}`);
    }

    const response = await fetch(url, {
      method: options.method ?? "GET",
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body)
    });

    if (!response.ok) {
      const fallback = `Request failed with status ${response.status}`;
      const error = await response.json().catch(() => ({ message: fallback }));
      throw new Error(error.message ?? fallback);
    }

    if (response.status === 204) {
      return undefined as T;
    }
    return response.json() as Promise<T>;
  }

  login(email: string, password: string) {
    return this.request<AuthResponse>("/api/v1/auth/login", {
      method: "POST",
      body: { email, password }
    });
  }

  register(fullName: string, email: string, password: string) {
    return this.request<AuthResponse>("/api/v1/auth/register", {
      method: "POST",
      body: { fullName, email, password }
    });
  }

  me(token: string) {
    return this.request<User>("/api/v1/users/me", { token });
  }

  listUsers(token: string) {
    return this.request<Page<User>>("/api/v1/admin/users", {
      token,
      query: { size: 100, sort: "createdAt,desc" }
    });
  }

  createUser(token: string, fullName: string, email: string, password: string, role: Role) {
    return this.request<User>("/api/v1/admin/users", {
      token,
      method: "POST",
      body: { fullName, email, password, role }
    });
  }

  dashboard(token: string) {
    return this.request<DashboardMetrics>("/api/v1/dashboard/metrics", { token });
  }

  searchTickets(
    token: string,
    filters: {
      status?: TicketStatus | "";
      priority?: TicketPriority | "";
      assignedAgentId?: number | "";
      q?: string;
    }
  ) {
    return this.request<Page<TicketSummary>>("/api/v1/tickets", {
      token,
      query: {
        status: filters.status,
        priority: filters.priority,
        assignedAgentId: filters.assignedAgentId,
        q: filters.q,
        size: 50,
        sort: "createdAt,desc"
      }
    });
  }

  createTicket(token: string, title: string, description: string, priority: TicketPriority) {
    return this.request<TicketDetail>("/api/v1/tickets", {
      token,
      method: "POST",
      body: { title, description, priority }
    });
  }

  getTicket(token: string, id: number) {
    return this.request<TicketDetail>(`/api/v1/tickets/${id}`, { token });
  }

  claimTicket(token: string, id: number) {
    return this.request<TicketDetail>(`/api/v1/tickets/${id}/claim`, {
      token,
      method: "PATCH"
    });
  }

  assignTicket(token: string, id: number, agentId: number) {
    return this.request<TicketDetail>(`/api/v1/tickets/${id}/assign`, {
      token,
      method: "PATCH",
      body: { agentId }
    });
  }

  changeStatus(token: string, id: number, status: TicketStatus, note: string) {
    return this.request<TicketDetail>(`/api/v1/tickets/${id}/status`, {
      token,
      method: "PATCH",
      body: { status, note }
    });
  }

  addComment(token: string, id: number, body: string, internalNote: boolean) {
    return this.request<TicketDetail>(`/api/v1/tickets/${id}/comments`, {
      token,
      method: "POST",
      body: { body, internalNote }
    });
  }
}

export const api = new ApiClient();
