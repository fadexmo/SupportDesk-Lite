package com.fadesmo.supportdesk.ticket;

import com.fadesmo.supportdesk.security.CurrentUser;
import com.fadesmo.supportdesk.user.User;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse create(@Valid @RequestBody CreateTicketRequest request, @CurrentUser User currentUser) {
        return ticketService.create(request, currentUser);
    }

    @GetMapping
    public Page<TicketSummaryResponse> search(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) TicketPriority priority,
            @RequestParam(required = false) Long assignedAgentId,
            @RequestParam(required = false, name = "q") String queryText,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @CurrentUser User currentUser) {
        return ticketService.search(status, priority, assignedAgentId, queryText, pageable, currentUser);
    }

    @GetMapping("/{ticketId}")
    public TicketResponse get(@PathVariable Long ticketId, @CurrentUser User currentUser) {
        return ticketService.get(ticketId, currentUser);
    }

    @PutMapping("/{ticketId}")
    public TicketResponse update(
            @PathVariable Long ticketId,
            @Valid @RequestBody UpdateTicketRequest request,
            @CurrentUser User currentUser) {
        return ticketService.update(ticketId, request, currentUser);
    }

    @PatchMapping("/{ticketId}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public TicketResponse assign(
            @PathVariable Long ticketId,
            @Valid @RequestBody AssignTicketRequest request,
            @CurrentUser User currentUser) {
        return ticketService.assign(ticketId, request, currentUser);
    }

    @PatchMapping("/{ticketId}/claim")
    @PreAuthorize("hasRole('AGENT')")
    public TicketResponse claim(@PathVariable Long ticketId, @CurrentUser User currentUser) {
        return ticketService.claim(ticketId, currentUser);
    }

    @PatchMapping("/{ticketId}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public TicketResponse changeStatus(
            @PathVariable Long ticketId,
            @Valid @RequestBody ChangeTicketStatusRequest request,
            @CurrentUser User currentUser) {
        return ticketService.changeStatus(ticketId, request, currentUser);
    }

    @PostMapping("/{ticketId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse comment(
            @PathVariable Long ticketId,
            @Valid @RequestBody CreateCommentRequest request,
            @CurrentUser User currentUser) {
        return ticketService.comment(ticketId, request, currentUser);
    }
}
