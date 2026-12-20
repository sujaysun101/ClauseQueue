package com.clausequeue.matter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * One row per state transition, written in the same transaction as the
 * transition itself. Append-only: nothing in the codebase updates or deletes
 * audit rows.
 */
@Entity
@Table(name = "audit_log")
public class AuditEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "matter_id", nullable = false)
    private Long matterId;

    @Column(nullable = false, length = 100)
    private String actor;

    @Column(nullable = false, length = 40)
    private String action;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_state", length = 20)
    private MatterState fromState;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_state", nullable = false, length = 20)
    private MatterState toState;

    @Column(nullable = false)
    private Instant at;

    protected AuditEntry() {
    }

    public AuditEntry(Long matterId, String actor, String action, MatterState fromState, MatterState toState) {
        this.matterId = matterId;
        this.actor = actor;
        this.action = action;
        this.fromState = fromState;
        this.toState = toState;
        this.at = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getMatterId() {
        return matterId;
    }

    public String getActor() {
        return actor;
    }

    public String getAction() {
        return action;
    }

    public MatterState getFromState() {
        return fromState;
    }

    public MatterState getToState() {
        return toState;
    }

    public Instant getAt() {
        return at;
    }
}
