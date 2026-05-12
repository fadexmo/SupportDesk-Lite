import {
  AlertCircle,
  BarChart3,
  CheckCircle2,
  Clock3,
  Eye,
  Filter,
  LogOut,
  MessageSquarePlus,
  Plus,
  RefreshCw,
  Search,
  Send,
  Shield,
  Tag,
  Ticket,
  UserCog,
  Users
} from "lucide-react";
import { useCallback, useEffect, useMemo, useState } from "react";
import type { FormEvent, ReactNode } from "react";
import { api } from "./api";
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

const TOKEN_KEY = "supportdesk.token";

const statusOptions: TicketStatus[] = ["OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED"];
const priorityOptions: TicketPriority[] = ["LOW", "MEDIUM", "HIGH", "URGENT"];
const roleOptions: Role[] = ["AGENT", "ADMIN", "CUSTOMER"];

const statusLabel: Record<TicketStatus, string> = {
  OPEN: "Open",
  IN_PROGRESS: "In progress",
  RESOLVED: "Resolved",
  CLOSED: "Closed"
};

const priorityLabel: Record<TicketPriority, string> = {
  LOW: "Low",
  MEDIUM: "Medium",
  HIGH: "High",
  URGENT: "Urgent"
};

const nextStatuses: Record<TicketStatus, TicketStatus[]> = {
  OPEN: ["IN_PROGRESS", "CLOSED"],
  IN_PROGRESS: ["OPEN", "RESOLVED"],
  RESOLVED: ["IN_PROGRESS", "CLOSED"],
  CLOSED: []
};

type View = "dashboard" | "tickets" | "users";

type TicketFilters = {
  status: TicketStatus | "";
  priority: TicketPriority | "";
  assignedAgentId: number | "";
  q: string;
};

type NewTicketState = {
  title: string;
  description: string;
  priority: TicketPriority;
};

type NewUserState = {
  fullName: string;
  email: string;
  password: string;
  role: Role;
};

