package com.simpleblood.api;

/** The shape of a wound: how blood flies out of it and what it leaves on the body. */
public enum Wound {
    /** A wide, flat sweep of blood. Swords, knives, claws. */
    BLADE,
    /** Fewer, heavier drops. */
    AXE,
    /** A stain and a shockwave on the ground. Hammers and clubs. */
    MACE,
    /** A thin jet that goes through. Arrows and bullets. */
    ARROW,
    /** Runs the body through: blood on both sides. */
    SPEAR,
    /** A plain splash. Fists and everything without a shape of its own. */
    FIST,
    /** Thrown away from the blast. Items can't make this one. */
    EXPLOSION,
    /** Splashes out over the ground. Items can't make this one. */
    FALL
}
