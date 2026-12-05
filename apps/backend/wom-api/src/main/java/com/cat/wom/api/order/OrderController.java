package com.cat.wom.api.order;

import com.cat.wom.api.web.PageResponse;
import com.cat.wom.application.order.OrderQueryService;
import com.cat.wom.application.order.OrderSubmission;
import com.cat.wom.application.order.OrderSubmissionService;
import com.cat.wom.application.order.SubmitOrderCommand;
import com.cat.wom.application.port.OrderRepository;
import com.cat.wom.domain.order.IntegrationAttempt;
import com.cat.wom.domain.order.Order;
import com.cat.wom.domain.order.OrderItem;
import com.cat.wom.domain.order.OrderStep;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * POC order visibility API.
 *
 * <p>These endpoints are technical POC APIs, not legacy SOAP contracts. They are
 * read-only except {@link #submit}, which records an order locally and lets the
 * mock pipeline pick it up; it never calls an external system synchronously.
 */
@RestController
@RequestMapping("/api/ui/v1/orders")
public class OrderController {

    private final OrderQueryService queries;
    private final OrderSubmissionService submissions;
    private final MeterRegistry meters;

    public OrderController(OrderQueryService queries, OrderSubmissionService submissions, MeterRegistry meters) {
        this.queries = queries;
        this.submissions = submissions;
        this.meters = meters;
    }

    @GetMapping
    public PageResponse<OrderRow> search(@RequestParam(required = false) String correlationId,
                                         @RequestParam(required = false) String idempotencyKey,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        PageResult<Order> result = queries.search(
                new OrderRepository.OrderSearchCriteria(correlationId, idempotencyKey, status),
                PageRequest.of(page, size, null, null));
        return new PageResponse<>(result.items().stream().map(OrderRow::from).toList(), result.total(),
                result.page(), result.size());
    }

    @GetMapping("/{orderId}")
    public OrderDetail detail(@PathVariable long orderId) {
        return OrderDetail.from(queries.detail(orderId));
    }

    @GetMapping("/{orderId}/items")
    public List<ItemRow> items(@PathVariable long orderId) {
        return queries.items(orderId).stream().map(ItemRow::from).toList();
    }

    @GetMapping("/{orderId}/steps")
    public List<StepRow> steps(@PathVariable long orderId) {
        return queries.steps(orderId).stream().map(StepRow::from).toList();
    }

    @GetMapping("/{orderId}/attempts")
    public List<AttemptRow> attempts(@PathVariable long orderId) {
        return queries.attempts(orderId).stream().map(AttemptRow::from).toList();
    }

    @GetMapping("/outbox/summary")
    public OrderQueryService.OutboxSummary outboxSummary() {
        return queries.outboxSummary();
    }

    /** POC-only submission: persists the order and its outbox intent atomically. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubmitResponse submit(@Valid @RequestBody SubmitRequest request) {
        OrderSubmission submission = submissions.submit(new SubmitOrderCommand(
                request.sourceSystem(), request.businessCode(), request.callType(), request.idempotencyKey(),
                request.correlationId(),
                request.items().stream()
                        .map(item -> new SubmitOrderCommand.Item(item.itemType(), item.legacyItemId(),
                                item.steps().stream()
                                        .map(step -> new SubmitOrderCommand.Step(
                                                SubmitOrderCommand.TargetSystem.valueOf(step.targetSystem()),
                                                step.operation()))
                                        .toList()))
                        .toList()));
        meters.counter(submission.duplicate() ? "wom.orders.duplicate_submission" : "wom.orders.received")
                .increment();
        return new SubmitResponse(submission.order().orderId(), submission.order().correlationId(),
                submission.duplicate());
    }

    public record SubmitRequest(@NotBlank String sourceSystem, String businessCode, @NotBlank String callType,
                                String idempotencyKey, String correlationId,
                                @NotEmpty List<@Valid SubmitItem> items) {
    }

    public record SubmitItem(@NotBlank String itemType, Long legacyItemId,
                             @NotEmpty List<@Valid SubmitStep> steps) {
    }

    public record SubmitStep(@NotBlank String targetSystem, @NotBlank String operation) {
    }

    public record SubmitResponse(long orderId, String correlationId, boolean duplicate) {
    }

    public record OrderRow(long orderId, String correlationId, String idempotencyKey, String sourceSystem,
                           String businessCode, String callType, String status, Instant submittedAt,
                           Instant updatedAt, int itemCount) {
        static OrderRow from(Order order) {
            return new OrderRow(order.orderId(), order.correlationId(), order.idempotencyKey(),
                    order.sourceSystem(), order.businessCode(), order.callType(), order.status().name(),
                    order.submittedAt(), order.updatedAt(), order.items().size());
        }
    }

    public record OrderDetail(long orderId, String correlationId, String idempotencyKey, String sourceSystem,
                              String businessCode, String callType, String status, long version,
                              Instant submittedAt, Instant updatedAt, List<ItemRow> items) {
        static OrderDetail from(Order order) {
            return new OrderDetail(order.orderId(), order.correlationId(), order.idempotencyKey(),
                    order.sourceSystem(), order.businessCode(), order.callType(), order.status().name(),
                    order.version(), order.submittedAt(), order.updatedAt(),
                    order.items().stream().map(ItemRow::from).toList());
        }
    }

    public record ItemRow(long orderItemId, String itemType, Long legacyItemId, int sequence, String status,
                          String externalReference, List<StepRow> steps) {
        static ItemRow from(OrderItem item) {
            return new ItemRow(item.orderItemId(), item.itemType(), item.legacyItemId(), item.sequence(),
                    item.status().name(), item.externalReference(),
                    item.steps().stream().map(StepRow::from).toList());
        }
    }

    public record StepRow(long orderStepId, int sequence, String targetSystem, String operation, String status,
                          int attemptCount, String lastErrorCode) {
        static StepRow from(OrderStep step) {
            return new StepRow(step.orderStepId(), step.sequence(), step.targetSystem(), step.operation(),
                    step.status().name(), step.attemptCount(), step.lastErrorCode());
        }
    }

    public record AttemptRow(long attemptId, long orderStepId, int attemptNo, Instant startedAt,
                             Instant finishedAt, String outcome, String errorCode) {
        static AttemptRow from(IntegrationAttempt attempt) {
            return new AttemptRow(attempt.attemptId(), attempt.orderStepId(), attempt.attemptNo(),
                    attempt.startedAt(), attempt.finishedAt(), attempt.outcome().name(),
                    attempt.errorCode());
        }
    }
}
