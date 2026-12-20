package com.clausequeue.matter;

/**
 * Lifecycle of a matter in the queue.
 *
 * QUEUED -> CLAIMED -> IN_REVIEW -> APPROVED or REJECTED.
 * A claimed or in-review matter can be RETURNED to QUEUED by its reviewer.
 */
public enum MatterState {
    QUEUED,
    CLAIMED,
    IN_REVIEW,
    APPROVED,
    REJECTED
}
