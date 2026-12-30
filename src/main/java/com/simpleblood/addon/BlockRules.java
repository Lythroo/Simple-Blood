package com.simpleblood.addon;

import com.simpleblood.Ids;
import com.simpleblood.api.BlockBlood;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Internal: what other mods said blocks do with blood. Code wins over JSON files, ids win over tags. */
public final class BlockRules {

    private BlockRules() {}

    private static final Map<String, BlockBlood> SET = new ConcurrentHashMap<>();
    private static volatile Map<String, BlockBlood> files = Map.of();
    private static final Map<Block, BlockBlood> KNOWN = new ConcurrentHashMap<>();

    public static void set(String blockOrTag, BlockBlood blood) {
        SET.put(blockOrTag, blood);
        KNOWN.clear();
    }

    public static void forget(String blockOrTag) {
        SET.remove(blockOrTag);
        KNOWN.clear();
    }

    public static void setFromFiles(Map<String, BlockBlood> read) {
        files = Map.copyOf(read);
        KNOWN.clear();
    }

    /** Tags belong to a world, so what they said has to be asked again in the next one. */
    public static void levelChanged() {
        KNOWN.clear();
    }

    public static BlockBlood of(BlockState state) {
        if (SET.isEmpty() && files.isEmpty()) return BlockBlood.STAINS;
        BlockBlood known = KNOWN.get(state.getBlock());
        if (known == null) {
            known = find(state);
            KNOWN.put(state.getBlock(), known);
        }
        return known;
    }

    /** Whether blood can lie on it at all. */
    public static boolean holdsBlood(BlockState state) {
        BlockBlood blood = of(state);
        return blood == BlockBlood.STAINS || blood == BlockBlood.WASHES_OFF;
    }

    private static BlockBlood find(BlockState state) {
        BlockBlood found = in(SET, state);
        if (found == null) found = in(files, state);
        return found == null ? BlockBlood.STAINS : found;
    }

    private static BlockBlood in(Map<String, BlockBlood> rules, BlockState state) {
        BlockBlood own = rules.get(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        if (own != null) return own;
        for (Map.Entry<String, BlockBlood> rule : rules.entrySet()) {
            if (rule.getKey().startsWith("#") && isIn(state, rule.getKey().substring(1))) return rule.getValue();
        }
        return null;
    }

    private static boolean isIn(BlockState state, String tag) {
        return state.is(TagKey.create(Registries.BLOCK, Ids.parse(tag)));
    }
}
