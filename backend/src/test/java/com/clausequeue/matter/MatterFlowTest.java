package com.clausequeue.matter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** State machine, role checks, and the audit trail, end to end. */
@SpringBootTest
@ActiveProfiles("test")
class MatterFlowTest {

    @Autowired
    private QueueService queue;

    @Autowired
    private MatterRepository matters;

    @Autowired
    private AuditRepository audit;

    @BeforeEach
    void clean() {
        audit.deleteAll();
        matters.deleteAll();
    }

    @Test
    @WithMockUser(username = "intake", roles = "INTAKE")
    void intakeSubmitsToQueue() {
        Matter m = queue.submit("NDA review", "NDA", null, "intake");
        assertEquals(MatterState.QUEUED, m.getState());
        assertEquals(1, audit.countByMatterIdAndAction(m.getId(), "SUBMIT"));
    }

    @Test
    void intakeRoleCannotClaim() {
        assertThrows(AccessDeniedException.class, () -> {
            try (var ignored = useRole("intake", "INTAKE")) {
                queue.claimNext("intake");
            }
        });
    }

    @Test
    void fullFlowSubmitClaimReviewApproveWithAudit() {
        Long id;
        try (var ignored = useRole("intake", "INTAKE")) {
            id = queue.submit("DPA review", "DPA", "EU addendum", "intake").getId();
        }
        try (var ignored = useRole("reviewer", "REVIEWER")) {
            Matter claimed = queue.claimNext("reviewer").orElseThrow();
            assertEquals(id, claimed.getId());
            queue.beginReview(id, "reviewer");
        }
        try (var ignored = useRole("approver", "APPROVER")) {
            Matter approved = queue.approve(id, "approver");
            assertEquals(MatterState.APPROVED, approved.getState());
        }
        List<AuditEntry> trail;
        try (var ignored = useRole("approver", "APPROVER")) {
            trail = queue.auditTrail(id);
        }
        assertEquals(List.of("SUBMIT", "CLAIM", "BEGIN_REVIEW", "APPROVE"),
                trail.stream().map(AuditEntry::getAction).toList());
    }

    @Test
    void approvingAQueuedMatterIsRefused() {
        Long id;
        try (var ignored = useRole("intake", "INTAKE")) {
            id = queue.submit("MSA review", "CONTRACT", null, "intake").getId();
        }
        try (var ignored = useRole("approver", "APPROVER")) {
            assertThrows(InvalidTransitionException.class, () -> queue.approve(id, "approver"));
        }
        assertEquals(MatterState.QUEUED, matters.findById(id).orElseThrow().getState());
    }

    @Test
    void anotherReviewerCannotBeginReviewOnAClaimedMatter() {
        Long id;
        try (var ignored = useRole("intake", "INTAKE")) {
            id = queue.submit("SOW review", "SOW", null, "intake").getId();
        }
        try (var ignored = useRole("reviewer-a", "REVIEWER")) {
            queue.claimNext("reviewer-a");
        }
        try (var ignored = useRole("reviewer-b", "REVIEWER")) {
            assertThrows(InvalidTransitionException.class, () -> queue.beginReview(id, "reviewer-b"));
        }
    }

    @Test
    void returnToQueueClearsTheClaim() {
        Long id;
        try (var ignored = useRole("intake", "INTAKE")) {
            id = queue.submit("Policy review", "POLICY", null, "intake").getId();
        }
        try (var ignored = useRole("reviewer", "REVIEWER")) {
            queue.claimNext("reviewer");
            Matter returned = queue.returnToQueue(id, "reviewer");
            assertEquals(MatterState.QUEUED, returned.getState());
            assertNull(returned.getClaimedBy());
        }
        // Someone else can now pick it up.
        try (var ignored = useRole("reviewer-b", "REVIEWER")) {
            assertEquals(id, queue.claimNext("reviewer-b").orElseThrow().getId());
        }
    }

    @Test
    void reviewerCannotApprove() {
        Long id;
        try (var ignored = useRole("intake", "INTAKE")) {
            id = queue.submit("BA review", "CONTRACT", null, "intake").getId();
        }
        try (var ignored = useRole("reviewer", "REVIEWER")) {
            queue.claimNext("reviewer");
            queue.beginReview(id, "reviewer");
            assertThrows(AccessDeniedException.class, () -> queue.approve(id, "reviewer"));
        }
    }

    /** Sets a one-role security context for the try block and clears it after. */
    private RoleContext useRole(String username, String role) {
        var auth = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                username, "n/a",
                List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + role)));
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);
        return new RoleContext();
    }

    private static final class RoleContext implements AutoCloseable {
        @Override
        public void close() {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
    }
}
