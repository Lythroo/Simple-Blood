package com.simpleblood.api;

/** What a {@code register} call hands back. Keep it only if you want to take the registration back later. */
@FunctionalInterface
public interface Registration {

    /** Takes it back. Calling it again does nothing. */
    void remove();
}
