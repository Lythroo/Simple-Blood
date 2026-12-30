package com.simpleblood.api;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * The blood on one face of a block when it was looked up. It does not change afterwards.
 *
 * @param pos       the block
 * @param face      the side of the block the blood is on
 * @param area      how much of a full block face is covered: 1 is 16 x 16 pixels
 * @param color     the average colour, {@code 0xRRGGBB}, before drying darkens it
 * @param freshness 1 when it has just landed, 0 when it is about to vanish
 * @param wet       whether some of it is still wet enough to run or to leave footprints
 */
public record BloodStain(BlockPos pos, Direction face, float area, int color, float freshness, boolean wet) {}
