package com.fadesmo.supportdesk.ticket;

import com.fadesmo.supportdesk.user.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TicketPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TicketStatus status = TicketStatus.OPEN;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User reporter;

    @ManyToOne(fetch = FetchType.LAZY)
    private User assignedAgent;

    @Column(nullable = false)
    private LocalDateTime dueAt;

    private LocalDateTime resolvedAt;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private long version;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TicketComment> comments = new ArrayList<>();

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TicketStatusHistory> statusHistory = new ArrayList<>();

    protected Ticket() {
    }

    public Ticket(String title, String description, TicketPriority priority, User reporter, LocalDateTime dueAt) {
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.reporter = reporter;
        this.dueAt = dueAt;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TicketPriority getPriority() {
        return priority;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public User getReporter() {
        return reporter;
    }

    public User getAssignedAgent() {
        return assignedAgent;
    }

    public LocalDateTime getDueAt() {
        return dueAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<TicketComment> getComments() {
        return comments;
    }

    public List<TicketStatusHistory> getStatusHistory() {
        return statusHistory;
    }

    public void updateDetails(String title, String description, TicketPriority priority, LocalDateTime dueAt) {
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.dueAt = dueAt;
    }

    public void assignTo(User agent) {
        this.assignedAgent = agent;
        if (this.status == TicketStatus.OPEN) {
            this.status = TicketStatus.IN_PROGRESS;
        }
    }

    public void changeStatus(TicketStatus nextStatus) {
        this.status = nextStatus;
        if ((nextStatus == TicketStatus.RESOLVED || nextStatus == TicketStatus.CLOSED) && this.resolvedAt == null) {
            this.resolvedAt = LocalDateTime.now();
        } else if (nextStatus == TicketStatus.OPEN || nextStatus == TicketStatus.IN_PROGRESS) {
            this.resolvedAt = null;
        }
    }
}
