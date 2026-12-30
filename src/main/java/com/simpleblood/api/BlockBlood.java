package com.simpleblood.api;

/** What a block does with blood that lands on it. */
public enum BlockBlood {
    /** Blood stays on it, as on any block. */
    STAINS,
    /** Blood never sticks to it. */
    NO_BLOOD,
    /** Blood goes in and leaves no trace, like a sponge. */
    SOAKS_UP,
    /** Blood lands on it, then rinses off within a few seconds. */
    WASHES_OFF
}
