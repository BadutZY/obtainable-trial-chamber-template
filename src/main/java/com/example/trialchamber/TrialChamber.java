package com.example.trialchamber;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;

public class TrialChamber implements ModInitializer, ClientModInitializer {
    public static final String MOD_ID = "trial-chamber";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    // Hardness configuration with lower default values
    public static float VAULT_HARDNESS = 5.0f; // Stone-like hardness
    public static float TRIAL_SPAWNER_HARDNESS = 5.0f; // Stone-like hardness
    private static final String CONFIG_FILE = "config/trial-chamber.properties";

    // Simple config instance
    public static final TrialRestockConfigModel CONFIG = new TrialRestockConfigModel();

    @Override
    public void onInitialize() {
        LOGGER.info("TrialRestock mod initialized!");

        // Load config on server start
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            LOGGER.info("TrialRestock config loaded - Cooldown: {} seconds ({} ticks)",
                    CONFIG.cooldownSeconds, CONFIG.getCooldownTicks());
        });

        // Load configuration
        loadConfig();

        // Log hardness values
        LOGGER.info("Initialized with hardness: Vault={}, Trial Spawner={}",
                VAULT_HARDNESS, TRIAL_SPAWNER_HARDNESS);

        // Intercept block attack attempts
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.getBlockState(pos).is(Blocks.TRIAL_SPAWNER) ||
                    world.getBlockState(pos).is(Blocks.VAULT)) {
                // Allow creative mode to bypass tool checks
                if (player.isCreative()) {
                    return InteractionResult.PASS;
                }

                ItemStack heldItem = player.getMainHandItem();
                if (!isValidPickaxe(heldItem)) {
                    LOGGER.info("Blocking attack on {} with invalid tool: {}",
                            world.getBlockState(pos).getBlock().getName().getString(),
                            heldItem.getItem().toString());
                    return InteractionResult.FAIL;
                }
            }
            return InteractionResult.PASS;
        });

        // Handle block break events - BEFORE
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (state.is(Blocks.TRIAL_SPAWNER) ||
                    state.is(Blocks.VAULT)) {
                // Allow creative mode
                if (player.isCreative()) {
                    return true;
                }

                ItemStack heldItem = player.getMainHandItem();
                boolean hasValidPickaxe = isValidPickaxe(heldItem);

                LOGGER.info("Player {} trying to break {} with {}, valid: {}",
                        player.getName().getString(),
                        state.getBlock().getName().getString(),
                        heldItem.getItem().toString(),
                        hasValidPickaxe);

                if (!hasValidPickaxe) {
                    LOGGER.info("Blocking {} break - invalid tool", state.getBlock().getName().getString());
                    return false;
                }
                return true;
            }
            return true;
        });

        // Handle block break events - AFTER (drop items)
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            // Skip dropping in creative mode
            if (player.isCreative()) {
                return;
            }

            ItemStack heldItem = player.getMainHandItem();
            if (isValidPickaxe(heldItem)) {
                if (state.is(Blocks.TRIAL_SPAWNER)) {
                    // Drop only the trial spawner block (no spawn eggs)
                    dropItem(world, pos, new ItemStack(Items.TRIAL_SPAWNER));
                    LOGGER.info("Trial Spawner broken and dropped with {}", heldItem.getItem().toString());
                } else if (state.is(Blocks.VAULT)) {
                    dropItem(world, pos, new ItemStack(Items.VAULT));
                    LOGGER.info("Ominous Vault broken and dropped with {}", heldItem.getItem().toString());
                }
            }
        });
    }

    public void onInitializeClient() {
        LOGGER.info("TrialRestock client initialized!");
    }

    private void loadConfig() {
        File configFile = new File(CONFIG_FILE);
        Properties properties = new Properties();

        try {
            if (!configFile.exists()) {
                // Create default config with lower hardness
                configFile.getParentFile().mkdirs();
                properties.setProperty("vault_hardness", String.valueOf(VAULT_HARDNESS));
                properties.setProperty("trial_spawner_hardness", String.valueOf(TRIAL_SPAWNER_HARDNESS));
                properties.store(Files.newOutputStream(configFile.toPath()),
                        "Trial Chamber Mod Configuration\n" +
                                "# Hardness values for blocks (higher = harder to break)\n" +
                                "# Default: 5.0 (similar to stone)\n" +
                                "# Minimum: 0.0, Maximum: 3600000.0");
            }

            properties.load(Files.newInputStream(configFile.toPath()));

            VAULT_HARDNESS = parseHardness(properties.getProperty("vault_hardness"), VAULT_HARDNESS);
            TRIAL_SPAWNER_HARDNESS = parseHardness(properties.getProperty("trial_spawner_hardness"), TRIAL_SPAWNER_HARDNESS);

            LOGGER.info("Loaded config: vault_hardness={}, trial_spawner_hardness={}",
                    VAULT_HARDNESS, TRIAL_SPAWNER_HARDNESS);

        } catch (IOException e) {
            LOGGER.error("Failed to load config file: {}", e.getMessage());
        }
    }

    private float parseHardness(String value, float defaultValue) {
        try {
            float hardness = Float.parseFloat(value);
            // Ensure hardness is within valid range
            return Math.max(0.0f, Math.min(hardness, 3600000.0f));
        } catch (NumberFormatException e) {
            LOGGER.warn("Invalid hardness value: {}, using default: {}", value, defaultValue);
            return defaultValue;
        }
    }

    private void dropItem(Level world, BlockPos pos, ItemStack itemStack) {
        if (!world.isClientSide()) {
            ItemEntity itemEntity = new ItemEntity(world,
                    pos.getX() + 0.5,
                    pos.getY() + 0.5,
                    pos.getZ() + 0.5,
                    itemStack);
            itemEntity.setPickUpDelay(10);
            world.addFreshEntity(itemEntity);
        }
    }

    /**
     * Memeriksa apakah ItemStack adalah pickaxe yang valid.
     * Method ini mendukung pickaxe vanilla dan pickaxe dari mod lain.
     * Kompatibel dengan Minecraft 26.1 yang menggunakan Data Components.
     *
     * @param itemStack ItemStack yang akan diperiksa
     * @return true jika item adalah pickaxe yang valid
     */
    public static boolean isValidPickaxe(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return false;
        }

        // Method 1: Cek menggunakan item tag (cara paling kompatibel dengan mod lain)
        // Tag #minecraft:pickaxes digunakan oleh vanilla dan mod lain
        if (itemStack.is(ItemTags.PICKAXES)) {
            return true;
        }

        // Method 2: Cek menggunakan Tool Component (1.21.5+ data component system)
        // Pickaxe memiliki tool component dengan mining speed > 0
        Tool toolComponent = itemStack.get(DataComponents.TOOL);
        if (toolComponent != null) {
            // Cek apakah item memiliki mining speed untuk pickaxe-mineable blocks
            // Jika default mining speed > 1.0, kemungkinan besar ini adalah pickaxe
            if (toolComponent.defaultMiningSpeed() > 1.0f) {
                return true;
            }
        }

        // Method 3: Fallback untuk pickaxe vanilla (untuk kompatibilitas penuh)
        return itemStack.is(Items.WOODEN_PICKAXE) ||
                itemStack.is(Items.STONE_PICKAXE) ||
                itemStack.is(Items.IRON_PICKAXE) ||
                itemStack.is(Items.GOLDEN_PICKAXE) ||
                itemStack.is(Items.DIAMOND_PICKAXE) ||
                itemStack.is(Items.NETHERITE_PICKAXE);
    }
}
