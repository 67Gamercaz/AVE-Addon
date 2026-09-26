package com.ave.addon.modules.audio;

import meteordevelopment.meteorclient.events.meteor.KeyEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.renderer.Renderer2D;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import ws.schild.jave.Encoder;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingAttributes;

import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveAudioPlayer extends Module {

    // --- HUD LAYOUT CONSTANTS ---
    private static final float HUD_BASE_HEIGHT = 68.0f;
    private static final float HUD_PADDING = 8.0f;
    private static final float Y_TITLE = 6.0f;
    private static final float Y_TIME = 20.0f;
    private static final float Y_PROGRESS_BAR = 34.0f;
    private static final float Y_STATUS_HINT = 46.0f;

    // Supported Extensions
    private static final Set<String> NATIVE_EXTENSIONS = Set.of("wav", "aiff", "au");
    private static final Set<String> CONVERTABLE_EXTENSIONS = Set.of("mp3", "ogg", "flac", "m4a", "aac", "opus", "wma");

    // HH:MM:SS Regular Expression Pattern
    private static final Pattern DURATION_PATTERN = Pattern.compile("^([0-9]+):([0-5][0-9]):([0-5][0-9])$");

    private final SettingGroup sgHUD = settings.createGroup("HUD Settings");
    private final SettingGroup sgPlayback = settings.createGroup("Playback Controls");
    private final SettingGroup sgKeybinds = settings.createGroup("Keybind Shortcuts");

    // --- HUD SETTINGS ---
    private final Setting<Boolean> showHUD = sgHUD.add(new BoolSetting.Builder()
        .name("show-hud-play-music")
        .description("Displays the music player HUD on screen.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> hideOnF1 = sgHUD.add(new BoolSetting.Builder()
        .name("hide-on-f1")
        .description("Hides the HUD when F1 mode (hide HUD) is active.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> hudX = sgHUD.add(new IntSetting.Builder()
        .name("hud-x")
        .description("Horizontal position for the center of HUD.")
        .defaultValue(150)
        .sliderRange(0, 1920)
        .build()
    );

    private final Setting<Integer> hudY = sgHUD.add(new IntSetting.Builder()
        .name("hud-y")
        .description("Vertical position for the center of HUD.")
        .defaultValue(60)
        .sliderRange(0, 1080)
        .build()
    );

    private final Setting<Double> hudSize = sgHUD.add(new DoubleSetting.Builder()
        .name("hud-size")
        .description("Scale size of the HUD element relative to its center.")
        .defaultValue(1.0)
        .sliderMin(0.5)
        .sliderMax(3.0)
        .decimalPlaces(1)
        .build()
    );

    private final Setting<Double> hudWidth = sgHUD.add(new DoubleSetting.Builder()
        .name("hud-width")
        .description("Base width of the HUD panel.")
        .defaultValue(260.0)
        .sliderMin(180.0)
        .sliderMax(600.0)
        .build()
    );

    private final Setting<Double> hudHeight = sgHUD.add(new DoubleSetting.Builder()
        .name("hud-height")
        .description("Base height of the HUD panel.")
        .defaultValue(68.0)
        .sliderMin(40.0)
        .sliderMax(160.0)
        .build()
    );

    private final Setting<Double> textTruncateWidth = sgHUD.add(new DoubleSetting.Builder()
        .name("text-truncate-width")
        .description("Width threshold before the song name gets truncated with '...'.")
        .defaultValue(240.0)
        .sliderMin(160.0)
        .sliderMax(580.0)
        .build()
    );

    private final Setting<SettingColor> hudBgColor = sgHUD.add(new ColorSetting.Builder()
        .name("hud-bg-color")
        .description("Background color of the HUD panel (Default: Black 50% Alpha).")
        .defaultValue(new SettingColor(0, 0, 0, 128))
        .build()
    );

    private final Setting<SettingColor> hudAccentColor = sgHUD.add(new ColorSetting.Builder()
        .name("hud-accent-color")
        .description("Top accent color for the HUD panel (Default: Purple).")
        .defaultValue(new SettingColor(168, 85, 247, 255))
        .build()
    );

    // --- PLAYBACK SETTINGS ---
    private final Setting<Integer> volume = sgPlayback.add(new IntSetting.Builder()
        .name("volume")
        .description("Playback volume level (0-100%).")
        .defaultValue(80)
        .min(0)
        .max(100)
        .sliderMin(0)
        .sliderMax(100)
        .onChanged(val -> applyVolume())
        .build()
    );

    private final Setting<Boolean> shuffle = sgPlayback.add(new BoolSetting.Builder()
        .name("shuffle")
        .description("Plays tracks in random order.")
        .defaultValue(false)
        .onChanged(val -> updatePlaylistOrder())
        .build()
    );

    private final Setting<Boolean> loopMultiple = sgPlayback.add(new BoolSetting.Builder()
        .name("loop-multiple-times")
        .description("Enables repeating the current track a set number of times after initial play.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Integer> loopCount = sgPlayback.add(new IntSetting.Builder()
        .name("loop-count")
        .description("Number of additional repetitions after the first playback.")
        .defaultValue(1)
        .min(1)
        .max(100)
        .sliderMin(1)
        .sliderMax(10)
        .visible(loopMultiple::get)
        .build()
    );

    private final Setting<String> toDuration = sgPlayback.add(new StringSetting.Builder()
        .name("to-duration")
        .description("Timestamp to seek to when 'To Duration' button is pressed (HH:MM:SS).")
        .defaultValue("00:00:00")
        .build()
    );

    // --- KEYBIND SHORTCUTS ---
    private final Setting<Keybind> playPauseKey = sgKeybinds.add(new KeybindSetting.Builder()
        .name("play-pause-key")
        .description("Keybind to toggle Play/Pause.")
        .defaultValue(Keybind.none())
        .build()
    );

    private final Setting<Keybind> nextTrackKey = sgKeybinds.add(new KeybindSetting.Builder()
        .name("next-track-key")
        .description("Keybind to skip to Next track.")
        .defaultValue(Keybind.none())
        .build()
    );

    private final Setting<Keybind> prevTrackKey = sgKeybinds.add(new KeybindSetting.Builder()
        .name("prev-track-key")
        .description("Keybind to jump to Previous track.")
        .defaultValue(Keybind.none())
        .build()
    );

    private final Setting<Keybind> toggleMuteKey = sgKeybinds.add(new KeybindSetting.Builder()
        .name("toggle-mute-key")
        .description("Keybind to quick toggle Mute.")
        .defaultValue(Keybind.none())
        .build()
    );

    // Track Mapping Model
    private static record TrackEntry(File originalFile, File playableWavFile) {}

    // System Audio & Playlist State
    private final List<TrackEntry> originalPlaylist = new ArrayList<>();
    private final List<TrackEntry> currentPlaylist = new ArrayList<>();
    private int currentIndex = 0;
    private int currentLoopRemaining = 0;

    private Clip currentClip = null;
    private TrackEntry currentTrack = null;
    private volatile boolean isPaused = false;
    private boolean isMuted = false;

    // Async Conversion & Task Queues
    private ExecutorService conversionExecutor;
    private final Set<String> activeConversionTasks = ConcurrentHashMap.newKeySet();
    private volatile String conversionStatusText = null;
    private long statusMessageTime = 0;

    // RACE CONDITION FIX: Playback Token Generator
    private final AtomicLong currentPlaybackSession = new AtomicLong(0);

    // Thread Safety Dispatch Queue for Audio Callbacks & Async Conversion Updates
    private final ConcurrentLinkedQueue<Runnable> taskQueue = new ConcurrentLinkedQueue<>();

    public AveAudioPlayer(Category category) {
        super(category, "ave-audio-player", "Listen to custom music (WAV, MP3, OGG, FLAC, M4A, etc.) in-game!");
    }

    @Override
    public void onActivate() {
        initExecutor();
        refreshMusicDirectory();
        if (!currentPlaylist.isEmpty()) {
            playTrack(0);
        }
    }

    @Override
    public void onDeactivate() {
        stopAudio();
        shutdownExecutor();
        taskQueue.clear();
        originalPlaylist.clear();
        currentPlaylist.clear();
        activeConversionTasks.clear();
        conversionStatusText = null;
    }

    private void initExecutor() {
        if (conversionExecutor == null || conversionExecutor.isShutdown()) {
            conversionExecutor = Executors.newSingleThreadExecutor(r -> {
                Thread thread = new Thread(r, "AudioPlayer-Converter");
                thread.setDaemon(true);
                return thread;
            });
        }
    }

    private void shutdownExecutor() {
        if (conversionExecutor != null && !conversionExecutor.isShutdown()) {
            conversionExecutor.shutdownNow();
            conversionExecutor = null;
        }
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        Runnable task;
        while ((task = taskQueue.poll()) != null) {
            task.run();
        }
    }

    @EventHandler
    private void onKey(KeyEvent event) {
        if (mc.currentScreen != null) return;

        if (playPauseKey.get().isPressed()) {
            togglePlayPause();
        }
        if (nextTrackKey.get().isPressed()) {
            nextTrack();
        }
        if (prevTrackKey.get().isPressed()) {
            previousTrack();
        }
        if (toggleMuteKey.get().isPressed()) {
            toggleMute();
        }
    }

    // =========================================================
    // GUI WIDGET CONTROLS
    // =========================================================
    @Override
    public WWidget getWidget(meteordevelopment.meteorclient.gui.GuiTheme theme) {
        WHorizontalList list = theme.horizontalList();

        WButton prevBtn = list.add(theme.button("Previous")).widget();
        prevBtn.action = this::previousTrack;

        WButton playPauseBtn = list.add(theme.button(getPlayPauseLabel())).widget();
        playPauseBtn.action = () -> {
            togglePlayPause();
            playPauseBtn.set(getPlayPauseLabel());
        };

        WButton nextBtn = list.add(theme.button("Next")).widget();
        nextBtn.action = this::nextTrack;

        WButton muteBtn = list.add(theme.button(getMuteLabel())).widget();
        muteBtn.action = () -> {
            toggleMute();
            muteBtn.set(getMuteLabel());
        };

        WButton refreshBtn = list.add(theme.button("Refresh")).widget();
        refreshBtn.action = () -> {
            refreshMusicDirectory();
            info("Music directory refreshed (" + originalPlaylist.size() + " tracks loaded).");
        };

        WButton seekBtn = list.add(theme.button("To Duration")).widget();
        seekBtn.action = () -> seekToDuration(toDuration.get());

        return list;
    }

    private String getPlayPauseLabel() {
        if (currentClip == null || !currentClip.isOpen()) return "Play";
        return currentClip.isRunning() ? "Pause" : "Resume";
    }

    private String getMuteLabel() {
        return isMuted ? "Unmute" : "Mute";
    }

    public void toggleMute() {
        isMuted = !isMuted;
        applyVolume();
    }

    // =========================================================
    // VOLUME CONTROL ENGINE
    // =========================================================
    private void applyVolume() {
        if (currentClip == null || !currentClip.isOpen()) return;

        try {
            if (currentClip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gainControl = (FloatControl) currentClip.getControl(FloatControl.Type.MASTER_GAIN);

                if (isMuted || volume.get() <= 0) {
                    gainControl.setValue(gainControl.getMinimum());
                } else {
                    float volFactor = volume.get() / 100.0f;
                    float min = gainControl.getMinimum();
                    float max = gainControl.getMaximum();
                    float dB = (float) (Math.log10(volFactor) * 20.0);
                    gainControl.setValue(Math.clamp(dB, min, max));
                }
            }
        } catch (Exception e) {
            warning("Failed to adjust volume: " + e.getMessage());
        }
    }

    // =========================================================
    // SEEK / DURATION HELPER METHODS
    // =========================================================
    private long parseDurationToMicros(String value) {
        if (value == null) return -1;

        Matcher matcher = DURATION_PATTERN.matcher(value.trim());
        if (!matcher.matches()) {
            return -1;
        }

        try {
            long hours = Long.parseLong(matcher.group(1));
            long minutes = Long.parseLong(matcher.group(2));
            long seconds = Long.parseLong(matcher.group(3));

            long totalSeconds = (hours * 3600) + (minutes * 60) + seconds;
            return totalSeconds * 1_000_000L;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private void seekToDuration(String value) {
        if (currentClip == null || !currentClip.isOpen()) return;

        long micros = parseDurationToMicros(value);
        if (micros < 0) {
            warning("Invalid timestamp format! Use HH:MM:SS (e.g. 00:01:30).");
            return;
        }

        long totalMicros = currentClip.getMicrosecondLength();
        long targetMicros = Math.min(micros, totalMicros);

        currentClip.setMicrosecondPosition(targetMicros);
    }

    // =========================================================
    // ASYNCHRONOUS AUDIO CONVERSION ENGINE
    // =========================================================
    private String generateMetadataHash(File file) {
        try {
            String input = file.getName() + "_" + file.length() + "_" + file.lastModified();
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                String hex = Integer.toHexString(0xff & hash[i]);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return String.valueOf((file.getName() + file.lastModified()).hashCode());
        }
    }

    private void setConversionStatus(String status) {
        this.conversionStatusText = status;
        this.statusMessageTime = System.currentTimeMillis();
    }

    private void submitConversionTask(File sourceFile, File targetWav) {
        String fileName = sourceFile.getName();

        if (!activeConversionTasks.add(fileName)) return;

        initExecutor();
        conversionExecutor.submit(() -> {
            info("[AudioPlayer] Starting conversion: " + fileName);
            info("[AudioPlayer] Output: .converted/" + targetWav.getName());

            taskQueue.add(() -> setConversionStatus("Converting: " + fileName));

            boolean success = false;
            try {
                AudioAttributes audio = new AudioAttributes();
                audio.setCodec("pcm_s16le");
                audio.setChannels(2);
                audio.setSamplingRate(44100);

                EncodingAttributes attrs = new EncodingAttributes();
                attrs.setOutputFormat("wav");
                attrs.setAudioAttributes(audio);

                Encoder encoder = new Encoder();
                encoder.encode(new MultimediaObject(sourceFile), targetWav, attrs);

                if (targetWav.exists() && targetWav.length() > 0) {
                    success = true;
                    info("[AudioPlayer] Conversion finished: " + fileName);
                } else {
                    throw new IllegalStateException("Generated WAV is empty or missing.");
                }
            } catch (Exception e) {
                warning("[AudioPlayer] Conversion failed: " + fileName + " -> " + e.getMessage());
                if (targetWav.exists()) {
                    targetWav.delete();
                }
            } finally {
                activeConversionTasks.remove(fileName);
                final boolean wasSuccessful = success;

                taskQueue.add(() -> {
                    setConversionStatus(
                        wasSuccessful
                            ? "Converted: " + fileName
                            : "Failed: " + fileName
                    );
                    if (wasSuccessful) {
                        onConversionFinished(sourceFile, targetWav);
                    }
                });
            }
        });
    }

    private void onConversionFinished(File sourceFile, File targetWav) {
        TrackEntry newEntry = new TrackEntry(sourceFile, targetWav);

        boolean contains = originalPlaylist.stream().anyMatch(e -> e.originalFile().equals(sourceFile));
        if (!contains) {
            originalPlaylist.add(newEntry);
            originalPlaylist.sort(Comparator.comparing(e -> e.originalFile().getName()));
            updatePlaylistOrder();

            if (currentClip == null && currentPlaylist.size() == 1) {
                playTrack(0);
            }
        }
    }

    // =========================================================
    // FILE DIRECTORY & CLEANUP MANAGEMENT
    // =========================================================
    private void refreshMusicDirectory() {
        TrackEntry currentActive = (currentIndex >= 0 && currentIndex < currentPlaylist.size()) ? currentPlaylist.get(currentIndex) : null;
        originalPlaylist.clear();

        try {
            File musicDir = new File(mc.runDirectory, "AVE_Addon/Music");
            if (!musicDir.exists() && !musicDir.mkdirs()) {
                warning("Failed to create Music directory: " + musicDir.getAbsolutePath());
                return;
            }

            File cacheDir = new File(musicDir, ".converted");
            if (!cacheDir.exists() && !cacheDir.mkdirs()) {
                warning("Failed to create conversion cache directory: " + cacheDir.getAbsolutePath());
                return;
            }

            File[] files = musicDir.listFiles((dir, name) -> {
                File f = new File(dir, name);
                if (f.isDirectory()) return false;
                String ext = getFileExtension(name).toLowerCase(Locale.ROOT);
                return NATIVE_EXTENSIONS.contains(ext) || CONVERTABLE_EXTENSIONS.contains(ext);
            });

            Set<File> expectedCacheFiles = new HashSet<>();

            if (files != null) {
                Arrays.sort(files, Comparator.comparing(File::getName));
                for (File file : files) {
                    String ext = getFileExtension(file.getName()).toLowerCase(Locale.ROOT);

                    if (NATIVE_EXTENSIONS.contains(ext)) {
                        originalPlaylist.add(new TrackEntry(file, file));
                    } else if (CONVERTABLE_EXTENSIONS.contains(ext)) {
                        String baseName = getCleanFileName(file.getName());
                        String hash = generateMetadataHash(file);
                        File targetWav = new File(cacheDir, baseName + "_" + hash + ".wav");

                        expectedCacheFiles.add(targetWav);

                        if (targetWav.exists() && targetWav.lastModified() >= file.lastModified()) {
                            originalPlaylist.add(new TrackEntry(file, targetWav));
                        } else {
                            submitConversionTask(file, targetWav);
                        }
                    }
                }
            }

            File[] cacheFiles = cacheDir.listFiles((dir, name) -> name.endsWith(".wav"));
            if (cacheFiles != null) {
                for (File cf : cacheFiles) {
                    if (!expectedCacheFiles.contains(cf)) {
                        cf.delete();
                    }
                }
            }

        } catch (Exception e) {
            error("Error reading Music directory: " + e.getMessage());
        }

        updatePlaylistOrder();

        if (currentActive != null && currentPlaylist.contains(currentActive)) {
            currentIndex = currentPlaylist.indexOf(currentActive);
        } else if (!currentPlaylist.isEmpty()) {
            currentIndex = Math.clamp(currentIndex, 0, currentPlaylist.size() - 1);
        }
    }

    private void updatePlaylistOrder() {
        TrackEntry activeEntry = (currentIndex >= 0 && currentIndex < currentPlaylist.size()) ? currentPlaylist.get(currentIndex) : null;

        currentPlaylist.clear();
        currentPlaylist.addAll(originalPlaylist);

        if (shuffle.get()) {
            Collections.shuffle(currentPlaylist);
        }

        if (activeEntry != null && currentPlaylist.contains(activeEntry)) {
            currentIndex = currentPlaylist.indexOf(activeEntry);
        } else {
            currentIndex = 0;
        }
    }

    // =========================================================
    // AUDIO PLAYBACK ENGINE
    // =========================================================
    public void playTrack(int index) {
        if (currentPlaylist.isEmpty()) return;

        if (index < 0) {
            currentIndex = currentPlaylist.size() - 1;
        } else if (index >= currentPlaylist.size()) {
            currentIndex = 0;
        } else {
            currentIndex = index;
        }

        currentTrack = currentPlaylist.get(currentIndex);
        currentLoopRemaining = loopMultiple.get() ? loopCount.get() : 0;

        startTrackPlayback(currentTrack);
    }

    private synchronized void startTrackPlayback(TrackEntry entry) {
        stopAudio();

        if (entry == null || entry.playableWavFile() == null || !entry.playableWavFile().exists()) {
            warning("Playable audio file missing or invalid.");
            nextTrack();
            return;
        }

        long sessionId = currentPlaybackSession.incrementAndGet();

        try (AudioInputStream audioStream = AudioSystem.getAudioInputStream(entry.playableWavFile())) {
            Clip localClip = AudioSystem.getClip();

            localClip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    if (currentPlaybackSession.get() == sessionId && !isPaused && localClip.isOpen() && localClip.getMicrosecondPosition() >= localClip.getMicrosecondLength()) {
                        taskQueue.add(() -> {
                            if (currentPlaybackSession.get() == sessionId) {
                                onTrackFinished();
                            }
                        });
                    }
                }
            });

            localClip.open(audioStream);

            this.currentClip = localClip;
            applyVolume();
            this.currentClip.start();
            isPaused = false;

        } catch (UnsupportedAudioFileException e) {
            warning("Unsupported audio format or corrupted file: " + entry.originalFile().getName());
            nextTrack();
        } catch (IOException | LineUnavailableException e) {
            error("Failed to play audio file: " + entry.originalFile().getName() + " (" + e.getMessage() + ")");
        }
    }

    private void onTrackFinished() {
        if (loopMultiple.get() && currentLoopRemaining > 0) {
            currentLoopRemaining--;
            if (currentTrack != null) {
                startTrackPlayback(currentTrack);
            }
        } else {
            nextTrack();
        }
    }

    public void previousTrack() {
        if (currentPlaylist.isEmpty()) return;

        if (currentClip != null && currentClip.isOpen()) {
            long currentSeconds = currentClip.getMicrosecondPosition() / 1_000_000;
            if (currentSeconds > 3) {
                currentClip.setMicrosecondPosition(0);
                return;
            }
        }

        playTrack(currentIndex - 1);
    }

    public void nextTrack() {
        if (currentPlaylist.isEmpty()) return;
        playTrack(currentIndex + 1);
    }

    public void togglePlayPause() {
        if (currentClip == null || !currentClip.isOpen()) {
            if (!currentPlaylist.isEmpty()) playTrack(currentIndex);
            return;
        }

        if (currentClip.isRunning()) {
            isPaused = true;
            currentClip.stop();
        } else {
            isPaused = false;
            currentClip.start();
        }
    }

    private synchronized void stopAudio() {
        currentPlaybackSession.incrementAndGet();
        if (currentClip != null) {
            isPaused = true;
            if (currentClip.isRunning()) {
                currentClip.stop();
            }
            currentClip.close();
            currentClip = null;
        }
    }

    // =========================================================
    // 2D MINI MUSIC PLAYER HUD RENDERING ENGINE
    // =========================================================
    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (!showHUD.get()) return;

        // Hide HUD when F1 is active and setting is enabled
        if (hideOnF1.get() && mc.options.hudHidden) return;

        float scale = hudSize.get().floatValue();
        float centerX = hudX.get().floatValue();
        float centerY = hudY.get().floatValue();

        TextRenderer textRenderer = TextRenderer.get();

        float truncateWidth = textTruncateWidth.get().floatValue();
        String fullTrackName = (currentTrack != null && currentTrack.originalFile() != null) ? getCleanFileName(currentTrack.originalFile().getName()) : "No Track Loaded";

        float baseWidth = hudWidth.get().floatValue();
        float baseHeight = hudHeight.get().floatValue();

        float scaledWidth = baseWidth * scale;
        float scaledHeight = baseHeight * scale;

        float renderX = centerX - (scaledWidth / 2.0f);
        float renderY = centerY - (scaledHeight / 2.0f);

        float r = 4.0f * scale; // Radius rounded corner

        Renderer2D.COLOR.begin();

        // 1. HUD Background Panel (Rounded Corners via Subdivided Quads)
        // Tengah (Badan utama)
        Renderer2D.COLOR.quad(renderX + r, renderY, scaledWidth - (r * 2), scaledHeight, hudBgColor.get());
        // Sayap Kiri & Kanan
        Renderer2D.COLOR.quad(renderX, renderY + r, r, scaledHeight - (r * 2), hudBgColor.get());
        Renderer2D.COLOR.quad(renderX + scaledWidth - r, renderY + r, r, scaledHeight - (r * 2), hudBgColor.get());

        // 2. HUD Top Accent Line (Rounded Top Left & Right)
        float accentHeight = 2.0f * scale;
        Renderer2D.COLOR.quad(renderX + r, renderY, scaledWidth - (r * 2), accentHeight, hudAccentColor.get());
        Renderer2D.COLOR.quad(renderX + 1.0f, renderY + 1.0f, r, accentHeight - 1.0f, hudAccentColor.get());
        Renderer2D.COLOR.quad(renderX + scaledWidth - r - 1.0f, renderY + 1.0f, r, accentHeight - 1.0f, hudAccentColor.get());

        // 3. Audio Progress Bar Background & Active Fill
        float barX = renderX + (HUD_PADDING * scale);
        float barY = renderY + (Y_PROGRESS_BAR * scale);
        float barFullWidth = scaledWidth - (HUD_PADDING * 2.0f * scale);
        float barHeight = 3.0f * scale;

        Renderer2D.COLOR.quad(barX, barY, barFullWidth, barHeight, new Color(50, 55, 65, 255));

        if (currentClip != null && currentClip.isOpen() && currentClip.getMicrosecondLength() > 0) {
            double progress = (double) currentClip.getMicrosecondPosition() / currentClip.getMicrosecondLength();
            float barActiveWidth = barFullWidth * (float) Math.clamp(progress, 0.0, 1.0);
            Renderer2D.COLOR.quad(barX, barY, barActiveWidth, barHeight, hudAccentColor.get());
        }

        Renderer2D.COLOR.render();

        textRenderer.begin(scale);

        String displayTrackName = truncateText(textRenderer, "♫ " + fullTrackName, truncateWidth - 20.0f);
        String timeText = getFormattedTimeText();
        String indexText = !currentPlaylist.isEmpty() ? (currentIndex + 1) + " / " + currentPlaylist.size() : "0 / 0";
        String modeText = getModeStatusText();

        // Title
        textRenderer.render(
            displayTrackName,
            renderX + (HUD_PADDING * scale),
            renderY + (Y_TITLE * scale),
            new Color(255, 255, 255, 255),
            true
        );

        // Index badge (rata kanan)
        float indexWidth = (float) textRenderer.getWidth(indexText);
        textRenderer.render(
            indexText,
            renderX + scaledWidth - (HUD_PADDING * scale) - indexWidth,
            renderY + (Y_TITLE * scale),
            new Color(160, 160, 170, 255),
            true
        );

        // Time
        textRenderer.render(
            timeText,
            renderX + (HUD_PADDING * scale),
            renderY + (Y_TIME * scale),
            new Color(0, 200, 255, 255),
            true
        );

        // Mode badge (rata kanan)
        float modeWidth = (float) textRenderer.getWidth(modeText);
        textRenderer.render(
            modeText,
            renderX + scaledWidth - (HUD_PADDING * scale) - modeWidth,
            renderY + (Y_TIME * scale),
            new Color(180, 180, 190, 255),
            true
        );

        // Status hint
        String statusHint = getStatusHintText();
        textRenderer.render(
            statusHint,
            renderX + (HUD_PADDING * scale),
            renderY + (Y_STATUS_HINT * scale),
            new Color(140, 140, 150, 255),
            true
        );

        textRenderer.end();
    }

    private String getStatusHintText() {
        if (conversionStatusText != null && (!activeConversionTasks.isEmpty() || System.currentTimeMillis() - statusMessageTime < 3000)) {
            return "⚙ " + conversionStatusText;
        }
        if (isMuted) {
            return "🔇 Muted";
        }
        return (currentClip != null && currentClip.isRunning()) ? "● Playing (" + volume.get() + "%)" : "❚❚ Paused";
    }

    private String truncateText(TextRenderer renderer, String text, float maxWidth) {
        if ((float) renderer.getWidth(text) <= maxWidth) return text;

        String ellipsis = "...";
        String truncated = text;

        while (!truncated.isEmpty() && (float) renderer.getWidth(truncated + ellipsis) > maxWidth) {
            truncated = truncated.substring(0, truncated.length() - 1);
        }

        return truncated + ellipsis;
    }

    private String getFormattedTimeText() {
        if (currentClip == null || !currentClip.isOpen()) return "00:00 / 00:00";

        long currentSec = currentClip.getMicrosecondPosition() / 1_000_000;
        long totalSec = currentClip.getMicrosecondLength() / 1_000_000;

        return String.format(Locale.ROOT, "%02d:%02d / %02d:%02d",
            currentSec / 60, currentSec % 60,
            totalSec / 60, totalSec % 60
        );
    }

    private String getModeStatusText() {
        if (currentPlaylist.isEmpty()) return "Empty";
        if (currentClip == null || !currentClip.isOpen()) return "Stopped";

        List<String> tags = new ArrayList<>();
        if (shuffle.get()) tags.add("Shuffle");
        if (loopMultiple.get() && currentLoopRemaining > 0) tags.add("Repeat: " + currentLoopRemaining + " left");

        if (tags.isEmpty()) return "Normal";
        return String.join(" • ", tags);
    }

    private String getCleanFileName(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        return (dotIndex > 0) ? fileName.substring(0, dotIndex) : fileName;
    }

    private String getFileExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        return (dotIndex > 0) ? fileName.substring(dotIndex + 1) : "";
    }
}
