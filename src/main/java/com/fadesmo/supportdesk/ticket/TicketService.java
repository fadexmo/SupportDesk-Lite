package com.fadesmo.supportdesk.ticket;

import com.fadesmo.supportdesk.exception.BadRequestException;
import com.fadesmo.supportdesk.exception.ForbiddenOperationException;
import com.fadesmo.supportdesk.exception.NotFoundException;
import com.fadesmo.supportdesk.user.Role;
import com.fadesmo.supportdesk.user.User;
import com.fadesmo.supportdesk.user.UserRepository;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketService {

    private static final Map<TicketStatus, TicketStatus[]> ALLOWED_TRANSITIONS = transitions();

    private final TicketRepository ticketRepository;
    private final TicketCommentRepository ticketCommentRepository;
    private final TicketStatusHistoryRepository ticketStatusHistoryRepository;
    private final UserRepository userRepository;
    private final SlaService slaService;

    public TicketService(
            TicketRepository ticketRepository,
            TicketCommentRepository ticketCommentRepository,
            TicketStatusHistoryRepository ticketStatusHistoryRepository,
            UserRepository userRepository,
            SlaService slaService) {
        this.ticketRepository = ticketRepository;
        this.ticketCommentRepository = ticketCommentRepository;
        this.ticketStatusHistoryRepository = ticketStatusHistoryRepository;
        this.userRepository = userRepository;
        this.slaService = slaService;
    }

    @Transactional
    public TicketResponse create(CreateTicketRequest request, User reporter) {
        Ticket ticket = new Ticket(
                request.title(),
                request.description(),
                request.priority(),
                reporter,
                slaService.dueAt(request.priority()));
        Ticket savedTicket = ticketRepository.save(ticket);
        recordHistory(savedTicket, null, TicketStatus.OPEN, reporter, "Ticket created");
        return TicketResponse.from(savedTicket, reporter);
    }

    @Transactional(readOnly = true)
    public Page<TicketSummaryResponse> search(
            TicketStatus status,
            TicketPriority priority,
            Long assignedAgentId,
            String queryText,
            Pageable pageable,
            User viewer) {
        Specification<Ticket> spec = TicketSpecifications.visibleTo(viewer)
                .and(TicketSpecifications.hasStatus(status))
                .and(TicketSpecifications.hasPriority(priority))
                .and(TicketSpecifications.assignedTo(assignedAgentId))
                .and(TicketSpecifications.matchesSearch(queryText));
        return ticketRepository.findAll(spec, pageable).map(TicketSummaryResponse::from);
    }

    @Transactional(readOnly = true)
    public TicketResponse get(Long ticketId, User viewer) {
        Ticket ticket = getVisibleTicket(ticketId, viewer);
        return TicketResponse.from(ticket, viewer);
    }

    @Transactional
    public TicketResponse update(Long ticketId, UpdateTicketRequest request, User actor) {
        Ticket ticket = getVisibleTicket(ticketId, actor);
        ensureCanEditDetails(ticket, actor);
        var dueAt = request.priority() == ticket.getPriority()
                ? ticket.getDueAt()
                : slaService.dueAt(request.priority());
        ticket.updateDetails(
                request.title(),
                request.description(),
                request.priority(),
                dueAt);
        return TicketResponse.from(ticket, actor);
    }

    @Transactional
    public TicketResponse assign(Long ticketId, AssignTicketRequest request, User actor) {
        Ticket ticket = findTicket(ticketId);
        User agent = userRepository.findById(request.agentId())
                .orElseThrow(() -> new NotFoundException("Agent not found"));
        if (agent.getRole() != Role.AGENT && agent.getRole() != Role.ADMIN) {
            throw new BadRequestException("Tickets can only be assigned to staff users");
        }
        assignTo(ticket, agent, actor, "Assigned to " + agent.getFullName());
        return TicketResponse.from(ticket, actor);
    }

    @Transactional
    public TicketResponse claim(Long ticketId, User agent) {
        if (agent.getRole() != Role.AGENT) {
            throw new ForbiddenOperationException("Only agents can claim tickets");
        }
        Ticket ticket = getVisibleTicket(ticketId, agent);
        if (ticket.getAssignedAgent() != null && !ticket.getAssignedAgent().getId().equals(agent.getId())) {
            throw new BadRequestException("Ticket is already assigned");
        }
        assignTo(ticket, agent, agent, "Agent claimed the ticket");
        return TicketResponse.from(ticket, agent);
    }

    @Transactional
    public TicketResponse changeStatus(Long ticketId, ChangeTicketStatusRequest request, User actor) {
        Ticket ticket = getVisibleTicket(ticketId, actor);
        ensureCanManageWorkflow(ticket, actor);
        validateTransition(ticket.getStatus(), request.status());
        TicketStatus previous = ticket.getStatus();
        ticket.changeStatus(request.status());
        recordHistory(ticket, previous, request.status(), actor, request.note());
        return TicketResponse.from(ticket, actor);
    }

    @Transactional
    public TicketResponse comment(Long ticketId, CreateCommentRequest request, User actor) {
        Ticket ticket = getVisibleTicket(ticketId, actor);
        if (request.internalNote() && actor.getRole() == Role.CUSTOMER) {
            throw new ForbiddenOperationException("Customers cannot create internal notes");
        }
        TicketComment comment = ticketCommentRepository.save(new TicketComment(ticket, actor, request.body(), request.internalNote()));
        ticket.getComments().add(comment);
        return TicketResponse.from(ticket, actor);
    }

    private void assignTo(Ticket ticket, User agent, User actor, String note) {
        TicketStatus previous = ticket.getStatus();
        ticket.assignTo(agent);
        if (ticket.getStatus() != previous) {
            recordHistory(ticket, previous, ticket.getStatus(), actor, note);
        }
    }

    private void recordHistory(Ticket ticket, TicketStatus fromStatus, TicketStatus toStatus, User actor, String note) {
        TicketStatusHistory history = ticketStatusHistoryRepository.save(
                new TicketStatusHistory(ticket, fromStatus, toStatus, actor, note));
        ticket.getStatusHistory().add(history);
    }

    private Ticket getVisibleTicket(Long ticketId, User viewer) {
        Ticket ticket = findTicket(ticketId);
        if (!canView(ticket, viewer)) {
            throw new NotFoundException("Ticket not found");
        }
        return ticket;
    }

    private Ticket findTicket(Long ticketId) {
        return ticketRepository.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket not found"));
    }

    private boolean canView(Ticket ticket, User user) {
        return switch (user.getRole()) {
            case ADMIN -> true;
            case AGENT -> ticket.getAssignedAgent() == null
                    || ticket.getAssignedAgent().getId().equals(user.getId());
            case CUSTOMER -> ticket.getReporter().getId().equals(user.getId());
        };
    }

    private void ensureCanEditDetails(Ticket ticket, User actor) {
        if (actor.getRole() == Role.ADMIN || actor.getRole() == Role.AGENT) {
            return;
        }
        boolean ownOpenTicket = ticket.getReporter().getId().equals(actor.getId()) && ticket.getStatus() == TicketStatus.OPEN;
        if (!ownOpenTicket) {
            throw new ForbiddenOperationException("Ticket details can no longer be changed by the customer");
        }
    }

    private void ensureCanManageWorkflow(Ticket ticket, User actor) {
        if (actor.getRole() == Role.ADMIN) {
            return;
        }
        boolean assignedAgent = actor.getRole() == Role.AGENT
                && ticket.getAssignedAgent() != null
                && ticket.getAssignedAgent().getId().equals(actor.getId());
        if (!assignedAgent) {
            throw new ForbiddenOperationException("Only admins or the assigned agent can change ticket workflow");
        }
    }

    private void validateTransition(TicketStatus current, TicketStatus next) {
        if (current == next) {
            return;
        }
        for (TicketStatus allowed : ALLOWED_TRANSITIONS.get(current)) {
            if (allowed == next) {
                return;
            }
        }
        throw new BadRequestException("Invalid status transition from " + current + " to " + next);
    }

    private static Map<TicketStatus, TicketStatus[]> transitions() {
        Map<TicketStatus, TicketStatus[]> map = new EnumMap<>(TicketStatus.class);
        map.put(TicketStatus.OPEN, new TicketStatus[]{TicketStatus.IN_PROGRESS, TicketStatus.CLOSED});
        map.put(TicketStatus.IN_PROGRESS, new TicketStatus[]{TicketStatus.OPEN, TicketStatus.RESOLVED});
        map.put(TicketStatus.RESOLVED, new TicketStatus[]{TicketStatus.IN_PROGRESS, TicketStatus.CLOSED});
        map.put(TicketStatus.CLOSED, new TicketStatus[]{});
        return Map.copyOf(map);
    }
}