export function App() {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY));
  const [currentUser, setCurrentUser] = useState<User | null>(null);
  const [view, setView] = useState<View>("dashboard");
  const [metrics, setMetrics] = useState<DashboardMetrics | null>(null);
  const [ticketsPage, setTicketsPage] = useState<Page<TicketSummary> | null>(null);
  const [selectedTicketId, setSelectedTicketId] = useState<number | null>(null);
  const [selectedTicket, setSelectedTicket] = useState<TicketDetail | null>(null);
  const [usersPage, setUsersPage] = useState<Page<User> | null>(null);
  const [filters, setFilters] = useState<TicketFilters>({ status: "", priority: "", assignedAgentId: "", q: "" });
  const [newTicket, setNewTicket] = useState<NewTicketState>({
    title: "",
    description: "",
    priority: "MEDIUM"
  });
  const [newUser, setNewUser] = useState<NewUserState>({
    fullName: "",
    email: "",
    password: "",
    role: "AGENT"
  });
  const [commentBody, setCommentBody] = useState("");
  const [internalNote, setInternalNote] = useState(false);
  const [statusNote, setStatusNote] = useState("");
  const [assignAgentId, setAssignAgentId] = useState<number | "">("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const staffUsers = useMemo(
    () => usersPage?.content.filter((user) => user.role === "AGENT" || user.role === "ADMIN") ?? [],
    [usersPage]
  );

  const canManageUsers = currentUser?.role === "ADMIN";
  const canSeeInternalTools = currentUser?.role === "ADMIN" || currentUser?.role === "AGENT";

  const applyAuth = useCallback((response: AuthResponse) => {
    localStorage.setItem(TOKEN_KEY, response.accessToken);
    setToken(response.accessToken);
    setCurrentUser(response.user);
    setError(null);
  }, []);

  const logout = useCallback(() => {
    localStorage.removeItem(TOKEN_KEY);
    setToken(null);
    setCurrentUser(null);
    setMetrics(null);
    setTicketsPage(null);
    setSelectedTicket(null);
    setSelectedTicketId(null);
    setUsersPage(null);
    setView("dashboard");
  }, []);

  const refreshWorkspace = useCallback(async () => {
    if (!token || !currentUser) {
      return;
    }

    setBusy(true);
    setError(null);
    try {
      const [dashboard, tickets, users] = await Promise.all([
        api.dashboard(token),
        api.searchTickets(token, filters),
        currentUser.role === "ADMIN" ? api.listUsers(token) : Promise.resolve(null)
      ]);

      setMetrics(dashboard);
      setTicketsPage(tickets);
      setUsersPage(users);

      if (!selectedTicketId && tickets.content.length > 0) {
        setSelectedTicketId(tickets.content[0].id);
      }
    } catch (err) {
      setError(messageFrom(err));
    } finally {
      setBusy(false);
    }
  }, [currentUser, filters, selectedTicketId, token]);

  const refreshTicket = useCallback(
    async (ticketId: number) => {
      if (!token) {
        return;
      }
      try {
        setSelectedTicket(await api.getTicket(token, ticketId));
      } catch (err) {
        setError(messageFrom(err));
      }
    },
    [token]
  );

  useEffect(() => {
    if (!token || currentUser) {
      return;
    }
    api
      .me(token)
      .then(setCurrentUser)
      .catch(() => logout());
  }, [currentUser, logout, token]);

  useEffect(() => {
    void refreshWorkspace();
  }, [refreshWorkspace]);

  useEffect(() => {
    if (selectedTicketId) {
      void refreshTicket(selectedTicketId);
    } else {
      setSelectedTicket(null);
    }
  }, [refreshTicket, selectedTicketId]);

  async function handleCreateTicket(event: FormEvent) {
    event.preventDefault();
    if (!token || !newTicket.title.trim() || !newTicket.description.trim()) {
      return;
    }

    setBusy(true);
    setError(null);
    try {
      const created = await api.createTicket(
        token,
        newTicket.title.trim(),
        newTicket.description.trim(),
        newTicket.priority
      );
      setNewTicket({ title: "", description: "", priority: "MEDIUM" });
      setSelectedTicketId(created.ticket.id);
      setSelectedTicket(created);
      setView("tickets");
      await refreshWorkspace();
    } catch (err) {
      setError(messageFrom(err));
    } finally {
      setBusy(false);
    }
  }

  async function handleCreateUser(event: FormEvent) {
    event.preventDefault();
    if (!token || !newUser.fullName.trim() || !newUser.email.trim() || !newUser.password.trim()) {
      return;
    }

    setBusy(true);
    setError(null);
    try {
      await api.createUser(
        token,
        newUser.fullName.trim(),
        newUser.email.trim(),
        newUser.password,
        newUser.role
      );
      setNewUser({ fullName: "", email: "", password: "", role: "AGENT" });
      await refreshWorkspace();
    } catch (err) {
      setError(messageFrom(err));
    } finally {
      setBusy(false);
    }
  }

  async function handleClaimTicket() {
    if (!token || !selectedTicket) {
      return;
    }
    await runTicketAction(() => api.claimTicket(token, selectedTicket.ticket.id));
  }

  async function handleAssignTicket() {
    if (!token || !selectedTicket || assignAgentId === "") {
      return;
    }
    await runTicketAction(() => api.assignTicket(token, selectedTicket.ticket.id, Number(assignAgentId)));
  }

  async function handleChangeStatus(status: TicketStatus) {
    if (!token || !selectedTicket) {
      return;
    }
    await runTicketAction(() => api.changeStatus(token, selectedTicket.ticket.id, status, statusNote.trim()));
    setStatusNote("");
  }

  async function handleAddComment(event: FormEvent) {
    event.preventDefault();
    if (!token || !selectedTicket || !commentBody.trim()) {
      return;
    }

    await runTicketAction(() => api.addComment(token, selectedTicket.ticket.id, commentBody.trim(), internalNote));
    setCommentBody("");
    setInternalNote(false);
  }

  async function runTicketAction(action: () => Promise<TicketDetail>) {
    setBusy(true);
    setError(null);
    try {
      const updated = await action();
      setSelectedTicket(updated);
      setSelectedTicketId(updated.ticket.id);
      await refreshWorkspace();
    } catch (err) {
      setError(messageFrom(err));
    } finally {
      setBusy(false);
    }
  }

  if (!token || !currentUser) {
    return <AuthScreen onAuth={applyAuth} />;
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-mark">
            <Ticket size={21} aria-hidden="true" />
          </div>
          <div>
            <strong>SupportDesk</strong>
            <span>Lite</span>
          </div>
        </div>

        <nav className="nav-list" aria-label="Primary">
          <button className={view === "dashboard" ? "active" : ""} onClick={() => setView("dashboard")}>
            <BarChart3 size={18} aria-hidden="true" />
            Dashboard
          </button>
          <button className={view === "tickets" ? "active" : ""} onClick={() => setView("tickets")}>
            <Ticket size={18} aria-hidden="true" />
            Tickets
          </button>
          {canManageUsers ? (
            <button className={view === "users" ? "active" : ""} onClick={() => setView("users")}>
              <Users size={18} aria-hidden="true" />
              Users
            </button>
          ) : null}
        </nav>

        <div className="profile-box">
          <div className="avatar" aria-hidden="true">
            {initials(currentUser.fullName)}
          </div>
          <div>
            <strong>{currentUser.fullName}</strong>
            <span>{currentUser.role}</span>
          </div>
        </div>
      </aside>

      <main className="workspace">
        <header className="topbar">
          <div>
            <p className="eyebrow">{currentUser.role}</p>
            <h1>{viewTitle(view)}</h1>
          </div>
          <div className="topbar-actions">
            <button className="icon-button" onClick={() => void refreshWorkspace()} title="Refresh" disabled={busy}>
              <RefreshCw size={18} aria-hidden="true" />
            </button>
            <button className="ghost-button" onClick={logout}>
              <LogOut size={17} aria-hidden="true" />
              Sign out
            </button>
          </div>
        </header>

        {error ? (
          <div className="alert" role="alert">
            <AlertCircle size={18} aria-hidden="true" />
            {error}
          </div>
        ) : null}

        {view === "dashboard" ? (
          <DashboardView metrics={metrics} tickets={ticketsPage?.content ?? []} onOpenTicket={setSelectedTicketId} />
        ) : null}

        {view === "tickets" ? (
          <TicketsView
            busy={busy}
            canSeeInternalTools={canSeeInternalTools}
            currentUser={currentUser}
            filters={filters}
            newTicket={newTicket}
            selectedTicket={selectedTicket}
            selectedTicketId={selectedTicketId}
            staffUsers={staffUsers}
            tickets={ticketsPage?.content ?? []}
            totalTickets={ticketsPage?.totalElements ?? 0}
            assignAgentId={assignAgentId}
            commentBody={commentBody}
            internalNote={internalNote}
            statusNote={statusNote}
            onAddComment={handleAddComment}
            onAssignAgentId={setAssignAgentId}
            onAssignTicket={() => void handleAssignTicket()}
            onChangeStatus={(status) => void handleChangeStatus(status)}
            onClaimTicket={() => void handleClaimTicket()}
            onCommentBody={setCommentBody}
            onCreateTicket={handleCreateTicket}
            onFilters={setFilters}
            onInternalNote={setInternalNote}
            onNewTicket={setNewTicket}
            onSelectTicket={setSelectedTicketId}
            onStatusNote={setStatusNote}
          />
        ) : null}

        {view === "users" && canManageUsers ? (
          <UsersView
            busy={busy}
            newUser={newUser}
            users={usersPage?.content ?? []}
            onCreateUser={handleCreateUser}
            onNewUser={setNewUser}
          />
        ) : null}
      </main>
    </div>
  );
}

