package com.simpleblood.addon;

import com.simpleblood.HitContext.Weapon;
import com.simpleblood.api.Wound;

/** Internal: the wounds of the API, in Simple Blood's own words. */
public final class Wounds {

    private Wounds() {}

    public static Weapon weapon(Wound wound) {
        return switch (wound) {
            case BLADE -> Weapon.BLADE;
            case AXE -> Weapon.AXE;
            case MACE -> Weapon.MACE;
            case ARROW -> Weapon.ARROW;
            case SPEAR -> Weapon.SPEAR;
            case FIST -> Weapon.OTHER;
            case EXPLOSION -> Weapon.EXPLOSION;
            case FALL -> Weapon.FALL;
        };
    }

    public static Wound wound(Weapon weapon) {
        return switch (weapon) {
            case BLADE -> Wound.BLADE;
            case AXE -> Wound.AXE;
            case MACE -> Wound.MACE;
            case ARROW -> Wound.ARROW;
            case SPEAR -> Wound.SPEAR;
            case EXPLOSION -> Wound.EXPLOSION;
            case FALL -> Wound.FALL;
            case OTHER, NONE -> Wound.FIST;
        };
    }
}
