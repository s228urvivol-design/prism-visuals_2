package dev.prism.visuals;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.util.Util;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Visual-only skin and transfer animation for vanilla container screens. */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
    @Shadow @Final protected AbstractContainerMenu menu;
    @Shadow protected int leftPos;
    @Shadow protected int topPos;
    @Shadow @Final protected int imageWidth;
    @Shadow @Final protected int imageHeight;

    @Unique private Map<Slot, ItemStack> prism$previousStacks;
    @Unique private Map<Slot, MoveAnimation> prism$movingStacks;
    @Unique private boolean prism$hasSnapshot;

    @Unique private boolean prism$dragOriginReady;
    @Unique private float prism$dragOriginX;
    @Unique private float prism$dragOriginY;
    @Unique private boolean prism$dragging;
    @Unique private float prism$carriedX;
    @Unique private float prism$carriedY;
    @Unique private float prism$lastCarriedX;
    @Unique private float prism$lastCarriedY;
    @Unique private boolean prism$hasLastCarriedPosition;
    @Unique private long prism$lastCarryUpdate;

    @Inject(method = "extractSlots", at = @At("HEAD"))
    private void prism$drawRoundedInventory(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                             CallbackInfo ci) {
        boolean playerInventory = (Object) this instanceof InventoryScreen;
        int panel = PrismVisualsClient.currentPanelColor();
        Map<Slot, ItemStack> previousStacks = prism$previousStacks();
        Map<Slot, MoveAnimation> movingStacks = prism$movingStacks();

        if (playerInventory) {
            // Two floating surfaces leave the player preview visible while replacing the flat GUI look.
            PrismVisualsClient.drawRoundedRect(graphics, 2, 2, imageWidth - 4, 72, 10,
                    withAlpha(panel, 0x72));
            PrismVisualsClient.drawRoundedRect(graphics, 2, 78, imageWidth - 4,
                    Math.max(30, imageHeight - 80), 10, withAlpha(panel, 0xC8));
        } else {
            PrismVisualsClient.drawRoundedRect(graphics, -7, -7, imageWidth + 14,
                    imageHeight + 14, 11, withAlpha(panel, 0xC8));
        }

        ItemStack carried = menu.getCarried();
        long now = Util.getMillis();

        for (Slot slot : menu.slots) {
            ItemStack current = slot.getItem();
            ItemStack previous = previousStacks.get(slot);

            if (prism$hasSnapshot && previous != null) {
                if (!previous.isEmpty() && current.isEmpty() && !carried.isEmpty()) {
                    // The item has just been picked up: remember the original slot as the drag start.
                    prism$dragOriginX = leftPos + slot.x;
                    prism$dragOriginY = topPos + slot.y;
                    prism$dragOriginReady = true;
                } else if (stackChanged(previous, current) && !current.isEmpty()) {
                    float fromX = prism$hasLastCarriedPosition
                            ? prism$lastCarriedX - leftPos
                            : mouseX - leftPos - 8.0f;
                    float fromY = prism$hasLastCarriedPosition
                            ? prism$lastCarriedY - topPos
                            : mouseY - topPos - 8.0f;
                    movingStacks.put(slot, new MoveAnimation(fromX, fromY, now));
                }
            }

            int slotColor = 0xD91B2638;
            PrismVisualsClient.drawRoundedRect(graphics, slot.x - 2, slot.y - 2,
                    20, 20, 5, slotColor);
            if (slot.isActive() && mouseX >= leftPos + slot.x - 2 && mouseX < leftPos + slot.x + 18
                    && mouseY >= topPos + slot.y - 2 && mouseY < topPos + slot.y + 18) {
                PrismVisualsClient.drawRoundedRect(graphics, slot.x - 2, slot.y - 2,
                        20, 20, 5, withAlpha(PrismVisualsClient.currentPrimaryColor(), 0x35));
            }
        }
    }

    @Inject(method = "extractSlot", at = @At("HEAD"), cancellable = true)
    private void prism$animateSlotArrival(GuiGraphicsExtractor graphics, Slot slot,
                                          int mouseX, int mouseY, CallbackInfo ci) {
        MoveAnimation animation = prism$movingStacks().get(slot);
        if (animation == null) {
            return;
        }

        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) {
            prism$movingStacks().remove(slot);
            return;
        }

        long elapsed = Math.max(0L, Util.getMillis() - animation.startedAt());
        float progress = Math.min(1.0f, elapsed / 190.0f);
        if (progress >= 1.0f) {
            prism$movingStacks().remove(slot);
            return;
        }

        // Cubic ease-out makes the item glide into its final slot instead of appearing instantly.
        float eased = 1.0f - (float) Math.pow(1.0f - progress, 3.0);
        float x = lerp(animation.fromX(), slot.x, eased);
        float y = lerp(animation.fromY(), slot.y, eased);
        int drawX = Math.round(x);
        int drawY = Math.round(y);

        graphics.item(stack, drawX, drawY);
        graphics.itemDecorations(Minecraft.getInstance().font, stack, drawX, drawY);
        ci.cancel();
    }

    @Inject(method = "extractCarriedItem", at = @At("HEAD"), cancellable = true)
    private void prism$smoothCarriedItem(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                         CallbackInfo ci) {
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty()) {
            prism$dragging = false;
            prism$dragOriginReady = false;
            return;
        }

        float targetX = mouseX - 8.0f;
        float targetY = mouseY - 8.0f;
        long now = Util.getMillis();

        if (!prism$dragging) {
            prism$dragging = true;
            if (prism$dragOriginReady) {
                prism$carriedX = prism$dragOriginX;
                prism$carriedY = prism$dragOriginY;
            } else {
                prism$carriedX = targetX;
                prism$carriedY = targetY;
            }
            prism$lastCarryUpdate = now;
        }

        long elapsed = Math.max(1L, Math.min(50L, now - prism$lastCarryUpdate));
        prism$lastCarryUpdate = now;
        float smoothing = 1.0f - (float) Math.exp(-elapsed / 42.0f);
        prism$carriedX += (targetX - prism$carriedX) * smoothing;
        prism$carriedY += (targetY - prism$carriedY) * smoothing;

        int drawX = Math.round(prism$carriedX);
        int drawY = Math.round(prism$carriedY);
        graphics.item(carried, drawX, drawY);
        graphics.itemDecorations(Minecraft.getInstance().font, carried, drawX, drawY);

        prism$lastCarriedX = prism$carriedX;
        prism$lastCarriedY = prism$carriedY;
        prism$hasLastCarriedPosition = true;
        ci.cancel();
    }

    @Inject(method = "extractSlots", at = @At("TAIL"))
    private void prism$saveSlotSnapshot(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                        CallbackInfo ci) {
        Map<Slot, ItemStack> previousStacks = prism$previousStacks();
        previousStacks.clear();
        for (Slot slot : menu.slots) {
            previousStacks.put(slot, slot.getItem().copy());
        }
        prism$hasSnapshot = true;
    }

    @Unique
    private Map<Slot, ItemStack> prism$previousStacks() {
        if (prism$previousStacks == null) {
            prism$previousStacks = new IdentityHashMap<>();
        }
        return prism$previousStacks;
    }

    @Unique
    private Map<Slot, MoveAnimation> prism$movingStacks() {
        if (prism$movingStacks == null) {
            prism$movingStacks = new IdentityHashMap<>();
        }
        return prism$movingStacks;
    }

    @Unique
    private static boolean stackChanged(ItemStack before, ItemStack after) {
        if (before.isEmpty() != after.isEmpty()) {
            return true;
        }
        if (before.isEmpty()) {
            return false;
        }
        return before.getItem() != after.getItem() || before.getCount() != after.getCount();
    }

    @Unique
    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    @Unique
    private static float lerp(float from, float to, float amount) {
        return from + (to - from) * amount;
    }
}
