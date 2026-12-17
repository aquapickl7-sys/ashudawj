package com.applewatch.client;

import com.applewatch.AppleWatchItem;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

public class AppleWatchClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        AppleWatchItem.CLIENT_OPEN = () -> Minecraft.getInstance().setScreen(new WatchScreen());
    }
}
