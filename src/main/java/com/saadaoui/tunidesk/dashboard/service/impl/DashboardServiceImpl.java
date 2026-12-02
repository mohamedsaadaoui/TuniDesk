package com.saadaoui.tunidesk.dashboard.service.impl;

import com.saadaoui.tunidesk.auth.entity.User;
import com.saadaoui.tunidesk.auth.repository.UserRepository;
import com.saadaoui.tunidesk.dashboard.dto.*;
import com.saadaoui.tunidesk.dashboard.service.DashboardService;
import com.saadaoui.tunidesk.entity.Ticket;
import com.saadaoui.tunidesk.entity.TicketPriority;
import com.saadaoui.tunidesk.entity.TicketStatus;
import com.saadaoui.tunidesk.exception.ResourceNotFoundException;
import com.saadaoui.tunidesk.ticket.dto.TicketResponse;
import com.saadaoui.tunidesk.ticket.mapper.TicketMapper;
import com.saadaoui.tunidesk.ticket.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private static final List<TicketStatus> CLOSED_STATES = List.of(TicketStatus.CLOSED);

    private static final String ROLE_ADMIN = "ADMIN";

    private static final String ROLE_AGENT = "AGENT";

    private final TicketRepository ticketRepository;

    private final TicketMapper ticketMapper;

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary(String actorEmail) {

        User actor = userRepository.findByEmail(actorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        UUID creatorId = isAgent(actor) ? null : actor.getId();

        Map<TicketStatus, Long> byStatus = countByStatus(creatorId);

        Map<TicketPriority, Long> byPriority = countByPriority(creatorId);

        List<CategoryTicketCount> byCategory = countByCategory(creatorId);

        return new DashboardSummaryResponse(
                countTickets(creatorId),
                byStatus.getOrDefault(TicketStatus.OPEN, 0L),
                byStatus.getOrDefault(TicketStatus.IN_PROGRESS, 0L),
                byStatus.getOrDefault(TicketStatus.RESOLVED, 0L),
                byStatus.getOrDefault(TicketStatus.CLOSED, 0L),
                countUnassigned(creatorId),
                countSlaBreached(creatorId),
                averageResolutionHours(creatorId),
                toStatusCounts(byStatus),
                toPriorityCounts(byPriority),
                byCategory,
                recentTickets(creatorId)
        );
    }

    private long countTickets(UUID creatorId) {

        return creatorId == null
                ? ticketRepository.count()
                : ticketRepository.countByCreatedById(creatorId);
    }

    private long countUnassigned(UUID creatorId) {

        return creatorId == null
                ? ticketRepository.countByAssignedToIsNull()
                : ticketRepository.countByCreatedByIdAndAssignedToIsNull(creatorId);
    }

    private long countSlaBreached(UUID creatorId) {

        return creatorId == null
                ? ticketRepository.countBySlaBreachedTrueAndStatusNotIn(CLOSED_STATES)
                : ticketRepository.countByCreatedByIdAndSlaBreachedTrueAndStatusNotIn(
                        creatorId, CLOSED_STATES);
    }

    private List<TicketResponse> recentTickets(UUID creatorId) {

        List<Ticket> tickets = creatorId == null
                ? ticketRepository.findTop5ByOrderByCreatedAtDesc()
                : ticketRepository.findTop5ByCreatedByIdOrderByCreatedAtDesc(creatorId);

        return tickets.stream()
                .map(ticketMapper::toResponse)
                .toList();
    }

    private Map<TicketStatus, Long> countByStatus(UUID creatorId) {

        Map<TicketStatus, Long> counts = new HashMap<>();

        List<Object[]> rows = creatorId == null
                ? ticketRepository.countGroupByStatus()
                : ticketRepository.countGroupByStatusForCreator(creatorId);

        rows.forEach(row -> {

            TicketStatus status = (TicketStatus) row[0];

            Long count = (Long) row[1];

            counts.put(status, count);
        });

        return counts;
    }

    private Map<TicketPriority, Long> countByPriority(UUID creatorId) {

        Map<TicketPriority, Long> counts = new HashMap<>();

        List<Object[]> rows = creatorId == null
                ? ticketRepository.countGroupByPriority()
                : ticketRepository.countGroupByPriorityForCreator(creatorId);

        rows.forEach(row -> {

            TicketPriority priority = (TicketPriority) row[0];

            Long count = (Long) row[1];

            counts.put(priority, count);
        });

        return counts;
    }

    private List<CategoryTicketCount> countByCategory(UUID creatorId) {

        List<Object[]> rows = creatorId == null
                ? ticketRepository.countGroupByCategoryName()
                : ticketRepository.countGroupByCategoryNameForCreator(creatorId);

        return rows.stream()
                .map(row -> new CategoryTicketCount((String) row[0], (Long) row[1]))
                .toList();
    }

    private List<StatusCount> toStatusCounts(Map<TicketStatus, Long> counts) {

        List<StatusCount> result = new ArrayList<>();

        for (TicketStatus status : TicketStatus.values()) {
            result.add(new StatusCount(status, counts.getOrDefault(status, 0L)));
        }

        return result;
    }

    private List<PriorityCount> toPriorityCounts(Map<TicketPriority, Long> counts) {

        List<PriorityCount> result = new ArrayList<>();

        for (TicketPriority priority : TicketPriority.values()) {
            result.add(new PriorityCount(priority, counts.getOrDefault(priority, 0L)));
        }

        return result;
    }

    private Double averageResolutionHours(UUID creatorId) {

        List<Object[]> windows = creatorId == null
                ? ticketRepository.findResolutionWindows()
                : ticketRepository.findResolutionWindowsForCreator(creatorId);

        if (windows.isEmpty()) {
            return null;
        }

        double totalSeconds = windows.stream()
                .mapToDouble(row -> Duration.between(
                        (LocalDateTime) row[0],
                        (LocalDateTime) row[1]).toSeconds())
                .sum();

        return totalSeconds / windows.size() / 3600.0;
    }

    private boolean isAgent(User user) {

        return user.getRoles().stream().anyMatch(role ->
                role.getName().equals(ROLE_AGENT) || role.getName().equals(ROLE_ADMIN));
    }

}
