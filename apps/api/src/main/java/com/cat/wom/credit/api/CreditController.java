package com.cat.wom.credit.api;

import com.cat.wom.credit.application.CreditApplicationService;
import com.cat.wom.credit.application.CreditApplicationService.CreateCreditCommand;
import com.cat.wom.credit.application.CreditApplicationService.UpdateCreditCommand;
import com.cat.wom.credit.domain.Actor;
import com.cat.wom.credit.domain.CreditAuditEntry;
import com.cat.wom.credit.domain.CreditRecord;
import com.cat.wom.credit.domain.CreditSearchCriteria;
import com.cat.wom.credit.domain.CreditStatus;
import com.cat.wom.credit.domain.PageResult;
import com.cat.wom.shared.auth.AuthInterceptor;
import com.cat.wom.shared.auth.AuthenticatedUser;
import com.cat.wom.shared.auth.RequireRole;
import com.cat.wom.shared.auth.Role;
import com.cat.wom.shared.error.ConflictException;
import com.cat.wom.shared.web.CorrelationIdFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/credit-records")
@Tag(name = "Credit records", description = "New POC internal contract, not a legacy API")
public class CreditController {

    private final CreditApplicationService creditService;

    public CreditController(CreditApplicationService creditService) {
        this.creditService = creditService;
    }

    @GetMapping
    @Operation(summary = "Search credit records with pagination, sorting and field filters")
    public PageResponse<CreditResponse> search(
            @RequestParam(required = false) String identity,
            @RequestParam(required = false) String customerName,
            @RequestParam(required = false) String creditLimitType,
            @RequestParam(required = false) CreditStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sort,
            @RequestParam(defaultValue = "desc") String direction) {

        boolean ascending = switch (direction.toLowerCase(Locale.ROOT)) {
            case "asc" -> true;
            case "desc" -> false;
            default -> throw new IllegalArgumentException("direction must be asc or desc");
        };
        CreditSearchCriteria criteria = new CreditSearchCriteria(identity, customerName, creditLimitType, status,
                page, size, sort, ascending);
        return toPage(creditService.search(criteria));
    }

    @GetMapping("/{id}")
    public CreditResponse get(@PathVariable long id) {
        return toResponse(creditService.get(id));
    }

    @PostMapping
    @RequireRole(Role.OPERATOR)
    @Operation(summary = "Create a credit record (OPERATOR only)")
    public ResponseEntity<CreditResponse> create(
            @Valid @RequestBody CreateCreditRequest request,
            @RequestAttribute(AuthInterceptor.USER_ATTRIBUTE) AuthenticatedUser user,
            @RequestAttribute(CorrelationIdFilter.ATTRIBUTE) String correlationId) {

        CreditRecord created = creditService.create(new CreateCreditCommand(request.primaryIdentity(),
                request.customerName(), request.creditLimitType(), request.autoLimit(), request.fixLimit(),
                request.tempLimit(), request.effectiveStart(), request.effectiveEnd()), actor(user),
                correlationId);
        return ResponseEntity.created(URI.create("/api/v1/credit-records/" + created.id()))
                .body(toResponse(created));
    }

    @PutMapping("/{id}")
    @RequireRole(Role.OPERATOR)
    @Operation(summary = "Update a credit record with optimistic concurrency (OPERATOR only)")
    public CreditResponse update(
            @PathVariable long id,
            @RequestHeader(name = "If-Match", required = false) String ifMatch,
            @Valid @RequestBody UpdateCreditRequest request,
            @RequestAttribute(AuthInterceptor.USER_ATTRIBUTE) AuthenticatedUser user,
            @RequestAttribute(CorrelationIdFilter.ATTRIBUTE) String correlationId) {

        if (ifMatch != null && parseVersion(ifMatch) != request.version()) {
            throw new ConflictException("If-Match version does not match the submitted version");
        }

        CreditRecord updated = creditService.update(id, new UpdateCreditCommand(request.version(),
                request.primaryIdentity(), request.customerName(), request.creditLimitType(), request.autoLimit(),
                request.fixLimit(), request.tempLimit(), request.effectiveStart(), request.effectiveEnd()),
                actor(user), correlationId);
        return toResponse(updated);
    }

