package com.example.trialchamber.mixin;

import com.example.trialchamber.TrialVaultServerDataAccess;
import it.unimi.dsi.fastutil.objects.Object2LongArrayMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.vault.VaultServerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;
import java.util.UUID;

import static com.example.trialchamber.TrialChamber.CONFIG;

@Mixin(VaultServerData.class)
public class TrialVaultServerDataMixin implements TrialVaultServerDataAccess {

    @Unique
    private Object2LongArrayMap<UUID> trialrestock$playerCooldowns = new Object2LongArrayMap<>();

    @Unique
    private long trialrestock$lastFailedUnlockTime;

    @Override
    public Object2LongArrayMap<UUID> trialrestock$getPlayerCooldowns() {
        return trialrestock$playerCooldowns;
    }

    @Override
    public void trialrestock$setPlayerCooldowns(Object2LongArrayMap<UUID> value) {
        trialrestock$playerCooldowns = value;
    }

    @Override
    public long trialrestock$getLastFailedUnlockTime() {
        return trialrestock$lastFailedUnlockTime;
    }

    @Override
    public void trialrestock$setLastFailedUnlockTime(long time) {
        trialrestock$lastFailedUnlockTime = time;
    }

    // Mencegah pemain ditandai sebagai sudah diberi hadiah
    @Redirect(method = "addToRewardedPlayers", at = @At(value = "INVOKE", target = "Ljava/util/Set;add(Ljava/lang/Object;)Z"))
    public <E> boolean preventRewardMarking(Set instance, E e) {
        return false;
    }

    // Menambahkan cooldown setelah vault dibuka
    @Inject(method = "addToRewardedPlayers", at = @At("RETURN"))
    public void addPlayerCooldown(Player player, CallbackInfo ci) {
        // Set cooldown berdasarkan konfigurasi
        long cooldownTicks = CONFIG.getCooldownTicks();
        long cooldownEndTime = player.level().getGameTime() + cooldownTicks;
        trialrestock$playerCooldowns.put(player.getUUID(), cooldownEndTime);
    }
}
