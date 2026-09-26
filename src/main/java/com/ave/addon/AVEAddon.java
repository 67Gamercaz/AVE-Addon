package com.ave.addon;

import com.ave.addon.commands.AveCommand;
import com.ave.addon.config.ConfigManager;
import com.ave.addon.modules.automation.*;
import com.ave.addon.modules.camera.*;
import com.ave.addon.modules.combat.*;
import com.ave.addon.modules.esp.*;
import com.ave.addon.modules.hud.*;
import com.ave.addon.modules.misc.*;
import com.ave.addon.modules.movement.*;
import com.ave.addon.modules.rendering.*;
import com.ave.addon.modules.utility.*;
import com.ave.addon.modules.world.*;

import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;

import net.fabricmc.loader.api.FabricLoader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;
import java.util.stream.Collectors;

public class AVEAddon extends MeteorAddon {
    public static final Logger LOG =
        LoggerFactory.getLogger(AVEAddon.class);

    public static final Category CATEGORY =
        new Category("AVE Addon");


    @Override
    public void onInitialize() {
        LOG.info("Initializing AVE Addon Modules & Commands...");

        // Config directory
        if (!ConfigManager.CONFIG_DIR.exists()) {
            ConfigManager.CONFIG_DIR.mkdirs();
        }

        // Mod metadata
        var modContainer = FabricLoader.getInstance()
            .getModContainer("ave-addon")
            .orElse(null);

        if (modContainer != null) {
            String version = modContainer.getMetadata()
                .getVersion()
                .getFriendlyString();

            String creator = modContainer.getMetadata()
                .getAuthors()
                .stream()
                .map(person -> person.getName())
                .collect(Collectors.joining(", "));

            LOG.info("AVE Addon Version: {}", version);
            LOG.info("AVE Addon Creator: {}", creator);
        }

        LOG.info("Tysm for using AVE Addon :3");

        // Commands
        Commands.add(new AveCommand());

        // Modules
        registerModules();
    }

    @Override
    public void onRegisterCategories() {
        // HANYA register category di sini.
        Modules.registerCategory(CATEGORY);
    }

    private void registerModules() {
        Modules modules = Modules.get();

        LOG.info("[AVE DIAG] Modules instance = {}", modules);

        if (modules == null) {
            LOG.error("[AVE DIAG] Meteor Modules instance is NULL!");
            return;
        }

        LOG.info("========== AVE MODULE DIAGNOSTIC START ==========");

        registerModule(modules, "AutoCraftBoneBlock",
            () -> new AveAutoCraftBoneBlock(CATEGORY));

        registerModule(modules, "AutoCraftBoneMeal",
            () -> new AutoCraftBoneMeal(CATEGORY));

        registerModule(modules, "GetTrident",
            () -> new AveGetTrident(CATEGORY));

        registerModule(modules, "DropItemSpawnerAve",
            () -> new AveDropItemSpawner(CATEGORY));

        registerModule(modules, "AutoOrderAve",
            () -> new AveAutoOrder(CATEGORY));

        registerModule(modules, "FreecamPlus",
            () -> new AveFreecam(CATEGORY));

        registerModule(modules, "FreelookPlus",
            () -> new AveFreelook(CATEGORY));

        registerModule(modules, "ScreenTweaks",
            () -> new AveScreenTweaks(CATEGORY));

        registerModule(modules, "TotemWarn",
            () -> new AveTotemWarn(CATEGORY));

        registerModule(modules, "AveRegionMap",
            () -> new AveRegionMap(CATEGORY));

        registerModule(modules, "BlockEntityDebug",
            () -> new BlockEntityDebug(CATEGORY));

        registerModule(modules, "Coordinates",
            () -> new AveCoordinates(CATEGORY));

        registerModule(modules, "ModifiedScoreboard",
            () -> new AveModifiedScoreboard(CATEGORY));

        registerModule(modules, "PlayerOnlineList",
            () -> new AvePlayerOnlineList(CATEGORY));

        registerModule(modules, "PacketSendLimit",
            () -> new AvePacketSendLimit(CATEGORY));

        registerModule(modules, "HandSpeed",
            () -> new AveHandSpeed(CATEGORY));

        registerModule(modules, "NoClipBoat",
            () -> new AveNoClipBoat(CATEGORY));

        registerModule(modules, "AnimateOutline",
            () -> new AveAnimateOutline(CATEGORY));

        registerModule(modules, "DisableAO",
            () -> new AveDisableAO(CATEGORY));

        registerModule(modules, "Glint",
            () -> new AveGlint(CATEGORY));

        registerModule(modules, "AntiTrapPlus",
            () -> new AveAntiTrap(CATEGORY));

        registerModule(modules, "DisconnectButton",
            () -> new AveDisconnectButton(CATEGORY));

        registerModule(modules, "NoSignGui",
            () -> new AveNoSignGui(CATEGORY));

        registerModule(modules, "ReconnectButton",
            () -> new AveReconnectButton(CATEGORY));

        registerModule(modules, "ChunkStash",
            () -> new AveChunkStash(CATEGORY));

        registerModule(modules, "SpawnerFinder",
            () -> new AveSpawnerFinder(CATEGORY));

        registerModule(modules, "DrillHelper",
            () -> new AveDrillHelper(CATEGORY));

        registerModule(modules, "FindTrident",
            () -> new AveFindTrident(CATEGORY));

        registerModule(modules, "AnimateTrident",
            () -> new AveAnimateTrident(CATEGORY));

        LOG.info("========== AVE MODULE DIAGNOSTIC END ==========");
    }

    private void registerModule(
        Modules modules,
        String name,
        Supplier<Module> factory
    ) {
        LOG.info("[AVE DIAG] Creating: {}", name);

        try {
            Module module = factory.get();

            LOG.info("[AVE DIAG] Created: {}", name);

            modules.add(module);

            LOG.info("[AVE DIAG] Registered: {}", name);
        } catch (Throwable e) {
            LOG.error("[AVE DIAG] FAILED: {}", name, e);
        }
    }

    @Override
    public String getPackage() {
        return "com.ave.addon";
    }
}
