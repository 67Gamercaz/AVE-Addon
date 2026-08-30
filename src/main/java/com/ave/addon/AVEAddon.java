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
import java.util.List;
import java.util.stream.Collectors;

public class AVEAddon extends MeteorAddon {
    public static final Logger LOG = LoggerFactory.getLogger(AVEAddon.class);
    public static final Category CATEGORY = new Category("AVE Addon");

    @Override
    public void onInitialize() {
        LOG.info("Initializing AVE Addon Modules & Commands...");

        Modules modules = Modules.get();

        List<Module> moduleList = List.of(
            // Deprecated
            //new KeyResolutionOverride(CATEGORY),

            // Audio
            //new AudioPlayer(CATEGORY),

            // Automation
            new AutoCraftBoneBlock(CATEGORY),
            new AutoCraftBoneMeal(CATEGORY),
            new GetTrident(CATEGORY),

            // Camera
            new FreecamPlus(CATEGORY),
            new FreelookPlus(CATEGORY),
            new ScreenTweaks(CATEGORY),

            // Combat
            new TotemWarn(CATEGORY),

            // Esp
            new AveRegionMap(CATEGORY),
            new BlockEntityDebug(CATEGORY),

            // HUD
            new Coordinates(CATEGORY),
            new ModifiedScoreboard(CATEGORY),
            new PlayerOnlineList(CATEGORY),

            // Misc
            new PacketSendLimit(CATEGORY),

            // Movement
            new HandSpeed(CATEGORY),
            new NoClipBoat(CATEGORY),

            // Rendering
            new AnimateOutline(CATEGORY),
            new DisableAO(CATEGORY),
            new Glint(CATEGORY),

            // Utility
            new AntiTrapPlus(CATEGORY),
            new DisconnectButton(CATEGORY),
            new NoSignGui(CATEGORY),
            new ReconnectButton(CATEGORY),

            // World
            new ChunkStash(CATEGORY),
            new SpawnerFinder(CATEGORY),
            new DrillHelper(CATEGORY),
            new FindTrident(CATEGORY)
        );

        moduleList.forEach(modules::add);

        LOG.info("Loaded Module Total: {}", moduleList.size());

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

        // Register Custom Command from AVE Addon
        Commands.add(new AveCommand());

        // Handler Folder .minecraft/AVE_Addon/Config/
        if (!ConfigManager.CONFIG_DIR.exists()) {
            ConfigManager.CONFIG_DIR.mkdirs();
        }
    }

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(CATEGORY);
    }

    @Override
    public String getPackage() {
        return "com.ave.addon";
    }
}
