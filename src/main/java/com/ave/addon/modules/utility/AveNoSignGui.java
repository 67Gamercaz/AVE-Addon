package com.ave.addon.modules.utility;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.text.Text;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AveNoSignGui extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgDebug = settings.createGroup("Debug NBT");

    // --- General Settings ---
    public enum LogDestination {
        All,
        FileLog,
        Chat
    }

    private final Setting<Boolean> debugNbt = sgGeneral.add(new BoolSetting.Builder()
        .name("log-sign-debug-nbt")
        .description("Logs NBT data and text content when opening a sign.")
        .defaultValue(false)
        .build()
    );

    private final Setting<LogDestination> logInto = sgDebug.add(new EnumSetting.Builder<LogDestination>()
        .name("log-into")
        .description("Where to log the sign data.")
        .defaultValue(LogDestination.Chat)
        .visible(debugNbt::get)
        .build()
    );

    public AveNoSignGui(Category category) {
        super(category, "ave-no-sign-gui", "Prevents sign editing GUIs from opening while optionally logging sign content and NBT data.");
    }

    @Override
    public WWidget getWidget(GuiTheme theme) {
        WButton clearBtn = theme.button("Clear File .log");
        clearBtn.action = this::clearLogFiles;
        return clearBtn;
    }

    /**
     * Dipanggil oleh Mixin saat client mencoba membuka AbstractSignEditScreen
     */
    public void processSignData(SignBlockEntity sign) {
        if (!isActive()) return;

        if (debugNbt.get()) {
            String posStr = sign.getPos().toShortString();
            StringBuilder logContent = new StringBuilder();
            logContent.append("=== Sign Debug Data ===\n");
            logContent.append("Pos: ").append(posStr).append("\n");

            SignText frontText = sign.getFrontText();
            SignText backText = sign.getBackText();

            // Membaca teks pada bagian depan Sign
            logContent.append("Front Text:\n");
            for (int i = 0; i < 4; i++) {
                Text line = frontText.getMessage(i, false);
                logContent.append(" - ").append(line.getString()).append("\n");
            }

            // Membaca teks pada bagian belakang Sign
            logContent.append("Back Text:\n");
            for (int i = 0; i < 4; i++) {
                Text line = backText.getMessage(i, false);
                logContent.append(" - ").append(line.getString()).append("\n");
            }

            LogDestination dest = logInto.get();

            // Output ke Chat
            if (dest == LogDestination.All || dest == LogDestination.Chat) {
                ChatUtils.info("Sign Intercepted at %s", posStr);
                for (int i = 0; i < 4; i++) {
                    String front = frontText.getMessage(i, false).getString();
                    if (!front.isEmpty()) ChatUtils.info("[Front %d] %s", i + 1, front);
                }
            }

            // Output ke File Log
            if (dest == LogDestination.All || dest == LogDestination.FileLog) {
                saveToLogFile(logContent.toString());
            }
        }
    }

    private void saveToLogFile(String content) {
        try {
            LocalDateTime now = LocalDateTime.now();
            String timestamp = now.format(DateTimeFormatter.ofPattern("dd-MM-yyyy_HH-mm-ss"));

            // Buat path berantai yang benar
            File dir = new File(mc.runDirectory, "AVE_Addon" + File.separator + "log" + File.separator + "debug_sign");
            if (!dir.exists()) {
                dir.mkdirs();
            }

            File logFile = new File(dir, "debug-sign_" + timestamp + ".log");
            try (FileWriter writer = new FileWriter(logFile, true)) {
                writer.write(content);
            }
        } catch (IOException e) {
            ChatUtils.error("Failed to write sign log file: " + e.getMessage());
        }
    }

    private void clearLogFiles() {
        File dir = new File(mc.runDirectory, "AVE_Addon" + File.separator + "log" + File.separator + "debug_sign");
        if (dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                int count = 0;
                for (File file : files) {
                    if (file.isFile() && file.getName().endsWith(".log")) {
                        if (file.delete()) count++;
                    }
                }
                ChatUtils.info("Cleared %d log file(s).", count);
            }
        } else {
            ChatUtils.info("No log files to clear.");
        }
    }
}
