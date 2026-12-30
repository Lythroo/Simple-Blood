package com.simpleblood.api;

import com.simpleblood.addon.BlockRules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/**
 * Tells Simple Blood what your blocks do with blood.
 *
 * <pre>{@code
 * BloodBlocks.register("yourmod:force_field", BlockBlood.NO_BLOOD);
 * BloodBlocks.register("#minecraft:wool", BlockBlood.SOAKS_UP);
 * }</pre>
 *
 * <p>Client side. Blood that is already on such a block stays until it dries.
 */
public final class BloodBlocks {

    private BloodBlocks() {}

    /** A block id, or a block tag with {@code #} in front. A block's own id wins over its tags. */
    public static void register(String blockOrTag, BlockBlood blood) {
        BlockRules.set(blockOrTag, blood);
    }

    public static void register(Block block, BlockBlood blood) {
        register(BuiltInRegistries.BLOCK.getKey(block).toString(), blood);
    }

    /** Takes back what was registered in code. */
    public static void unregister(String blockOrTag) {
        BlockRules.forget(blockOrTag);
    }
}
