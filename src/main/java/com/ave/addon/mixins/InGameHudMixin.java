package com.ave.addon.mixins;

import com.ave.addon.modules.hud.AveModifiedScoreboard;
import com.ave.addon.utils.PlaceholderResolver;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Mixin(InGameHud.class)
public class InGameHudMixin {

    private static final Pattern HEX_PATTERN = Pattern.compile("(&#|#|§x§[0-9a-fA-F]§[0-9a-fA-F]§[0-9a-fA-F]§[0-9a-fA-F]§[0-9a-fA-F]§[0-9a-fA-F])([0-9a-fA-F]{6})");

    @Inject(method = "renderScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void onRenderScoreboardSidebar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        AveModifiedScoreboard module = Modules.get().get(AveModifiedScoreboard.class);
        if (module != null && module.isActive()) {
            renderCustomScoreboard(context, module.getCustomHeader(), module.getCustomLines());
            ci.cancel();
        }
    }

    private void renderCustomScoreboard(DrawContext context, String rawHeader, List<String> rawLines) {
        net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
        if (mc.textRenderer == null) return;

        // RESOLVE PLACEHOLDERS DAHULU SEBELUM PARSE FORMATTING
        String resolvedHeader = PlaceholderResolver.parse(rawHeader);

        int padding = 4;
        int listSize = rawLines.size();
        int fontHeight = mc.textRenderer.fontHeight;

        Text headerTextComponent = parseLegacyAndHexText(resolvedHeader);

        int maxWidth = mc.textRenderer.getWidth(headerTextComponent);
        Text[] lineComponents = new Text[listSize];

        for (int i = 0; i < listSize; i++) {
            String resolvedLine = PlaceholderResolver.parse(rawLines.get(i));
            lineComponents[i] = parseLegacyAndHexText(resolvedLine);
            int w = mc.textRenderer.getWidth(lineComponents[i]);
            if (w > maxWidth) maxWidth = w;
        }

        int panelWidth = maxWidth + padding * 2;
        int screenWidth = mc.getWindow().getScaledWidth();
        int screenHeight = mc.getWindow().getScaledHeight();

        int xRight = screenWidth - 2;
        int xLeft = xRight - panelWidth;
        int yTop = screenHeight / 2 - (listSize * fontHeight) / 2;

        int bgHeaderColor = 0x60000000;
        int bgBodyColor = 0x40000000;

        context.fill(xLeft, yTop - fontHeight - 2, xRight, yTop - 1, bgHeaderColor);
        context.fill(xLeft, yTop - 1, xRight, yTop + (listSize * fontHeight) + 1, bgBodyColor);

        int headerX = xLeft + (panelWidth - mc.textRenderer.getWidth(headerTextComponent)) / 2;
        context.drawText(mc.textRenderer, headerTextComponent, headerX, yTop - fontHeight - 1, 0xFFFFFFFF, false);

        int currentY = yTop;
        for (Text lineText : lineComponents) {
            context.drawText(mc.textRenderer, lineText, xLeft + padding, currentY, 0xFFFFFFFF, false);
            currentY += fontHeight;
        }
    }

    private Text parseLegacyAndHexText(String input) {
        if (input == null || input.isEmpty()) return Text.empty();

        Matcher matcher = HEX_PATTERN.matcher(input);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String hex = matcher.group(2);
            matcher.appendReplacement(sb, "§#" + hex);
        }
        matcher.appendTail(sb);
        String processed = sb.toString();

        MutableText root = Text.empty();
        String[] parts = processed.split("(?=§([0-9a-fk-or]|#[0-9a-fA-F]{6}))");

        Style currentStyle = Style.EMPTY;

        for (String part : parts) {
            if (part.isEmpty()) continue;

            if (part.startsWith("§") && part.length() >= 2) {
                if (part.startsWith("§#") && part.length() >= 8) {
                    String hexCode = "#" + part.substring(2, 8);
                    TextColor textColor = TextColor.parse(hexCode).getOrThrow();
                    currentStyle = currentStyle.withColor(textColor);
                    String content = part.substring(8);
                    if (!content.isEmpty()) {
                        root.append(Text.literal(content).setStyle(currentStyle));
                    }
                } else {
                    char code = Character.toLowerCase(part.charAt(1));
                    Formatting formatting = Formatting.byCode(code);

                    if (formatting != null) {
                        if (formatting == Formatting.RESET) {
                            currentStyle = Style.EMPTY;
                        } else if (formatting.isColor()) {
                            currentStyle = currentStyle.withColor(formatting);
                        } else if (formatting == Formatting.BOLD) {
                            currentStyle = currentStyle.withBold(true);
                        } else if (formatting == Formatting.ITALIC) {
                            currentStyle = currentStyle.withItalic(true);
                        } else if (formatting == Formatting.UNDERLINE) {
                            currentStyle = currentStyle.withUnderline(true);
                        } else if (formatting == Formatting.STRIKETHROUGH) {
                            currentStyle = currentStyle.withStrikethrough(true);
                        } else if (formatting == Formatting.OBFUSCATED) {
                            currentStyle = currentStyle.withObfuscated(true);
                        }
                    }

                    String content = part.substring(2);
                    if (!content.isEmpty()) {
                        root.append(Text.literal(content).setStyle(currentStyle));
                    }
                }
            } else {
                root.append(Text.literal(part).setStyle(currentStyle));
            }
        }

        return root;
    }
}
