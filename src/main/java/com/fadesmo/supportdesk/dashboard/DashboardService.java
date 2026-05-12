package com.fadesmo.supportdesk.dashboard;

import com.fadesmo.supportdesk.ticket.Ticket;
import com.fadesmo.supportdesk.ticket.TicketPriority;
import com.fadesmo.supportdesk.ticket.TicketRepository;
import com.fadesmo.supportdesk.ticket.TicketSpecifications;
import com.fadesmo.supportdesk.ticket.TicketStatus;
import com.fadesmo.supportdesk.user.User;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final TicketRepository ticketRepository;

    public DashboardService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @Transactional(readOnly = true)
    public DashboardMetricsResponse metrics(User viewer) {
        List<Ticket> tickets = ticketRepository.findAll(TicketSpecifications.visibleTo(viewer));
        Map<TicketStatus, Long> byStatus = countByStatus(tickets);
        Map<TicketPriority, Long> byPriority = countByPriority(tickets);
        long openTickets = byStatus.getOrDefault(TicketStatus.OPEN, 0L)
                + byStatus.getOrDefault(TicketStatus.IN_PROGRESS, 0L);
        long overdueTickets = tickets.stream()
                .filter(ticket -> ticket.getResolvedAt() == null)
                .filter(ticket -> ticket.getDueAt().isBefore(LocalDateTime.now()))
                .count();

        return new DashboardMetricsResponse(
                tickets.size(),
                openTickets,
                overdueTickets,
                averageResolutionHours(tickets),
                byStatus,
                byPriority);
    }

    private Map<TicketStatus, Long> countByStatus(List<Ticket> tickets) {
        Map<TicketStatus, Long> counts = new EnumMap<>(TicketStatus.class);
        for (TicketStatus status : TicketStatus.values()) {
            counts.put(status, 0L);
        }
        tickets.forEach(ticket -> counts.compute(ticket.getStatus(), (status, count) -> count == null ? 1L : count + 1L));
        return counts;
    }

    private Map<TicketPriority, Long> countByPriority(List<Ticket> tickets) {
        Map<TicketPriority, Long> counts = new EnumMap<>(TicketPriority.class);
        for (TicketPriority priority : TicketPriority.values()) {
            counts.put(priority, 0L);
        }
        tickets.forEach(ticket -> counts.compute(ticket.getPriority(), (priority, count) -> count == null ? 1L : count + 1L));
        return counts;
    }

    private double averageResolutionHours(List<Ticket> tickets) {
        double averageMinutes = tickets.stream()
                .filter(ticket -> ticket.getResolvedAt() != null)
                .mapToLong(ticket -> Duration.between(ticket.getCreatedAt(), ticket.getResolvedAt()).toMinutes())
                .average()
                .orElse(0.0);
        return Math.round((averageMinutes / 60.0) * 100.0) / 100.0;
    }
}
