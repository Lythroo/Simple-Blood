package com.simpleblood.api.event;

import com.simpleblood.api.BloodType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Blood is about to land on a block. */
public final class LandEvent extends ColoredEvent {

    private final Level level;
    private final BlockPos pos;
    private final Direction face;
    private final Vec3 point;
    private final BloodType type;
    private int amount;

    /** Internal. */
    public LandEvent(Level level, BlockPos pos, Direction face, Vec3 point, int color, int amount, BloodType type) {
        super(color);
        this.level = level;
        this.pos = pos;
        this.face = face;
        this.point = point;
        this.amount = amount;
        this.type = type;
    }

    public Level level() {
        return level;
    }

    public BlockPos pos() {
        return pos;
    }

    public Direction face() {
        return face;
    }

    /** Where exactly, in the world. */
    public Vec3 point() {
        return point;
    }

    /** Which blood type it is, or null for one of the built-in kinds. */
    public BloodType type() {
        return type;
    }

    /** How many pixels it paints. A block face has 16 by 16, or 8 by 8 if the player chose the coarser blood. */
    public int amount() {
        return amount;
    }

    public void setAmount(int pixels) {
        amount = Math.max(0, Math.min(256, pixels));
    }
}