    @PostMapping("/{id}/deactivate")
    @RequireRole(Role.OPERATOR)
    @Operation(summary = "Soft-deactivate a credit record (OPERATOR only). Hard delete is not implemented.")
    public CreditResponse deactivate(
            @PathVariable long id,
            @RequestAttribute(AuthInterceptor.USER_ATTRIBUTE) AuthenticatedUser user,
            @RequestAttribute(CorrelationIdFilter.ATTRIBUTE) String correlationId) {
        return toResponse(creditService.deactivate(id, actor(user), correlationId));
    }

    @GetMapping("/{id}/audit")
    @Operation(summary = "Read the immutable audit history of a credit record")
    public List<AuditResponse> audit(@PathVariable long id) {
        return creditService.auditHistory(id).stream().map(CreditController::toResponse).toList();
    }

    private static Actor actor(AuthenticatedUser user) {
        return new Actor(user.username(), user.displayName());
    }

    private static int parseVersion(String ifMatch) {
        String normalized = ifMatch.trim();
        if (normalized.startsWith("\"") && normalized.endsWith("\"") && normalized.length() > 1) {
            normalized = normalized.substring(1, normalized.length() - 1);
        }
        try {
            return Integer.parseInt(normalized);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("If-Match must contain a numeric version");
        }
    }

    private static CreditResponse toResponse(CreditRecord record) {
        return new CreditResponse(record.id(), record.primaryIdentity(), record.customerName(),
                record.creditLimitType(), record.autoLimit(), record.fixLimit(), record.tempLimit(),
                record.effectiveStart(), record.effectiveEnd(), record.status().name(), record.dataOrigin().name(),
                record.version(), record.createdBy(), record.createdAt(), record.updatedBy(), record.updatedAt());
    }

    private static PageResponse<CreditResponse> toPage(PageResult<CreditRecord> page) {
        return new PageResponse<>(page.items().stream().map(CreditController::toResponse).toList(), page.page(),
                page.size(), page.totalElements(), page.totalPages());
    }

    private static AuditResponse toResponse(CreditAuditEntry entry) {
        return new AuditResponse(entry.auditId(), entry.action().name(), entry.actorId(), entry.actorName(),
                entry.createdAt(), entry.correlationId(), entry.beforeValues(), entry.afterValues());
    }

    /**
     * Only technical constraints evidenced by legacy column definitions are validated. No business
     * rule is enforced (no amount sign, period ordering, type enum, limit priority).
     */
    public record CreateCreditRequest(
            @NotBlank @Size(max = 50) String primaryIdentity,
            @Size(max = 255) String customerName,
            @Size(max = 50) String creditLimitType,
            @Digits(integer = 15, fraction = 2) BigDecimal autoLimit,
            @Digits(integer = 15, fraction = 2) BigDecimal fixLimit,
            @Digits(integer = 15, fraction = 2) BigDecimal tempLimit,
            LocalDate effectiveStart,
            LocalDate effectiveEnd) {
    }

    public record UpdateCreditRequest(
            @NotNull Integer version,
            @NotBlank @Size(max = 50) String primaryIdentity,
            @Size(max = 255) String customerName,
            @Size(max = 50) String creditLimitType,
            @Digits(integer = 15, fraction = 2) BigDecimal autoLimit,
            @Digits(integer = 15, fraction = 2) BigDecimal fixLimit,
            @Digits(integer = 15, fraction = 2) BigDecimal tempLimit,
            LocalDate effectiveStart,
            LocalDate effectiveEnd) {
    }

    public record CreditResponse(Long id, String primaryIdentity, String customerName, String creditLimitType,
            BigDecimal autoLimit, BigDecimal fixLimit, BigDecimal tempLimit, LocalDate effectiveStart,
            LocalDate effectiveEnd, String status, String dataOrigin, int version, String createdBy,
            LocalDateTime createdAt, String updatedBy, LocalDateTime updatedAt) {
    }

    public record AuditResponse(long auditId, String action, String actorId, String actorName,
            LocalDateTime timestamp, String correlationId, Map<String, Object> beforeValues,
            Map<String, Object> afterValues) {
    }

    public record PageResponse<T>(List<T> items, int page, int size, long totalElements, int totalPages) {
    }
}
