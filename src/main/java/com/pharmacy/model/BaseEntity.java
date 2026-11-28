package com.pharmacy.model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Abstract base entity providing common identity and status fields.
 * Demonstrates abstraction, inheritance, and encapsulation as taught in Unit 1.
 */
public abstract class BaseEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    private long id;
    private boolean active;

    public BaseEntity() {
        this(0, true);
    }

    public BaseEntity(long id, boolean active) {
        this.id = id;
        this.active = active;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    // Backward-compatible record-style accessors
    public long id() { return getId(); }
    public boolean active() { return isActive(); }

    /**
     * Polymorphic summary method implemented by each entity type.
     */
    public abstract String getDisplaySummary();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BaseEntity that = (BaseEntity) o;
        return id != 0 && id == that.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
