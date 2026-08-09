package com.ave.addon.commands;

import com.ave.addon.config.ConfigManager;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import meteordevelopment.meteorclient.commands.Command;
import net.minecraft.command.CommandSource;

import java.io.File;

public class AveCommand extends Command {
    public AveCommand() {
        super("ave", "Manage AVE-Addon presets (export/import).", "ave-addon");
    }

    @Override
    public void build(LiteralArgumentBuilder<CommandSource> builder) {
        // Sub-command: .ave export <nama_file> [--anonymous] [--active-only]
        builder.then(literal("export")
            .then(argument("filename", StringArgumentType.string())
                // Default: Export biasa dengan author
                .executes(context -> {
                    String fileName = StringArgumentType.getString(context, "filename");
                    ConfigManager.exportPreset(fileName, false, false);
                    return SINGLE_SUCCESS;
                })
                // Flag: --anonymous
                .then(literal("--anonymous")
                    .executes(context -> {
                        String fileName = StringArgumentType.getString(context, "filename");
                        ConfigManager.exportPreset(fileName, false, true);
                        return SINGLE_SUCCESS;
                    })
                    .then(literal("--active-only")
                        .executes(context -> {
                            String fileName = StringArgumentType.getString(context, "filename");
                            ConfigManager.exportPreset(fileName, true, true);
                            return SINGLE_SUCCESS;
                        })
                    )
                )
                // Flag: --active-only
                .then(literal("--active-only")
                    .executes(context -> {
                        String fileName = StringArgumentType.getString(context, "filename");
                        ConfigManager.exportPreset(fileName, true, false);
                        return SINGLE_SUCCESS;
                    })
                    .then(literal("--anonymous")
                        .executes(context -> {
                            String fileName = StringArgumentType.getString(context, "filename");
                            ConfigManager.exportPreset(fileName, true, true);
                            return SINGLE_SUCCESS;
                        })
                    )
                )
            )
        );

        // Sub-command: .ave import <nama_file>
        builder.then(literal("import")
            .then(argument("filename", StringArgumentType.string())
                .suggests((context, suggestionsBuilder) -> {
                    File[] files = ConfigManager.CONFIG_DIR.listFiles((dir, name) -> name.endsWith(".json"));
                    if (files != null) {
                        for (File file : files) {
                            String fileName = file.getName().replace(".json", "");
                            suggestionsBuilder.suggest(fileName);
                        }
                    }
                    return suggestionsBuilder.buildFuture();
                })
                .executes(context -> {
                    String fileName = StringArgumentType.getString(context, "filename");
                    ConfigManager.importPreset(fileName);
                    return SINGLE_SUCCESS;
                })
            )
        );
    }
}
