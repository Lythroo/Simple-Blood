package com.simpleblood.api.event;

import com.simpleblood.addon.AddonCode;
import com.simpleblood.addon.Registrations;
import com.simpleblood.api.Registration;

import java.util.function.Consumer;

/** A moment other mods can listen to. All of them are in {@link BloodEvents}. */
public final class BloodEvent<T> {

    private final String name;
    private final Registrations<Consumer<T>> listeners = new Registrations<>();

    BloodEvent(String name) {
        this.name = name;
    }

    /**
     * Calls {@code listener} each time this happens, on the render thread. If it throws, it is named
     * in the log and not called again.
     */
    public Registration register(Consumer<T> listener) {
        return listeners.add(listener);
    }

    /** Internal: whether anyone listens. */
    public boolean wanted() {
        return !listeners.isEmpty();
    }

    /** Internal: tells every listener. */
    public void post(T event) {
        for (Consumer<T> listener : listeners) {
            AddonCode.run(listener, name, () -> listener.accept(event));
        }
    }
}
