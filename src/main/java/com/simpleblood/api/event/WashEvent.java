package com.simpleblood.api.event;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Water or a potion washed blood off blocks or bodies: a splash potion, {@code BloodCleaning.wash}, or
 * water flowing over it. Only comes if there was blood. Rain and wading are not reported.
 *
 * @param centre where it was washed
 * @param radius how far around, in blocks
 */
public record WashEvent(Level level, Vec3 centre, double radius) {}
