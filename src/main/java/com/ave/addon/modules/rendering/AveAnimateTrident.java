package com.ave.addon.modules.rendering;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveAnimateTrident extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgAnim = settings.createGroup("Animation");
    private final SettingGroup sgCharge = settings.createGroup("Charge Transformation");
    private final SettingGroup sgDashMain = settings.createGroup("Dash: Mainhand");
    private final SettingGroup sgDashOff = settings.createGroup("Dash: Offhand");
    private final SettingGroup sgTest = settings.createGroup("Real Test Mode");

    private enum HandTarget {
        MainHand,
        OffHand,
        Both
    }

    private enum TriggerHand {
        MainHand,
        OffHand,
        Either
    }

    private enum Curve {
        Linear,
        Smooth,
        EaseOut
    }

    private enum TransformMode {
        /** Seluruh transform diterapkan sebelum posisi vanilla (perilaku lama, berputar di pusat kamera). */
        Legacy,
        /** Position di view-space, Rotation & Scale berputar/membesar di titik item itu sendiri. */
        ItemPivot
    }

    // --- GENERAL ---
    private final Setting<Boolean> onlyWhenUsing = sgGeneral.add(new BoolSetting.Builder()
        .name("only-when-using")
        .description("Only activates the animation when using the trident.")
        .defaultValue(false)
        .build()
    );

    private final Setting<HandTarget> targetHand = sgGeneral.add(new EnumSetting.Builder<HandTarget>()
        .name("target-hand")
        .description("Which hands will be affected by the animation.")
        .defaultValue(HandTarget.Both)
        .build()
    );

    private final Setting<TriggerHand> triggerHand = sgGeneral.add(new EnumSetting.Builder<TriggerHand>()
        .name("trigger-hand")
        .description("Which hand must hold the Riptide trident to trigger the dash animation. The other hand becomes the 'other hand'.")
        .defaultValue(TriggerHand.Either)
        .build()
    );

    private final Setting<Boolean> transformTridentHand = sgGeneral.add(new BoolSetting.Builder()
        .name("transform-trident-hand")
        .description("Apply the dash transform to the hand that holds the dashing trident.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> transformOtherHand = sgGeneral.add(new BoolSetting.Builder()
        .name("transform-other-hand")
        .description("Apply the dash transform to whatever item is in the hand next to the dashing trident.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> otherHandDelay = sgGeneral.add(new DoubleSetting.Builder()
        .name("other-hand-delay")
        .description("Delay in seconds after the dash starts before the other hand starts animating.")
        .defaultValue(0.0)
        .min(0.0)
        .sliderRange(0.0, 1.0)
        .build()
    );

    // --- ANIMATION ---
    private final Setting<Double> transitionIn = sgAnim.add(new DoubleSetting.Builder()
        .name("transition-in-time")
        .description("Seconds to go from the normal pose to the animated pose.")
        .defaultValue(0.25)
        .min(0.0)
        .sliderRange(0.0, 2.0)
        .build()
    );

    private final Setting<Double> transitionOut = sgAnim.add(new DoubleSetting.Builder()
        .name("transition-out-time")
        .description("Seconds to go from the animated pose back to the normal pose.")
        .defaultValue(0.25)
        .min(0.0)
        .sliderRange(0.0, 2.0)
        .build()
    );

    private final Setting<Curve> animationCurve = sgAnim.add(new EnumSetting.Builder<Curve>()
        .name("animation-curve")
        .description("Easing used for all transitions.")
        .defaultValue(Curve.Smooth)
        .build()
    );

    // --- CHARGE CONFIG ---
    private final Setting<Boolean> enableCharge = sgCharge.add(new BoolSetting.Builder()
        .name("enable-charge")
        .description("Apply the charge transformation to the trident hand while charging. Disable for dash-only animation.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> cPosX = sgCharge.add(new DoubleSetting.Builder().name("charge-position-x").defaultValue(0.0).noSlider().build());
    private final Setting<Double> cPosY = sgCharge.add(new DoubleSetting.Builder().name("charge-position-y").defaultValue(-0.4).noSlider().build());
    private final Setting<Double> cPosZ = sgCharge.add(new DoubleSetting.Builder().name("charge-position-z").defaultValue(0.0).noSlider().build());
    private final Setting<Double> cRotX = sgCharge.add(new DoubleSetting.Builder().name("charge-rotation-x").defaultValue(-45.0).noSlider().build());
    private final Setting<Double> cRotY = sgCharge.add(new DoubleSetting.Builder().name("charge-rotation-y").defaultValue(0.0).noSlider().build());
    private final Setting<Double> cRotZ = sgCharge.add(new DoubleSetting.Builder().name("charge-rotation-z").defaultValue(180.0).noSlider().build());
    private final Setting<Double> cScaleX = sgCharge.add(new DoubleSetting.Builder().name("charge-scale-x").defaultValue(1.0).noSlider().build());
    private final Setting<Double> cScaleY = sgCharge.add(new DoubleSetting.Builder().name("charge-scale-y").defaultValue(1.0).noSlider().build());
    private final Setting<Double> cScaleZ = sgCharge.add(new DoubleSetting.Builder().name("charge-scale-z").defaultValue(1.0).noSlider().build());

    // --- DASH: MAINHAND CONFIG (dipakai untuk item yang berada di MAINHAND saat dash) ---
    private final Setting<Boolean> enableMainhandDash = sgDashMain.add(new BoolSetting.Builder()
        .name("enable-mainhand-dash")
        .description("Enable or disable the custom mainhand animation during dash.")
        .defaultValue(true)
        .build()
    );

    private final Setting<TransformMode> mainMode = sgDashMain.add(new EnumSetting.Builder<TransformMode>()
        .name("mainhand-transform-mode")
        .description("Legacy: old behaviour. ItemPivot: position is screen-based, rotation and scale pivot around the item itself.")
        .defaultValue(TransformMode.Legacy)
        .visible(enableMainhandDash::get)
        .build()
    );

    private final Setting<Double> dMainPosX = sgDashMain.add(new DoubleSetting.Builder().name("mainhand-dash-pos-x").defaultValue(0.0).noSlider().visible(enableMainhandDash::get).build());
    private final Setting<Double> dMainPosY = sgDashMain.add(new DoubleSetting.Builder().name("mainhand-dash-pos-y").defaultValue(-0.8).noSlider().visible(enableMainhandDash::get).build());
    private final Setting<Double> dMainPosZ = sgDashMain.add(new DoubleSetting.Builder().name("mainhand-dash-pos-z").defaultValue(0.0).noSlider().visible(enableMainhandDash::get).build());
    private final Setting<Double> dMainRotX = sgDashMain.add(new DoubleSetting.Builder().name("mainhand-dash-rot-x").defaultValue(-90.0).noSlider().visible(enableMainhandDash::get).build());
    private final Setting<Double> dMainRotY = sgDashMain.add(new DoubleSetting.Builder().name("mainhand-dash-rot-y").defaultValue(0.0).noSlider().visible(enableMainhandDash::get).build());
    private final Setting<Double> dMainRotZ = sgDashMain.add(new DoubleSetting.Builder().name("mainhand-dash-rot-z").defaultValue(360.0).noSlider().visible(enableMainhandDash::get).build());
    private final Setting<Double> dMainScaleX = sgDashMain.add(new DoubleSetting.Builder().name("mainhand-dash-scale-x").defaultValue(1.0).noSlider().visible(enableMainhandDash::get).build());
    private final Setting<Double> dMainScaleY = sgDashMain.add(new DoubleSetting.Builder().name("mainhand-dash-scale-y").defaultValue(1.0).noSlider().visible(enableMainhandDash::get).build());
    private final Setting<Double> dMainScaleZ = sgDashMain.add(new DoubleSetting.Builder().name("mainhand-dash-scale-z").defaultValue(1.0).noSlider().visible(enableMainhandDash::get).build());

    // --- DASH: OFFHAND CONFIG (dipakai untuk item yang berada di OFFHAND saat dash) ---
    private final Setting<Boolean> enableOffhandDash = sgDashOff.add(new BoolSetting.Builder()
        .name("enable-offhand-dash")
        .description("Enable or disable custom offhand animation during dash.")
        .defaultValue(true)
        .build()
    );

    private final Setting<TransformMode> offMode = sgDashOff.add(new EnumSetting.Builder<TransformMode>()
        .name("offhand-transform-mode")
        .description("Legacy: old behaviour. ItemPivot: position is screen-based, rotation and scale pivot around the item itself.")
        .defaultValue(TransformMode.ItemPivot)
        .visible(enableOffhandDash::get)
        .build()
    );

    private final Setting<Double> dOffPosX = sgDashOff.add(new DoubleSetting.Builder().name("offhand-dash-pos-x").defaultValue(0.5).noSlider().visible(enableOffhandDash::get).build());
    private final Setting<Double> dOffPosY = sgDashOff.add(new DoubleSetting.Builder().name("offhand-dash-pos-y").defaultValue(-0.5).noSlider().visible(enableOffhandDash::get).build());
    private final Setting<Double> dOffPosZ = sgDashOff.add(new DoubleSetting.Builder().name("offhand-dash-pos-z").defaultValue(0.0).noSlider().visible(enableOffhandDash::get).build());
    private final Setting<Double> dOffRotX = sgDashOff.add(new DoubleSetting.Builder().name("offhand-dash-rot-x").defaultValue(-90.0).noSlider().visible(enableOffhandDash::get).build());
    private final Setting<Double> dOffRotY = sgDashOff.add(new DoubleSetting.Builder().name("offhand-dash-rot-y").defaultValue(0.0).noSlider().visible(enableOffhandDash::get).build());
    private final Setting<Double> dOffRotZ = sgDashOff.add(new DoubleSetting.Builder().name("offhand-dash-rot-z").defaultValue(180.0).noSlider().visible(enableOffhandDash::get).build());
    private final Setting<Double> dOffScaleX = sgDashOff.add(new DoubleSetting.Builder().name("offhand-dash-scale-x").defaultValue(1.0).noSlider().visible(enableOffhandDash::get).build());
    private final Setting<Double> dOffScaleY = sgDashOff.add(new DoubleSetting.Builder().name("offhand-dash-scale-y").defaultValue(1.0).noSlider().visible(enableOffhandDash::get).build());
    private final Setting<Double> dOffScaleZ = sgDashOff.add(new DoubleSetting.Builder().name("offhand-dash-scale-z").defaultValue(1.0).noSlider().visible(enableOffhandDash::get).build());

    // --- REAL TEST MODE ---
    private final Setting<Boolean> testMode = sgTest.add(new BoolSetting.Builder()
        .name("test-mode")
        .description("Force real-world testing without actual riptide weather/water. A trident must still be held.")
        .defaultValue(false)
        .build()
    );

    private enum TestAction {
        ForceCharge,
        ForceDash
    }

    private final Setting<TestAction> testAction = sgTest.add(new EnumSetting.Builder<TestAction>()
        .name("test-action")
        .description("Choose animation state to simulate.")
        .defaultValue(TestAction.ForceCharge)
        .visible(testMode::get)
        .build()
    );

    // --- ANIMATION STATE ---

    /** Batas dt supaya lag spike / render yang lama tidak membuat animasi loncat. */
    private static final float MAX_DELTA = 0.1f;
    /** Di bawah nilai ini transform dianggap sudah selesai (identity). */
    private static final float EPSILON = 0.001f;

    /** Progress 0..1 (linear) transform untuk mainhand. Independen dari offhand. */
    private float mainAnimationFactor = 0.0f;
    /** Progress 0..1 (linear) transform untuk offhand. Independen dari mainhand. */
    private float offAnimationFactor = 0.0f;
    /** Mainhand: 0 = pose Charge, 1 = pose Dash. */
    private float mainDashBlend = 0.0f;
    /** Offhand: 0 = pose Charge, 1 = pose Dash. */
    private float offDashBlend = 0.0f;

    /** Berapa detik dash sudah berjalan (untuk other-hand-delay). */
    private float dashElapsed = 0.0f;
    /** Hand terakhir yang dipakai men-charge Trident (untuk kasus dua-duanya Trident). */
    private Hand lastChargeHand = Hand.MAIN_HAND;

    private long lastUpdateNanos = 0L;

    public AveAnimateTrident(Category category) {
        super(category, "ave-animate-trident", "Custom trident animations supporting any item in the other hand during dash.");
    }

    @Override
    public void onActivate() {
        resetState();
    }

    @Override
    public void onDeactivate() {
        resetState();
    }

    /** Tampil di samping nama module pada Active Modules. */
    @Override
    public String getInfoString() {
        if (mc.player == null) return null;
        Hand trident = findTridentHand();
        if (trident == null) return null;
        String side = trident == Hand.MAIN_HAND ? "Main" : "Off";
        if (isDashing()) return "Dash " + side;
        if (mc.player.isUsingItem()) return "Charge " + side;
        return null;
    }

    private void resetProgress() {
        mainAnimationFactor = 0.0f;
        offAnimationFactor = 0.0f;
        mainDashBlend = 0.0f;
        offDashBlend = 0.0f;
        dashElapsed = 0.0f;
    }

    private void resetState() {
        resetProgress();
        lastChargeHand = Hand.MAIN_HAND;
        lastUpdateNanos = 0L;
    }

    // ------------------------------------------------------------------
    // STATE DETECTION (murni: tidak mengubah apa pun)
    // ------------------------------------------------------------------

    /**
     * Hand yang memegang Trident pemicu Riptide, atau null jika tidak ada.
     * Trident hanya dipakai untuk menentukan STATE dash dan siapa "tangan Trident"-nya.
     * Item di tangan lainnya boleh apa pun.
     */
    private Hand findTridentHand() {
        if (mc.player == null) return null;

        TriggerHand trigger = triggerHand.get();
        boolean main = trigger != TriggerHand.OffHand && mc.player.getMainHandStack().isOf(Items.TRIDENT);
        boolean off = trigger != TriggerHand.MainHand && mc.player.getOffHandStack().isOf(Items.TRIDENT);

        if (main && off) return lastChargeHand == Hand.OFF_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
        if (main) return Hand.MAIN_HAND;
        if (off) return Hand.OFF_HAND;
        return null;
    }

    private boolean isHandTargeted(Hand hand) {
        HandTarget target = targetHand.get();
        if (target == HandTarget.Both) return true;
        return (target == HandTarget.MainHand) == (hand == Hand.MAIN_HAND);
    }

    /** True saat ada Trident pemicu dan Riptide dash sedang berjalan (atau dipaksa oleh test mode). */
    public boolean isDashing() {
        if (mc.player == null || findTridentHand() == null) return false;
        if (testMode.get()) return testAction.get() == TestAction.ForceDash;
        return mc.player.isUsingRiptide();
    }

    private boolean isHandDashEnabled(Hand hand) {
        return hand == Hand.OFF_HAND ? enableOffhandDash.get() : enableMainhandDash.get();
    }

    /** Apakah hand ini boleh menerima transform dash (semua toggle diperhitungkan). */
    private boolean isDashAllowed(Hand hand, boolean isTridentHand) {
        if (!isHandTargeted(hand) || !isHandDashEnabled(hand)) return false;
        return isTridentHand ? transformTridentHand.get() : transformOtherHand.get();
    }

    public boolean usesItemPivot(Hand hand) {
        TransformMode mode = hand == Hand.OFF_HAND ? offMode.get() : mainMode.get();
        return mode == TransformMode.ItemPivot;
    }

    // ------------------------------------------------------------------
    // STATE UPDATE (berbasis waktu nyata -> aman dipanggil berkali-kali per frame)
    // ------------------------------------------------------------------

    public void updateSmoothFactors() {
        long now = System.nanoTime();
        float dt = (lastUpdateNanos == 0L) ? 0.0f : (now - lastUpdateNanos) / 1_000_000_000.0f;
        lastUpdateNanos = now;
        dt = Math.max(0.0f, Math.min(dt, MAX_DELTA));

        if (mc.player == null) {
            resetProgress();
            return;
        }

        // Catat hand yang sedang men-charge Trident (dipakai jika kedua tangan memegang Trident).
        if (mc.player.isUsingItem()) {
            Hand active = mc.player.getActiveHand();
            if (mc.player.getStackInHand(active).isOf(Items.TRIDENT)) lastChargeHand = active;
        }

        Hand tridentHand = findTridentHand();

        // Tidak ada Trident pemicu -> tidak ada transform khusus sama sekali.
        if (tridentHand == null) {
            resetProgress();
            return;
        }

        boolean dashing = isDashing();
        dashElapsed = dashing ? dashElapsed + dt : 0.0f;

        stepHand(Hand.MAIN_HAND, tridentHand, dashing, dt);
        stepHand(Hand.OFF_HAND, tridentHand, dashing, dt);
    }

    private void stepHand(Hand hand, Hand tridentHand, boolean dashing, float dt) {
        boolean isTrident = hand == tridentHand;
        boolean dashAllowed = dashing && isDashAllowed(hand, isTrident);

        boolean active;
        boolean snapBlend;
        float blendTarget;

        if (isTrident) {
            if (enableCharge.get()) {
                // Tangan Trident: pose Charge, lalu blend ke pose Dash saat Riptide.
                active = isHandTargeted(hand) && (testMode.get() || !onlyWhenUsing.get() || mc.player.isUsingItem() || dashAllowed);
                blendTarget = dashAllowed ? 1.0f : 0.0f;
                snapBlend = false;
            } else {
                // Dash-only: langsung memakai pose Dash.
                active = dashAllowed;
                blendTarget = 1.0f;
                snapBlend = true;
            }
        } else {
            // Tangan lawan: hanya pose Dash miliknya sendiri, hanya saat dash (setelah delay).
            active = dashAllowed && dashElapsed >= otherHandDelay.get().floatValue();
            blendTarget = 1.0f;
            snapBlend = true;
        }

        float in = Math.max(0.0f, transitionIn.get().floatValue());
        float out = Math.max(0.0f, transitionOut.get().floatValue());

        float factor = hand == Hand.OFF_HAND ? offAnimationFactor : mainAnimationFactor;
        float blend = hand == Hand.OFF_HAND ? offDashBlend : mainDashBlend;

        float factorTarget = active ? 1.0f : 0.0f;
        factor = moveToward(factor, factorTarget, dt, factorTarget > factor ? in : out);

        if (snapBlend) blend = 1.0f;
        else blend = moveToward(blend, blendTarget, dt, blendTarget > blend ? in : out);

        if (hand == Hand.OFF_HAND) {
            offAnimationFactor = factor;
            offDashBlend = blend;
        } else {
            mainAnimationFactor = factor;
            mainDashBlend = blend;
        }
    }

    /** Bergerak linear menuju target dengan durasi penuh 0->1 = duration detik. */
    private float moveToward(float current, float target, float dt, float duration) {
        if (duration <= 0.0001f) return target;
        float step = dt / duration;
        if (current < target) return Math.min(target, current + step);
        return Math.max(target, current - step);
    }

    // ------------------------------------------------------------------
    // QUERY UNTUK MIXIN (murni: tidak mengubah state)
    // ------------------------------------------------------------------

    /** True selama progress > 0, sehingga fade-out setelah dash selesai tetap dirender. */
    public boolean shouldAnimateHand(Hand hand) {
        if (!isActive() || mc.player == null) return false;
        return getRawFactor(hand) > EPSILON;
    }

    private float getRawFactor(Hand hand) {
        return hand == Hand.OFF_HAND ? offAnimationFactor : mainAnimationFactor;
    }

    private float curve(float p) {
        p = Math.max(0.0f, Math.min(1.0f, p));
        switch (animationCurve.get()) {
            case Linear:
                return p;
            case EaseOut: {
                float q = 1.0f - p;
                return 1.0f - q * q * q;
            }
            default:
                return p * p * (3.0f - 2.0f * p);
        }
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }

    /**
     * pose = lerp(Charge, Dash hand ini, dashBlend), lalu blend dari identity ke pose
     * memakai progress hand tersebut (dengan easing).
     */
    private float resolve(Hand hand, Setting<Double> charge, Setting<Double> dashMain, Setting<Double> dashOff, float identity) {
        boolean off = hand == Hand.OFF_HAND;
        float dash = (off ? dashOff : dashMain).get().floatValue();
        float blend = curve(off ? offDashBlend : mainDashBlend);
        float pose = lerp(charge.get().floatValue(), dash, blend);
        return lerp(identity, pose, curve(getRawFactor(hand)));
    }

    public float getPosX(Hand hand) { return resolve(hand, cPosX, dMainPosX, dOffPosX, 0.0f); }
    public float getPosY(Hand hand) { return resolve(hand, cPosY, dMainPosY, dOffPosY, 0.0f); }
    public float getPosZ(Hand hand) { return resolve(hand, cPosZ, dMainPosZ, dOffPosZ, 0.0f); }
    public float getRotX(Hand hand) { return resolve(hand, cRotX, dMainRotX, dOffRotX, 0.0f); }
    public float getRotY(Hand hand) { return resolve(hand, cRotY, dMainRotY, dOffRotY, 0.0f); }
    public float getRotZ(Hand hand) { return resolve(hand, cRotZ, dMainRotZ, dOffRotZ, 0.0f); }
    public float getScaleX(Hand hand) { return resolve(hand, cScaleX, dMainScaleX, dOffScaleX, 1.0f); }
    public float getScaleY(Hand hand) { return resolve(hand, cScaleY, dMainScaleY, dOffScaleY, 1.0f); }
    public float getScaleZ(Hand hand) { return resolve(hand, cScaleZ, dMainScaleZ, dOffScaleZ, 1.0f); }
}
