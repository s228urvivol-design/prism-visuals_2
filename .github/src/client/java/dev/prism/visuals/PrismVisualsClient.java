package dev.prism.visuals;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * Client-only visual overlay. It does not change gameplay or send data to servers.
 */
public final class PrismVisualsClient implements ClientModInitializer {
    private static final String MOD_ID = "prismvisuals";

    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(MOD_ID, "main")
    );

    private static final KeyMapping NEXT_THEME = KeyMappingHelper.registerKeyMapping(
            new KeyMapping(
                    "key.prismvisuals.next_theme",
                    InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_F6,
                    CATEGORY
            )
    );

    private static final KeyMapping TOGGLE_HUD = KeyMappingHelper.registerKeyMapping(
            new KeyMapping(
                    "key.prismvisuals.toggle_hud",
                    InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_F7,
                    CATEGORY
            )
    );

    private static final Theme[] THEMES = {
            new Theme("NEON", 0xFF43E8FF, 0xFF9B5CFF, 0xD9101426),
            new Theme("ROYAL", 0xFFB88CFF, 0xFFFFD477, 0xD91A1428),
            new Theme("BLOSSOM", 0xFFFF6FAE, 0xFFFFC078, 0xD9221421),
            new Theme("MINT", 0xFF65F2C2, 0xFF6DA9FF, 0xD9112022)
    };

    private static int themeIndex = 0;
    private static boolean hudEnabled = true;
    private static float animatedHotbarSelection = Float.NaN;
    private static long lastHotbarFrameMillis;

    @Override
    public void onInitializeClient() {
        // Replace the vanilla hotbar renderer while preserving its vanilla HUD visibility condition.
        HudElementRegistry.replaceElement(
                VanillaHudElements.HOTBAR,
                vanillaElement -> PrismVisualsClient::renderCustomHotbar
        );

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "main_hud"),
                PrismVisualsClient::renderHud
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (NEXT_THEME.consumeClick()) {
                themeIndex = (themeIndex + 1) % THEMES.length;
            }

            while (TOGGLE_HUD.consumeClick()) {
                hudEnabled = !hudEnabled;
            }
        });
    }


    private static void renderCustomHotbar(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!hudEnabled || minecraft.player == null || minecraft.gui.screen() != null) {
            return;
        }

        int guiWidth = graphics.guiWidth();
        int guiHeight = graphics.guiHeight();
        int slotSize = 24;
        int gap = 2;
        int step = slotSize + gap;
        int slotsWidth = slotSize * 9 + gap * 8;
        int startX = (guiWidth - slotsWidth) / 2;
        int panelX = startX - 8;
        int panelY = guiHeight - 45;
        int panelWidth = slotsWidth + 16;
        int panelHeight = 38;

        long now = Util.getMillis();
        long elapsed = lastHotbarFrameMillis == 0L ? 16L : Math.max(1L, Math.min(50L, now - lastHotbarFrameMillis));
        lastHotbarFrameMillis = now;

        int selected = minecraft.player.getInventory().getSelectedSlot();
        float targetX = startX + selected * step;
        if (Float.isNaN(animatedHotbarSelection)) {
            animatedHotbarSelection = targetX;
        }
        float smoothing = 1.0f - (float) Math.exp(-elapsed / 48.0f);
        animatedHotbarSelection += (targetX - animatedHotbarSelection) * smoothing;

        Theme theme = THEMES[themeIndex];
        float pulse = (float) (0.5 + 0.5 * Math.sin(now / 850.0));
        int accent = mixColor(theme.primary(), theme.secondary(), pulse);

        drawRoundedRect(graphics, panelX, panelY, panelWidth, panelHeight, 11, theme.panel());
        drawRoundedRect(graphics, panelX + 1, panelY + 1, panelWidth - 2, panelHeight - 2, 10, 0x30FFFFFF);

        for (int slot = 0; slot < 9; slot++) {
            int x = startX + slot * step;
            drawRoundedRect(graphics, x, panelY + 6, slotSize, 26, 6, 0x5520273A);
        }

        drawRoundedRect(graphics,
                Math.round(animatedHotbarSelection) - 1, panelY + 3,
                slotSize + 2, 32, 9, 0x70405070);
        drawRoundedRect(graphics,
                Math.round(animatedHotbarSelection), panelY + 4,
                slotSize, 30, 8, mixColor(theme.panel(), accent, 0.42f));

        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = minecraft.player.getInventory().getItem(slot);
            if (!stack.isEmpty()) {
                int itemX = startX + slot * step + 4;
                int itemY = panelY + 10;
                graphics.item(stack, itemX, itemY);
                graphics.itemDecorations(minecraft.font, stack, itemX, itemY);
            }
        }
    }

    /** Draws a true rounded rectangle using horizontal scanlines, compatible with the 26.3 GUI extractor. */
    public static void drawRoundedRect(GuiGraphicsExtractor graphics, int x, int y,
                                       int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int r = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
        if (r == 0) {
            graphics.fill(x, y, x + width, y + height, color);
            return;
        }

        for (int row = 0; row < height; row++) {
            double distanceFromCorner;
            if (row < r) {
                distanceFromCorner = r - (row + 0.5);
            } else if (row >= height - r) {
                distanceFromCorner = row - (height - r - 0.5);
            } else {
                distanceFromCorner = 0.0;
            }

            int inset = distanceFromCorner <= 0.0
                    ? 0
                    : (int) Math.ceil(r - Math.sqrt(Math.max(0.0, r * r - distanceFromCorner * distanceFromCorner)));
            graphics.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
        }
    }

    public static int currentPrimaryColor() {
        return THEMES[themeIndex].primary();
    }

    public static int currentPanelColor() {
        return THEMES[themeIndex].panel();
    }

    private static void renderHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!hudEnabled || minecraft.player == null) {
            return;
        }

        Theme theme = THEMES[themeIndex];
        double time = Util.getMillis() / 850.0;
        float pulse = (float) (0.5 + 0.5 * Math.sin(time));
        int animatedAccent = mixColor(theme.primary(), theme.secondary(), pulse);

        int left = 10;
        int top = 10;
        int right = 184;
        int bottom = 68;

        // Layered translucent card, narrow accent rails, and a softly animated header.
        graphics.fill(left, top, right, bottom, theme.panel());
        graphics.fill(left, top, right, top + 2, animatedAccent);
        graphics.fill(left, top, left + 3, bottom, theme.primary());
        graphics.fill(left + 8, top + 8, left + 9, bottom - 8, 0x664A5268);

        graphics.text(minecraft.font, "PRISM VISUALS", left + 15, top + 8, 0xFFFFFFFF, true);
        graphics.text(minecraft.font, "STYLE  /  " + theme.name(), left + 15, top + 21, animatedAccent, true);

        BlockPos position = minecraft.player.blockPosition();
        String coordinates = "XYZ  "
                + position.getX() + "  "
                + position.getY() + "  "
                + position.getZ();
        graphics.text(minecraft.font, coordinates, left + 15, top + 36, 0xFFE7EAF3, false);

        graphics.text(minecraft.font, "F6  NEXT STYLE    F7  HUD ON/OFF",
                left + 15, top + 48, 0xFF9BA7BC, false);

        // A small pulse marker gives the panel a little movement without heavy rendering.
        int markerWidth = 12 + Math.round(20 * pulse);
        graphics.fill(right - 10 - markerWidth, bottom - 3, right - 10, bottom - 2, animatedAccent);
    }

    private static int mixColor(int from, int to, float amount) {
        float t = Math.max(0.0f, Math.min(1.0f, amount));
        int a = lerpChannel((from >>> 24) & 0xFF, (to >>> 24) & 0xFF, t);
        int r = lerpChannel((from >>> 16) & 0xFF, (to >>> 16) & 0xFF, t);
        int g = lerpChannel((from >>> 8) & 0xFF, (to >>> 8) & 0xFF, t);
        int b = lerpChannel(from & 0xFF, to & 0xFF, t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int lerpChannel(int from, int to, float amount) {
        return Math.round(from + (to - from) * amount);
    }

    private record Theme(String name, int primary, int secondary, int panel) {
    }
}
