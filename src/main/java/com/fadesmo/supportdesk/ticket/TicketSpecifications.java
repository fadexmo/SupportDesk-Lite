package com.fadesmo.supportdesk.ticket;

import com.fadesmo.supportdesk.user.User;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class TicketSpecifications {

    private TicketSpecifications() {
    }

    public static Specification<Ticket> visibleTo(User user) {
        return (root, query, cb) -> switch (user.getRole()) {
            case ADMIN -> cb.conjunction();
            case AGENT -> {
                var assignedAgent = root.join("assignedAgent", JoinType.LEFT);
                yield cb.or(
                        cb.equal(assignedAgent.get("id"), user.getId()),
                        cb.isNull(assignedAgent.get("id")));
            }
            case CUSTOMER -> cb.equal(root.get("reporter").get("id"), user.getId());
        };
    }

    public static Specification<Ticket> hasStatus(TicketStatus status) {
        return (root, query, cb) -> status == null
                ? cb.conjunction()
                : cb.equal(root.get("status"), status);
    }

    public static Specification<Ticket> hasPriority(TicketPriority priority) {
        return (root, query, cb) -> priority == null
                ? cb.conjunction()
                : cb.equal(root.get("priority"), priority);
    }

    public static Specification<Ticket> assignedTo(Long assignedAgentId) {
        return (root, query, cb) -> {
            if (assignedAgentId == null) {
                return cb.conjunction();
            }
            var assignedAgent = root.join("assignedAgent", JoinType.LEFT);
            return cb.equal(assignedAgent.get("id"), assignedAgentId);
        };
    }

    public static Specification<Ticket> matchesSearch(String queryText) {
        return (root, query, cb) -> {
            if (!StringUtils.hasText(queryText)) {
                return cb.conjunction();
            }
            String like = "%" + queryText.toLowerCase() + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("title")), like),
                    cb.like(cb.lower(root.get("description")), like));
        };
    }
}
