package com.example.trialchamber.mixin;

import net.minecraft.world.level.block.entity.vault.VaultServerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(VaultServerData.class)
public interface TrialVaultServerDataAccessor {

    @Invoker("getLastInsertFailTimestamp")
    public long trialrestock$getLastFailedUnlockTime();
    @Invoker("setLastInsertFailTimestamp")
    public void trialrestock$setLastFailedUnlockTime(long lastFailedUnlockTime);

}
