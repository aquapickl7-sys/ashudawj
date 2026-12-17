package com.applewatch;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class AppleWatchItem extends Item {
    /** Set by the client initializer so common code never touches client classes. */
    public static Runnable CLIENT_OPEN = () -> {};

    public AppleWatchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            CLIENT_OPEN.run();
        }
        return InteractionResult.SUCCESS;
    }
}
