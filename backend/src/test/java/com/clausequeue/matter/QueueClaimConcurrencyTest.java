package com.clausequeue.matter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The audit's named concurrency test (stack audit 4.20): two workers race to
 * claim from a queue holding exactly one matter. SKIP LOCKED must hand the
 * matter to exactly one of them; the other sees an empty queue.
 */
@SpringBootTest
@ActiveProfiles("test")
class QueueClaimConcurrencyTest {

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

    private void authenticateAs(String username, String role) {
        var auth = new UsernamePasswordAuthenticationToken(
                username, "n/a", List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void twoWorkersOneMatterExactlyOneClaim() throws Exception {
        authenticateAs("intake", "INTAKE");
        Matter matter = queue.submit("Vendor MSA review", "CONTRACT", "Renewal redlines", "intake");
        SecurityContextHolder.clearContext();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Optional<Matter>> first = pool.submit(() -> {
                authenticateAs("reviewer-a", "REVIEWER");
                start.await();
                try {
                    return queue.claimNext("reviewer-a");
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
            Future<Optional<Matter>> second = pool.submit(() -> {
                authenticateAs("reviewer-b", "REVIEWER");
                start.await();
                try {
                    return queue.claimNext("reviewer-b");
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
            start.countDown();

            Optional<Matter> a = first.get(30, TimeUnit.SECONDS);
            Optional<Matter> b = second.get(30, TimeUnit.SECONDS);

            int claimed = (a.isPresent() ? 1 : 0) + (b.isPresent() ? 1 : 0);
            assertEquals(1, claimed, "exactly one worker may claim the single queued matter");
            Matter winner = a.isPresent() ? a.get() : b.get();
            assertEquals(matter.getId(), winner.getId());
            assertEquals(MatterState.CLAIMED, matters.findById(matter.getId()).orElseThrow().getState());
            assertEquals(1, audit.countByMatterIdAndAction(matter.getId(), "CLAIM"),
                    "exactly one CLAIM audit row may exist");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void claimOnEmptyQueueReturnsEmpty() {
        authenticateAs("reviewer", "REVIEWER");
        assertTrue(queue.claimNext("reviewer").isEmpty());
    }
}
