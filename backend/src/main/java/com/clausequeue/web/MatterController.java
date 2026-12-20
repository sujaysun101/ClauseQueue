package com.clausequeue.web;

import com.clausequeue.matter.AuditEntry;
import com.clausequeue.matter.Matter;
import com.clausequeue.matter.MatterState;
import com.clausequeue.matter.QueueService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * Small REST surface for integrations. The primary interface is the
 * server-rendered queue pages; this API exists so other systems can submit
 * matters and read state. Errors use RFC 9457 problem+json.
 */
@RestController
@RequestMapping("/api")
public class MatterController {

    private final QueueService queue;

    public MatterController(QueueService queue) {
        this.queue = queue;
    }

    public record SubmitRequest(
            @NotBlank @Size(max = 300) String title,
            @NotBlank @Size(max = 100) String matterType,
            String details) {
    }

    public record TransitionRequest(@NotBlank String action) {
    }

    public record MatterView(
            Long id,
            String title,
            String matterType,
            String details,
            MatterState state,
            String claimedBy,
            Instant claimedAt,
            Instant createdAt,
            Instant updatedAt) {

        static MatterView of(Matter m) {
            return new MatterView(m.getId(), m.getTitle(), m.getMatterType(), m.getDetails(),
                    m.getState(), m.getClaimedBy(), m.getClaimedAt(), m.getCreatedAt(), m.getUpdatedAt());
        }
    }

    public record AuditView(String actor, String action, MatterState fromState, MatterState toState, Instant at) {

        static AuditView of(AuditEntry e) {
            return new AuditView(e.getActor(), e.getAction(), e.getFromState(), e.getToState(), e.getAt());
        }
    }

    @PostMapping("/matters")
    public ResponseEntity<MatterView> submit(@Valid @RequestBody SubmitRequest request, Authentication auth) {
        Matter matter = queue.submit(request.title(), request.matterType(), request.details(), auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(MatterView.of(matter));
    }

    @GetMapping("/matters/{id}")
    public MatterView get(@PathVariable Long id) {
        return MatterView.of(queue.get(id));
    }

    @GetMapping("/matters")
    public List<MatterView> byState(@RequestParam(defaultValue = "QUEUED") MatterState state) {
        return queue.byState(state).stream().map(MatterView::of).toList();
    }

    @GetMapping("/matters/{id}/audit")
    public List<AuditView> audit(@PathVariable Long id) {
        return queue.auditTrail(id).stream().map(AuditView::of).toList();
    }

    @PostMapping("/queue/claim")
    public ResponseEntity<MatterView> claim(Authentication auth) {
        return queue.claimNext(auth.getName())
                .map(m -> ResponseEntity.ok(MatterView.of(m)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/matters/{id}/transitions")
    public MatterView transition(@PathVariable Long id, @Valid @RequestBody TransitionRequest request,
                                 Authentication auth) {
        Matter matter = switch (request.action()) {
            case "BEGIN_REVIEW" -> queue.beginReview(id, auth.getName());
            case "RETURN" -> queue.returnToQueue(id, auth.getName());
            case "APPROVE" -> queue.approve(id, auth.getName());
            case "REJECT" -> queue.reject(id, auth.getName());
            default -> throw new IllegalArgumentException("Unknown action: " + request.action());
        };
        return MatterView.of(matter);
    }
}
