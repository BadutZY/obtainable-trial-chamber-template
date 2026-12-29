package com.example.trialchamber.mixin;

import com.example.trialchamber.TrialVaultServerDataAccess;
import it.unimi.dsi.fastutil.objects.Object2LongArrayMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.block.entity.vault.VaultServerData;
import net.minecraft.world.level.block.entity.vault.VaultSharedData;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

import static com.example.trialchamber.TrialChamber.CONFIG;

@Mixin(VaultBlockEntity.Server.class)
public class TrialVaultServerMixin {

    @Inject(method = "tryInsertKey", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/vault/VaultServerData;addToRewardedPlayers(Lnet/minecraft/world/entity/player/Player;)V"), cancellable = true)
    private static void checkUnlockRequirements(ServerLevel world, BlockPos pos, BlockState state, VaultConfig config, VaultServerData serverData, VaultSharedData sharedData, Player player, ItemStack stack, CallbackInfo ci) {
        TrialVaultServerDataAccess serverDataAccess = (TrialVaultServerDataAccess) serverData;

        // Cek apakah pemain masih dalam cooldown
        if (serverDataAccess.trialrestock$getPlayerCooldowns().containsKey(player.getUUID())) {
            long cooldownEndTime = serverDataAccess.trialrestock$getPlayerCooldowns().getLong(player.getUUID());
            long currentTime = world.getGameTime();

            if (currentTime < cooldownEndTime) {
                // Hitung sisa waktu dalam detik
                long remainingTicks = cooldownEndTime - currentTime;
                long remainingSeconds = (remainingTicks + 19) / 20; // Round up to nearest second

                playFailedUnlockSound(world, serverData, pos);
                player.sendOverlayMessage(Component.literal("Vault sedang dalam cooldown! Sisa waktu: " + remainingSeconds + " detik"));
                ci.cancel();
                return;
            }
        }

        // Jika mode creative, tidak perlu kunci dan tidak mengurangi stack
        if (player.getAbilities().instabuild) {
            // Mode creative: tidak perlu kunci, langsung lanjut
            return;
        }

        // Mode survival: cek apakah pemain memiliki minimal 1 kunci
        if (stack.getCount() < 1) {
            playFailedUnlockSound(world, serverData, pos);
            player.sendOverlayMessage(Component.literal("Anda memerlukan 1 kunci untuk membuka vault!"));
            ci.cancel();
            return;
        }

        // Mode survival: gunakan hanya 1 kunci
        stack.shrink(1);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private static void cleanupCooldowns(ServerLevel world, BlockPos pos, BlockState state, VaultConfig config, VaultServerData serverData, VaultSharedData sharedData, CallbackInfo ci) {
        TrialVaultServerDataAccess serverDataAccess = (TrialVaultServerDataAccess) serverData;
        Object2LongArrayMap<UUID> playerCooldowns = serverDataAccess.trialrestock$getPlayerCooldowns();

        // Hapus cooldown yang sudah berakhir
        playerCooldowns.keySet().removeIf(uuid -> world.getGameTime() >= playerCooldowns.getLong(uuid));
        serverDataAccess.trialrestock$setPlayerCooldowns(playerCooldowns);
    }

    private static void playFailedUnlockSound(ServerLevel world, VaultServerData serverData, BlockPos pos) {
        TrialVaultServerDataAccess serverDataAccess = (TrialVaultServerDataAccess) serverData;
        if (world.getGameTime() >= serverDataAccess.trialrestock$getLastFailedUnlockTime() + 15L) {
            world.playSound(null, pos, SoundEvents.VAULT_INSERT_ITEM_FAIL, SoundSource.BLOCKS, 1.0F, 1.0F);
            serverDataAccess.trialrestock$setLastFailedUnlockTime(world.getGameTime());
        }
    }
}
