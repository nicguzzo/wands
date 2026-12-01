package net.nicguzzo.wands.client.handbook;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
//? if >= 1.21.11 {
import net.minecraft.client.renderer.RenderPipelines;
//? }
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.nicguzzo.wands.compat.Compat;
import net.nicguzzo.wands.compat.RcId;
//? if < 26.3 {
import org.lwjgl.glfw.GLFW;
//? }

/**
 * Client-only multi-version compatibility helpers for the in-game handbook.
 * Isolated from common code so dedicated servers never load client rendering classes.
 */
public final class HandbookCompat {

    //? if < 26.3 {
    private static long handCursorHandle = 0;
    //? }

    private HandbookCompat() {}

    public static void openScreen(Screen screen) {
        //? if >= 26.2 {
        /*Minecraft.getInstance().gui.setScreen(screen);
        *///? } else {
        Minecraft.getInstance().setScreen(screen);
        //? }
    }

    public static String getSelectedLanguageCode() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getLanguageManager() == null) {
            return "en_us";
        }
        String code = mc.getLanguageManager().getSelected();
        return (code == null || code.isEmpty()) ? "en_us" : code.toLowerCase(java.util.Locale.ROOT);
    }

    public static DynamicTexture createDynamicTexture(String label, NativeImage image) {
        //? if >= 1.21.11 {
        return new DynamicTexture(() -> label, image);
        //? } else {
        /*return new DynamicTexture(image);
        *///? }
    }

    public static void registerDynamicTexture(RcId id, DynamicTexture texture) {
        Minecraft.getInstance().getTextureManager().register(id.id(), texture);
    }

    public static void releaseDynamicTexture(RcId id) {
        Minecraft.getInstance().getTextureManager().release(id.id());
    }

    public static void setNativeImagePixelARGB(NativeImage image, int x, int y, int argb) {
        //? if >= 1.21.11 {
        image.setPixel(x, y, argb);
        //? } else {
        /*int abgr = (argb & 0xFF00FF00)
                | ((argb & 0x00FF0000) >>> 16)
                | ((argb & 0x000000FF) << 16);
        image.setPixelRGBA(x, y, abgr);
        *///? }
    }

    /**
     * Draws a sub-region of a texture scaled into the destination rectangle (x, y, drawW, drawH).
     */
    public static void blitScaled(GuiGraphicsExtractor gui, RcId tx,
                                  int x, int y, int drawW, int drawH,
                                  float u, float v, int uWidth, int vHeight,
                                  int texW, int texH) {
        //? if >= 1.21.11 {
        gui.blit(RenderPipelines.GUI_TEXTURED, tx.id(), x, y, u, v, drawW, drawH, uWidth, vHeight, texW, texH);
        //? } else {
        /*gui.blit(tx.id(), x, y, drawW, drawH, u, v, uWidth, vHeight, texW, texH);
        *///? }
    }

    /**
     * Draws an entire texture scaled into (x, y, drawW, drawH).
     */
    public static void blitFullScaled(GuiGraphicsExtractor gui, RcId tx,
                                      int x, int y, int drawW, int drawH,
                                      int texW, int texH) {
        blitScaled(gui, tx, x, y, drawW, drawH, 0.0f, 0.0f, texW, texH, texW, texH);
    }

    /**
     * Draws an ItemStack scaled by the given factor (e.g. 0.625f for inline 10x10 icons).
     */
    public static void renderScaledItem(GuiGraphicsExtractor gui, net.minecraft.world.item.ItemStack stack,
                                        int x, int y, float scale) {
        //? if >= 1.21.11 {
        gui.pose().pushMatrix();
        gui.pose().translate(x, y);
        gui.pose().scale(scale, scale);
        gui.item(stack, 0, 0);
        gui.pose().popMatrix();
        //? } else {
        /*gui.pose().pushPose();
        gui.pose().translate(x, y, 0);
        gui.pose().scale(scale, scale, 1.0f);
        gui.item(stack, 0, 0);
        gui.pose().popPose();
        *///? }
    }

    public static void setHandCursor(boolean hand) {
        //? if < 26.3 {
        long window = Compat.getWindow();
        if (hand) {
            if (handCursorHandle == 0) {
                handCursorHandle = GLFW.glfwCreateStandardCursor(GLFW.GLFW_HAND_CURSOR);
            }
            GLFW.glfwSetCursor(window, handCursorHandle);
        } else {
            GLFW.glfwSetCursor(window, 0);
        }
        //? } else {
        /*if (hand) {
            com.mojang.blaze3d.platform.cursor.CursorTypes.POINTING_HAND.select();
        } else {
            com.mojang.blaze3d.platform.cursor.CursorTypes.ARROW.select();
        }
        *///? }
    }

    public static void releaseCursor() {
        //? if < 26.3 {
        GLFW.glfwSetCursor(Compat.getWindow(), 0);
        if (handCursorHandle != 0) {
            GLFW.glfwDestroyCursor(handCursorHandle);
            handCursorHandle = 0;
        }
        //? } else {
        /*com.mojang.blaze3d.platform.cursor.CursorTypes.ARROW.select();
        *///? }
    }

    //? if < 26.3 {
    public static final int KEY_LEFT = GLFW.GLFW_KEY_LEFT;
    public static final int KEY_RIGHT = GLFW.GLFW_KEY_RIGHT;
    public static final int KEY_PAGE_UP = GLFW.GLFW_KEY_PAGE_UP;
    public static final int KEY_PAGE_DOWN = GLFW.GLFW_KEY_PAGE_DOWN;
    public static final int KEY_BACKSPACE = GLFW.GLFW_KEY_BACKSPACE;
    public static final int KEY_F = GLFW.GLFW_KEY_F;
    //? } else {
    /*public static final int KEY_LEFT = com.mojang.blaze3d.platform.InputConstants.KEY_LEFT;
    public static final int KEY_RIGHT = com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT;
    public static final int KEY_PAGE_UP = com.mojang.blaze3d.platform.InputConstants.KEY_PAGEUP;
    public static final int KEY_PAGE_DOWN = com.mojang.blaze3d.platform.InputConstants.KEY_PAGEDOWN;
    public static final int KEY_BACKSPACE = com.mojang.blaze3d.platform.InputConstants.KEY_BACKSPACE;
    public static final int KEY_F = com.mojang.blaze3d.platform.InputConstants.KEY_F;
    *///? }
}
