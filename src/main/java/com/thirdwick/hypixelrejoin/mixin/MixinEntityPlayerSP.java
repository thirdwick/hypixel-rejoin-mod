package com.thirdwick.hypixelrejoin.mixin;

import com.thirdwick.hypixelrejoin.RejoinTracker;
import net.minecraft.client.entity.EntityPlayerSP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityPlayerSP.class)
public class MixinEntityPlayerSP {
    @Inject(method = "sendChatMessage", at = @At("HEAD"))
    private void onSendChatMessage(String message, CallbackInfo callbackInfo) {
        RejoinTracker.INSTANCE.onOutgoingChatMessage(message);
    }
}
