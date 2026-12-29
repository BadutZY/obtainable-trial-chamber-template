package com.example.trialchamber.mixin;

import com.example.trialchamber.TrialChamber;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.class)
public class BlockHardnessMixin {
    @Inject(method = "getDestroyProgress(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)F",
            at = @At("HEAD"),
            cancellable = true)
    private void modifyBreakingDelta(BlockState state, Player player, BlockGetter world, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (state.is(Blocks.VAULT) || state.is(Blocks.TRIAL_SPAWNER)) {
            float hardness = state.is(Blocks.VAULT) ? TrialChamber.VAULT_HARDNESS : TrialChamber.TRIAL_SPAWNER_HARDNESS;
            float baseDelta = player.getDestroySpeed(state) / hardness / (isValidTool(player) ? 5.0F : 100.0F);
            cir.setReturnValue(baseDelta);
        }
    }

    private boolean isValidTool(Player player) {
        ItemStack heldItem = player.getMainHandItem();
        return TrialChamber.isValidPickaxe(heldItem);
    }
}
