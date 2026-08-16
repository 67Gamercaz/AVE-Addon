package com.ave.addon;

import com.ave.addon.commands.AveCommand;
import com.ave.addon.config.ConfigManager;
import com.ave.addon.modules.*;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class AVEAddon extends MeteorAddon {
    public static final Logger LOG = LoggerFactory.getLogger(AVEAddon.class);
    public static final Category CATEGORY = new Category("AVE Addon");

    @Override
    public void onInitialize() {
        LOG.info("Initializing AVE Addon Modules & Commands...");

        Modules modules = Modules.get();

        List<Module> moduleList = List.of(
            //new KeyResolutionOverrideModule(CATEGORY), // this make error!
            new AntiTrap(CATEGORY),
            new AutoCraftBoneBlockModule(CATEGORY),
            new AutoCraftBoneMealModule(CATEGORY),
            new ChunkStashModule(CATEGORY),
            new CoordinatesModule(CATEGORY),
            new DisableAOModule(CATEGORY),
            new DisconnectButton(CATEGORY),
            new FreecamPlus(CATEGORY),
            new FreelookPlus(CATEGORY),
            new HandViewPlusModule(CATEGORY),
            new NoClipBoatModule(CATEGORY),
            new NoSignGuiModule(CATEGORY),
            new SpawnerFinderModule(CATEGORY),
            new PlayerOnlineList(CATEGORY),
            new ModifiedScoreboard(CATEGORY),
            new ScreenTweaks(CATEGORY),
            new GetTrident(CATEGORY),
            new Reconnect(CATEGORY),
            new AnimateOutline(CATEGORY)
        );

        moduleList.forEach(modules::add);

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
