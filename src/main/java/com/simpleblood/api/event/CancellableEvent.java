package com.simpleblood.api.event;

/** An event that a listener can stop. The other listeners still hear of it. */
public abstract class CancellableEvent {

    private boolean cancelled;

    CancellableEvent() {}

    public final void cancel() {
        cancelled = true;
    }

    public final boolean isCancelled() {
        return cancelled;
    }
}