function AuthScreen({ onAuth }: { onAuth: (response: AuthResponse) => void }) {
  const [mode, setMode] = useState<"login" | "register">("login");
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("admin@supportdesk.dev");
  const [password, setPassword] = useState("admin12345");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(null);

    try {
      const response =
        mode === "login"
          ? await api.login(email.trim(), password)
          : await api.register(fullName.trim(), email.trim(), password);
      onAuth(response);
    } catch (err) {
      setError(messageFrom(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-layout">
      <section className="auth-panel">
        <div className="auth-brand">
          <div className="brand-mark">
            <Ticket size={24} aria-hidden="true" />
          </div>
          <div>
            <strong>SupportDesk Lite</strong>
            <span>Operations console</span>
          </div>
        </div>

        <div className="segmented" role="tablist" aria-label="Authentication mode">
          <button className={mode === "login" ? "active" : ""} onClick={() => setMode("login")} type="button">
            Login
          </button>
          <button className={mode === "register" ? "active" : ""} onClick={() => setMode("register")} type="button">
            Register
          </button>
        </div>

        <form className="form-stack" onSubmit={submit}>
          {mode === "register" ? (
            <label>
              Full name
              <input value={fullName} onChange={(event) => setFullName(event.target.value)} required />
            </label>
          ) : null}
          <label>
            Email
            <input type="email" value={email} onChange={(event) => setEmail(event.target.value)} required />
          </label>
          <label>
            Password
            <input
              type="password"
              value={password}
              minLength={8}
              onChange={(event) => setPassword(event.target.value)}
              required
            />
          </label>

          {error ? (
            <div className="alert compact" role="alert">
              <AlertCircle size={17} aria-hidden="true" />
              {error}
            </div>
          ) : null}

          <button className="primary-button" disabled={busy} type="submit">
            <Shield size={18} aria-hidden="true" />
            {mode === "login" ? "Login" : "Create account"}
          </button>
        </form>
      </section>
    </main>
  );
}

function DashboardView({
  metrics,
  tickets,
  onOpenTicket
}: {
  metrics: DashboardMetrics | null;
  tickets: TicketSummary[];
  onOpenTicket: (id: number) => void;
}) {
  const recentTickets = tickets.slice(0, 6);

  return (
    <section className="section-stack">
      <div className="metrics-grid">
        <MetricTile icon={<Ticket size={19} />} label="Total tickets" value={metrics?.totalTickets ?? 0} />
        <MetricTile icon={<Clock3 size={19} />} label="Open work" value={metrics?.openTickets ?? 0} tone="blue" />
        <MetricTile icon={<AlertCircle size={19} />} label="Overdue" value={metrics?.overdueTickets ?? 0} tone="red" />
        <MetricTile
          icon={<CheckCircle2 size={19} />}
          label="Avg resolution"
          value={`${metrics?.averageResolutionHours ?? 0}h`}
          tone="green"
        />
      </div>

      <div className="dashboard-grid">
        <section className="panel">
          <div className="panel-heading">
            <h2>Status</h2>
          </div>
          <div className="bar-list">
            {statusOptions.map((status) => (
              <BarRow
                key={status}
                label={statusLabel[status]}
                value={metrics?.ticketsByStatus[status] ?? 0}
                max={Math.max(metrics?.totalTickets ?? 1, 1)}
              />
            ))}
          </div>
        </section>

        <section className="panel">
          <div className="panel-heading">
            <h2>Priority</h2>
          </div>
          <div className="bar-list">
            {priorityOptions.map((priority) => (
              <BarRow
                key={priority}
                label={priorityLabel[priority]}
                value={metrics?.ticketsByPriority[priority] ?? 0}
                max={Math.max(metrics?.totalTickets ?? 1, 1)}
              />
            ))}
          </div>
        </section>
      </div>

      <section className="panel">
        <div className="panel-heading">
          <h2>Recent tickets</h2>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Ticket</th>
                <th>Status</th>
                <th>Priority</th>
                <th>Owner</th>
                <th>Due</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {recentTickets.map((ticket) => (
                <tr key={ticket.id}>
                  <td>
                    <strong>{ticket.title}</strong>
                    <span>#{ticket.id}</span>
                  </td>
                  <td>
                    <StatusBadge status={ticket.status} />
                  </td>
                  <td>
                    <PriorityBadge priority={ticket.priority} />
                  </td>
                  <td>{ticket.assignedAgent?.fullName ?? "Unassigned"}</td>
                  <td>{formatDate(ticket.dueAt)}</td>
                  <td className="align-right">
                    <button className="icon-button" title="Open ticket" onClick={() => onOpenTicket(ticket.id)}>
                      <Eye size={17} aria-hidden="true" />
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </section>
  );
}

function TicketsView(props: {
  busy: boolean;
  canSeeInternalTools: boolean;
  currentUser: User;
  filters: TicketFilters;
  newTicket: NewTicketState;
  selectedTicket: TicketDetail | null;
  selectedTicketId: number | null;
  staffUsers: User[];
  tickets: TicketSummary[];
  totalTickets: number;
  assignAgentId: number | "";
  commentBody: string;
  internalNote: boolean;
  statusNote: string;
  onAddComment: (event: FormEvent) => void;
  onAssignAgentId: (agentId: number | "") => void;
  onAssignTicket: () => void;
  onChangeStatus: (status: TicketStatus) => void;
  onClaimTicket: () => void;
  onCommentBody: (body: string) => void;
  onCreateTicket: (event: FormEvent) => void;
  onFilters: (filters: TicketFilters) => void;
  onInternalNote: (value: boolean) => void;
  onNewTicket: (ticket: NewTicketState) => void;
  onSelectTicket: (id: number) => void;
  onStatusNote: (note: string) => void;
}) {
  const {
    busy,
    canSeeInternalTools,
    currentUser,
    filters,
    newTicket,
    selectedTicket,
    selectedTicketId,
    staffUsers,
    tickets,
    totalTickets
  } = props;

  return (
    <section className="tickets-layout">
      <div className="left-column">
        <section className="panel">
          <div className="panel-heading">
            <h2>Create ticket</h2>
          </div>
          <form className="form-stack" onSubmit={props.onCreateTicket}>
            <label>
              Title
              <input
                value={newTicket.title}
                maxLength={160}
                onChange={(event) => props.onNewTicket({ ...newTicket, title: event.target.value })}
                required
              />
            </label>
            <label>
              Description
              <textarea
                value={newTicket.description}
                rows={5}
                maxLength={5000}
                onChange={(event) => props.onNewTicket({ ...newTicket, description: event.target.value })}
                required
              />
            </label>
            <label>
              Priority
              <select
                value={newTicket.priority}
                onChange={(event) =>
                  props.onNewTicket({ ...newTicket, priority: event.target.value as TicketPriority })
                }
              >
                {priorityOptions.map((priority) => (
                  <option key={priority} value={priority}>
                    {priorityLabel[priority]}
                  </option>
                ))}
              </select>
            </label>
            <button className="primary-button" type="submit" disabled={busy}>
              <Plus size={18} aria-hidden="true" />
              Create
            </button>
          </form>
        </section>

        <section className="panel">
          <div className="panel-heading split">
            <h2>Tickets</h2>
            <span>{totalTickets}</span>
          </div>
          <div className="filters">
            <label className="search-field">
              <Search size={17} aria-hidden="true" />
              <input
                aria-label="Search tickets"
                value={filters.q}
                placeholder="Search"
                onChange={(event) => props.onFilters({ ...filters, q: event.target.value })}
              />
            </label>
            <select
              aria-label="Status filter"
              value={filters.status}
              onChange={(event) => props.onFilters({ ...filters, status: event.target.value as TicketStatus | "" })}
            >
              <option value="">All statuses</option>
              {statusOptions.map((status) => (
                <option key={status} value={status}>
                  {statusLabel[status]}
                </option>
              ))}
            </select>
            <select
              aria-label="Priority filter"
              value={filters.priority}
              onChange={(event) =>
                props.onFilters({ ...filters, priority: event.target.value as TicketPriority | "" })
              }
            >
              <option value="">All priorities</option>
              {priorityOptions.map((priority) => (
                <option key={priority} value={priority}>
                  {priorityLabel[priority]}
                </option>
              ))}
            </select>
          </div>

          <div className="ticket-list">
            {tickets.map((ticket) => (
              <button
                key={ticket.id}
                className={ticket.id === selectedTicketId ? "ticket-row active" : "ticket-row"}
                onClick={() => props.onSelectTicket(ticket.id)}
              >
                <span>
                  <strong>{ticket.title}</strong>
                  <small>#{ticket.id} - {ticket.reporter.fullName}</small>
                </span>
                <span className="ticket-row-meta">
                  <StatusBadge status={ticket.status} />
                  <PriorityBadge priority={ticket.priority} />
                </span>
              </button>
            ))}
          </div>
        </section>
      </div>

      <section className="panel ticket-detail">
        {selectedTicket ? (
          <>
            <div className="ticket-title-row">
              <div>
                <p className="eyebrow">Ticket #{selectedTicket.ticket.id}</p>
                <h2>{selectedTicket.ticket.title}</h2>
              </div>
              <div className="badge-row">
                <StatusBadge status={selectedTicket.ticket.status} />
                <PriorityBadge priority={selectedTicket.ticket.priority} />
              </div>
            </div>

            <div className="detail-grid">
              <DetailItem label="Reporter" value={selectedTicket.ticket.reporter.fullName} />
              <DetailItem label="Agent" value={selectedTicket.ticket.assignedAgent?.fullName ?? "Unassigned"} />
              <DetailItem label="Due" value={formatDate(selectedTicket.ticket.dueAt)} />
              <DetailItem label="Updated" value={formatDate(selectedTicket.ticket.updatedAt)} />
            </div>

            <p className="description">{selectedTicket.description}</p>

            {canSeeInternalTools ? (
              <div className="workflow-panel">
                <div className="workflow-actions">
                  {currentUser.role === "AGENT" && !selectedTicket.ticket.assignedAgent ? (
                    <button className="secondary-button" onClick={props.onClaimTicket} disabled={busy}>
                      <UserCog size={17} aria-hidden="true" />
                      Claim
                    </button>
                  ) : null}

                  {currentUser.role === "ADMIN" ? (
                    <div className="inline-control">
                      <select
                        aria-label="Assigned agent"
                        value={props.assignAgentId}
                        onChange={(event) =>
                          props.onAssignAgentId(event.target.value === "" ? "" : Number(event.target.value))
                        }
                      >
                        <option value="">Assign agent</option>
                        {staffUsers.map((user) => (
                          <option key={user.id} value={user.id}>
                            {user.fullName}
                          </option>
                        ))}
                      </select>
                      <button className="icon-button" title="Assign ticket" onClick={props.onAssignTicket} disabled={busy}>
                        <Send size={17} aria-hidden="true" />
                      </button>
                    </div>
                  ) : null}
                </div>

                <div className="status-actions">
                  <input
                    value={props.statusNote}
                    placeholder="Status note"
                    onChange={(event) => props.onStatusNote(event.target.value)}
                  />
                  {nextStatuses[selectedTicket.ticket.status].map((status) => (
                    <button
                      key={status}
                      className="secondary-button"
                      onClick={() => props.onChangeStatus(status)}
                      disabled={busy}
                    >
                      <CheckCircle2 size={17} aria-hidden="true" />
                      {statusLabel[status]}
                    </button>
                  ))}
                </div>
              </div>
            ) : null}

            <form className="comment-form" onSubmit={props.onAddComment}>
              <label>
                Comment
                <textarea
                  value={props.commentBody}
                  rows={3}
                  maxLength={5000}
                  onChange={(event) => props.onCommentBody(event.target.value)}
                  required
                />
              </label>
              <div className="comment-footer">
                {canSeeInternalTools ? (
                  <label className="checkbox-label">
                    <input
                      type="checkbox"
                      checked={props.internalNote}
                      onChange={(event) => props.onInternalNote(event.target.checked)}
                    />
                    Internal note
                  </label>
                ) : null}
                <button className="primary-button" type="submit" disabled={busy}>
                  <MessageSquarePlus size={18} aria-hidden="true" />
                  Add
                </button>
              </div>
            </form>

            <div className="timeline-grid">
              <section>
                <h3>Comments</h3>
                <div className="timeline">
                  {selectedTicket.comments.map((comment) => (
                    <article key={comment.id} className="timeline-item">
                      <div>
                        <strong>{comment.author.fullName}</strong>
                        <span>{formatDate(comment.createdAt)}</span>
                      </div>
                      <p>{comment.body}</p>
                      {comment.internalNote ? <small>Internal</small> : null}
                    </article>
                  ))}
                </div>
              </section>

              <section>
                <h3>Status history</h3>
                <div className="timeline">
                  {selectedTicket.statusHistory.map((history) => (
                    <article key={history.id} className="timeline-item">
                      <div>
                        <strong>{statusLabel[history.toStatus]}</strong>
                        <span>{formatDate(history.changedAt)}</span>
                      </div>
                      <p>{history.note ?? "Status updated"}</p>
                      <small>{history.changedBy.fullName}</small>
                    </article>
                  ))}
                </div>
              </section>
            </div>
          </>
        ) : (
          <div className="empty-state">
            <Filter size={28} aria-hidden="true" />
            <p>No ticket selected</p>
          </div>
        )}
      </section>
    </section>
  );
}

function UsersView({
  busy,
  newUser,
  users,
  onCreateUser,
  onNewUser
}: {
  busy: boolean;
  newUser: NewUserState;
  users: User[];
  onCreateUser: (event: FormEvent) => void;
  onNewUser: (user: NewUserState) => void;
}) {
  return (
    <section className="users-layout">
      <section className="panel">
        <div className="panel-heading">
          <h2>Create user</h2>
        </div>
        <form className="form-stack" onSubmit={onCreateUser}>
          <label>
            Full name
            <input value={newUser.fullName} onChange={(event) => onNewUser({ ...newUser, fullName: event.target.value })} required />
          </label>
          <label>
            Email
            <input
              type="email"
              value={newUser.email}
              onChange={(event) => onNewUser({ ...newUser, email: event.target.value })}
              required
            />
          </label>
          <label>
            Password
            <input
              type="password"
              minLength={8}
              value={newUser.password}
              onChange={(event) => onNewUser({ ...newUser, password: event.target.value })}
              required
            />
          </label>
          <label>
            Role
            <select value={newUser.role} onChange={(event) => onNewUser({ ...newUser, role: event.target.value as Role })}>
              {roleOptions.map((role) => (
                <option key={role} value={role}>
                  {role}
                </option>
              ))}
            </select>
          </label>
          <button className="primary-button" type="submit" disabled={busy}>
            <Plus size={18} aria-hidden="true" />
            Create
          </button>
        </form>
      </section>

      <section className="panel">
        <div className="panel-heading split">
          <h2>Users</h2>
          <span>{users.length}</span>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Name</th>
                <th>Email</th>
                <th>Role</th>
                <th>Created</th>
              </tr>
            </thead>
            <tbody>
              {users.map((user) => (
                <tr key={user.id}>
                  <td>
                    <strong>{user.fullName}</strong>
                    <span>#{user.id}</span>
                  </td>
                  <td>{user.email}</td>
                  <td>
                    <span className="role-badge">{user.role}</span>
                  </td>
                  <td>{formatDate(user.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </section>
  );
}

function MetricTile({
  icon,
  label,
  value,
  tone = "neutral"
}: {
  icon: ReactNode;
  label: string;
  value: number | string;
  tone?: "neutral" | "blue" | "red" | "green";
}) {
  return (
    <article className={`metric-tile ${tone}`}>
      <div className="metric-icon" aria-hidden="true">
        {icon}
      </div>
      <div>
        <span>{label}</span>
        <strong>{value}</strong>
      </div>
    </article>
  );
}

function BarRow({ label, value, max }: { label: string; value: number; max: number }) {
  const width = `${Math.round((value / max) * 100)}%`;
  return (
    <div className="bar-row">
      <div>
        <span>{label}</span>
        <strong>{value}</strong>
      </div>
      <div className="bar-track">
        <span style={{ width }} />
      </div>
    </div>
  );
}

function DetailItem({ label, value }: { label: string; value: string }) {
  return (
    <div className="detail-item">
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
}

function StatusBadge({ status }: { status: TicketStatus }) {
  return <span className={`status-badge ${status.toLowerCase()}`}>{statusLabel[status]}</span>;
}

function PriorityBadge({ priority }: { priority: TicketPriority }) {
  return (
    <span className={`priority-badge ${priority.toLowerCase()}`}>
      <Tag size={13} aria-hidden="true" />
      {priorityLabel[priority]}
    </span>
  );
}

function viewTitle(view: View) {
  if (view === "dashboard") {
    return "Dashboard";
  }
  if (view === "tickets") {
    return "Ticket queue";
  }
  return "Team users";
}

function initials(name: string) {
  return name
    .split(" ")
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase())
    .join("");
}

function formatDate(value: string) {
  return new Intl.DateTimeFormat("en", {
    month: "short",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit"
  }).format(new Date(value));
}

function messageFrom(error: unknown) {
  return error instanceof Error ? error.message : "Unexpected error";
}
