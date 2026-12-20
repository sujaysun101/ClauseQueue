package com.clausequeue.matter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * The durable queue core. Every public method is one transaction: the state
 * change and its audit row commit together or not at all.
 *
 * Claiming uses SELECT ... FOR UPDATE SKIP LOCKED, so two workers racing for
 * the same matter can never both get it: the loser skips the locked row and
 * takes the next one, or finds the queue empty.
 */
@Service
public class QueueService {

    private final MatterRepository matters;
    private final AuditRepository audit;

    @PersistenceContext
    private EntityManager entityManager;

    public QueueService(MatterRepository matters, AuditRepository audit) {
        this.matters = matters;
        this.audit = audit;
    }

    /** Intake: a new matter enters the back of the queue. */
    @PreAuthorize("hasRole('INTAKE')")
    @Transactional
    public Matter submit(String title, String matterType, String details, String actor) {
        Matter matter = matters.save(new Matter(title, matterType, details));
        audit.save(new AuditEntry(matter.getId(), actor, "SUBMIT", null, MatterState.QUEUED));
        return matter;
    }

    /**
     * Claim the oldest queued matter for this worker. Returns empty when the
     * queue is empty (or everything queued is locked by a concurrent claim).
     */
    @PreAuthorize("hasRole('REVIEWER')")
    @Transactional
    public Optional<Matter> claimNext(String worker) {
        List<Matter> found = entityManager
                .createNativeQuery(
                        "SELECT * FROM matters WHERE state = 'QUEUED' "
                                + "ORDER BY created_at, id FOR UPDATE SKIP LOCKED LIMIT 1",
                        Matter.class)
                .getResultList();
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Matter matter = found.get(0);
        matter.markClaimed(worker);
        matters.save(matter);
        audit.save(new AuditEntry(matter.getId(), worker, "CLAIM", MatterState.QUEUED, MatterState.CLAIMED));
        return Optional.of(matter);
    }

    /** The claiming reviewer starts work: CLAIMED -> IN_REVIEW. */
    @PreAuthorize("hasRole('REVIEWER')")
    @Transactional
    public Matter beginReview(Long matterId, String actor) {
        Matter matter = load(matterId);
        requireClaimer(matter, actor);
        requireState(matter, MatterState.CLAIMED, "begin review");
        matter.moveTo(MatterState.IN_REVIEW);
        audit.save(new AuditEntry(matterId, actor, "BEGIN_REVIEW", MatterState.CLAIMED, MatterState.IN_REVIEW));
        return matters.save(matter);
    }

    /** The claiming reviewer sends the matter back: CLAIMED or IN_REVIEW -> QUEUED. */
    @PreAuthorize("hasRole('REVIEWER')")
    @Transactional
    public Matter returnToQueue(Long matterId, String actor) {
        Matter matter = load(matterId);
        requireClaimer(matter, actor);
        if (matter.getState() != MatterState.CLAIMED && matter.getState() != MatterState.IN_REVIEW) {
            throw new InvalidTransitionException(
                    "Cannot return a matter in state " + matter.getState() + " to the queue");
        }
        MatterState from = matter.getState();
        matter.moveTo(MatterState.QUEUED);
        audit.save(new AuditEntry(matterId, actor, "RETURN", from, MatterState.QUEUED));
        return matters.save(matter);
    }

    /** Approver sign-off: IN_REVIEW -> APPROVED. */
    @PreAuthorize("hasRole('APPROVER')")
    @Transactional
    public Matter approve(Long matterId, String actor) {
        Matter matter = load(matterId);
        requireState(matter, MatterState.IN_REVIEW, "approve");
        matter.moveTo(MatterState.APPROVED);
        audit.save(new AuditEntry(matterId, actor, "APPROVE", MatterState.IN_REVIEW, MatterState.APPROVED));
        return matters.save(matter);
    }

    /** Approver rejection: IN_REVIEW -> REJECTED. */
    @PreAuthorize("hasRole('APPROVER')")
    @Transactional
    public Matter reject(Long matterId, String actor) {
        Matter matter = load(matterId);
        requireState(matter, MatterState.IN_REVIEW, "reject");
        matter.moveTo(MatterState.REJECTED);
        audit.save(new AuditEntry(matterId, actor, "REJECT", MatterState.IN_REVIEW, MatterState.REJECTED));
        return matters.save(matter);
    }

    @Transactional(readOnly = true)
    public Matter get(Long matterId) {
        return load(matterId);
    }

    @Transactional(readOnly = true)
    public List<Matter> byState(MatterState state) {
        return matters.findByStateOrderByCreatedAtAsc(state);
    }

    @Transactional(readOnly = true)
    public List<AuditEntry> auditTrail(Long matterId) {
        load(matterId);
        return audit.findByMatterIdOrderByAtAscIdAsc(matterId);
    }

    private Matter load(Long matterId) {
        return matters.findById(matterId).orElseThrow(() -> new MatterNotFoundException(matterId));
    }

    private void requireState(Matter matter, MatterState expected, String action) {
        if (matter.getState() != expected) {
            throw new InvalidTransitionException(
                    "Cannot " + action + " a matter in state " + matter.getState()
                            + "; it must be " + expected);
        }
    }

    private void requireClaimer(Matter matter, String actor) {
        if (matter.getClaimedBy() != null && !matter.getClaimedBy().equals(actor)) {
            throw new InvalidTransitionException(
                    "Matter " + matter.getId() + " is claimed by " + matter.getClaimedBy()
                            + "; only the claiming reviewer can do this");
        }
    }
}
