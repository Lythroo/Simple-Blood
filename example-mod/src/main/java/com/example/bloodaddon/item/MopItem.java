package com.example.bloodaddon.item;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Right-click a block to mop it. */
public final class MopItem extends Item {

    /** What mopping does on the client. */
    @FunctionalInterface
    public interface Cleaner {
        void mop(Level level, Vec3 at);
    }

    /** Simple Blood's part is put in here by the client, so this class works without it. */
    public static Cleaner cleaner = (level, at) -> {};

    public MopItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide()) {
            cleaner.mop(level, context.getClickLocation());
        } else if (context.getPlayer() != null) {
            context.getItemInHand().hurtAndBreak(1, context.getPlayer(), context.getHand());
        }
        return InteractionResult.SUCCESS;
    }
}
