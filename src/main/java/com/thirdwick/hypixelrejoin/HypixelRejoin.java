package com.thirdwick.hypixelrejoin;

import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;

@Mod(modid = HypixelRejoin.MOD_ID, name = "Hypixel Rejoin", version = "1.0.0", clientSideOnly = true)
public class HypixelRejoin {
    public static final String MOD_ID = "hypixelrejoin";
    public static RejoinConfig config;

    @Mod.EventHandler
    public void onInitialize(FMLInitializationEvent event) {
        config = new RejoinConfig();
        MinecraftForge.EVENT_BUS.register(RejoinTracker.INSTANCE);
        FMLCommonHandler.instance().bus().register(RejoinTracker.INSTANCE);
        ClientCommandHandler.instance.registerCommand(RejoinCommand.INSTANCE);
    }
}
