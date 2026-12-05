package com.cat.wom.application.event;

import com.cat.wom.application.audit.AuditService;
import com.cat.wom.application.exception.NotFoundException;
import com.cat.wom.application.exception.PlaceholderActionException;
import com.cat.wom.application.port.NormalisedEventRepository;
import com.cat.wom.application.security.MenuIds;
import com.cat.wom.application.security.PermissionService;
import com.cat.wom.domain.audit.AuditAction;
import com.cat.wom.domain.audit.AuditOutcome;
import com.cat.wom.domain.event.NormalisedEvent;
import com.cat.wom.domain.security.Permission;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * ReOrder / Go Next Step / Recallback / SY Fix are approved placeholders. This
 * service records the attempt for audit and then refuses with
 * {@link PlaceholderActionException}; it performs no state change, queue publish or
 * integration call.
 */
@Service
public class EventActionService {

    private final NormalisedEventRepository events;
    private final PermissionService permissions;
    private final AuditService audit;

    public EventActionService(NormalisedEventRepository events, PermissionService permissions, AuditService audit) {
        this.events = events;
        this.permissions = permissions;
        this.audit = audit;
    }

    @Transactional
    public void requestPlaceholderAction(long normalisedEventId, String rawAction) {
        String action = normalise(rawAction);
        permissions.require(MenuIds.EVENT_INFO, Permission.UPDATE);
        NormalisedEvent event = events.findById(normalisedEventId)
                .orElseThrow(() -> new NotFoundException("Normalised event", normalisedEventId));
        audit.record(
                AuditAction.PLACEHOLDER_ACTION,
                "event",
                "NormalisedEvent",
                normalisedEventId,
                AuditOutcome.PLACEHOLDER,
                "eventClass=" + event.eventClassCode(),
                "action=" + action + " (placeholder, no state change)");
        throw new PlaceholderActionException(action);
    }

    private static String normalise(String action) {
        if (action == null) {
            return "UNKNOWN";
        }
        return switch (action.trim().toUpperCase(Locale.ROOT)) {
            case "REORDER", "RE_ORDER", "RE-ORDER" -> "ReOrder";
            case "GO_NEXT_STEP", "GO-NEXT-STEP" -> "Go Next Step";
            case "RECALLBACK", "RECALL_BACK" -> "Recallback";
            case "SY_FIX", "SY-FIX" -> "SY Fix";
            default -> "UNKNOWN";
        };
    }
}
