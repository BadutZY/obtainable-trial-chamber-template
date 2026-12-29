package com.example.trialchamber.mixin;

import com.example.trialchamber.TrialVaultServerDataAccess;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.Object2LongArrayMap;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultServerData;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mixin(VaultBlockEntity.class)
public class VaultBlockEntityMixin {

    @Shadow @Final private VaultServerData serverData;

    // saveAdditional(ValueOutput) - sebelumnya writeData(WriteView) pada Yarn
    @Inject(method = "saveAdditional", at = @At("RETURN"))
    void saveTrialRestockData(ValueOutput view, CallbackInfo ci) {
        TrialVaultServerDataAccess serverDataAccess = (TrialVaultServerDataAccess) serverData;

        // Simpan cooldown data (format NBT sama seperti sebelumnya: compound UUID -> long)
        Map<String, Long> cooldowns = new HashMap<>();
        for (Object2LongArrayMap.Entry<UUID> entry : serverDataAccess.trialrestock$getPlayerCooldowns().object2LongEntrySet()) {
            cooldowns.put(entry.getKey().toString(), entry.getLongValue());
        }
        view.store("trialrestock$playerCooldowns", Codec.unboundedMap(Codec.STRING, Codec.LONG), cooldowns);

        // Simpan last failed unlock time
        view.store("trialrestock$lastFailedUnlockTime", Codec.LONG, serverDataAccess.trialrestock$getLastFailedUnlockTime());
    }

    // loadAdditional(ValueInput) - sebelumnya readData(ReadView) pada Yarn
    @Inject(method = "loadAdditional", at = @At("RETURN"))
    void loadTrialRestockData(ValueInput view, CallbackInfo ci) {
        TrialVaultServerDataAccess serverDataAccess = (TrialVaultServerDataAccess) serverData;

        // Load cooldown data
        view.read("trialrestock$playerCooldowns", Codec.unboundedMap(Codec.STRING, Codec.LONG)).ifPresent(cooldowns -> {
            Object2LongArrayMap<UUID> cooldownMap = new Object2LongArrayMap<>();
            for (Map.Entry<String, Long> entry : cooldowns.entrySet()) {
                try {
                    UUID uuid = UUID.fromString(entry.getKey());
                    cooldownMap.put(uuid, entry.getValue().longValue());
                } catch (IllegalArgumentException e) {
                    // Skip invalid UUIDs
                }
            }
            serverDataAccess.trialrestock$setPlayerCooldowns(cooldownMap);
        });

        // Load last failed unlock time
        view.read("trialrestock$lastFailedUnlockTime", Codec.LONG).ifPresent(lastFailedTime -> {
            serverDataAccess.trialrestock$setLastFailedUnlockTime(lastFailedTime);
        });
    }
}
