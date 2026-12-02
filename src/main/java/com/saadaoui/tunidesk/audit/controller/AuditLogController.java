package com.saadaoui.tunidesk.audit.controller;

import com.saadaoui.tunidesk.audit.dto.AuditLogResponse;
import com.saadaoui.tunidesk.audit.service.AuditLogService;
import com.saadaoui.tunidesk.web.Pageables;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private static final Set<String> SORTABLE_FIELDS = Set.of(
            "createdAt", "action", "entityType", "performedBy");

    private final AuditLogService auditLogService;

    @GetMapping
    public Page<AuditLogResponse> getAll(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        return auditLogService.getAll(search, createPageable(page, size, sortBy, direction));
    }

    private Pageable createPageable(int page, int size, String sortBy, String direction) {

        return Pageables.create(page, size, sortBy, direction, SORTABLE_FIELDS);
    }

}
