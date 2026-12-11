package com.thirdwick.hypixelrejoin;

import cc.polyfrost.oneconfig.config.Config;
import cc.polyfrost.oneconfig.config.annotations.KeyBind;
import cc.polyfrost.oneconfig.config.annotations.Slider;
import cc.polyfrost.oneconfig.config.annotations.Switch;
import cc.polyfrost.oneconfig.config.core.OneKeyBind;
import cc.polyfrost.oneconfig.config.data.Mod;
import cc.polyfrost.oneconfig.config.data.ModType;

public class RejoinConfig extends Config {
    @Switch(name = "Enable Hypixel Rejoin", category = "General")
    public boolean rejoinEnabled = true;

    @KeyBind(name = "Quick re-queue", description = "Queue into the most recent game mode. Disabled while a screen is open.", category = "General")
    public OneKeyBind quickRequeue = new OneKeyBind();

    @Slider(name = "Games to keep in history", min = 1f, max = 20f, step = 1, category = "General")
    public float historySize = 5f;

    @Switch(name = "Show re-queue message", category = "General")
    public boolean showQueueMessage = true;

    @Switch(name = "Confirm before re-queueing", category = "Safety")
    public boolean confirmBeforeRequeue = false;

    public RejoinConfig() {
        super(new Mod("Hypixel Rejoin", ModType.UTIL_QOL), "hypixelrejoin.json");
        initialize();
        registerKeyBind(this.quickRequeue, RejoinTracker.INSTANCE::onQuickRequeueKeybind);
    }
}
