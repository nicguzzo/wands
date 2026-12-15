package net.nicguzzo.wands.client.screens;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//?if >= 1.21.11{
//?if < 26.3 {
import com.mojang.blaze3d.textures.GpuTextureView;
//?} else {
/*import com.mojang.renderpearl.api.textures.GpuTextureView;
*///?}
import net.minecraft.client.input.KeyEvent;
//?if < 26.4-pre-2 {
import net.minecraft.client.renderer.texture.TextureManager;
//?}
//?}

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.nicguzzo.wands.WandsMod;
import net.nicguzzo.wands.client.WandsModClient;
import net.nicguzzo.wands.client.render.ClientRender;
import net.nicguzzo.wands.compat.RcId;
import net.nicguzzo.wands.menues.WandToolsMenu;
import net.nicguzzo.wands.compat.Compat;

import org.jetbrains.annotations.NotNull;
//?if < 26.3 {
import org.lwjgl.glfw.GLFW;
//?}

public class WandToolScreen extends AbstractContainerScreen<WandToolsMenu> {

    //?if >= 1.21.11{
    int[] empty_tools = new int[0];
    //?if < 26.4-pre-2 {
    GpuTextureView wandInventoryTexture;
    //?}
    //?}
    private static final RcId INV_TEX = RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/inventory.png");

    // Hand cursor for hovering over inventory slots
    //?if < 26.3 {
    private static long handCursor = 0;
    //?}
    //?if < 26.4-pre-2 {
    private boolean isHandCursor = false;
    //?}

    public WandToolScreen(WandToolsMenu handler, Inventory inventory, Component title) {
        super(handler, inventory, title);
    //?if >= 1.21.11 && < 26.4-pre-2 {
        TextureManager textureManager = Minecraft.getInstance().getTextureManager();
        wandInventoryTexture = textureManager.getTexture(INV_TEX.id()).getTextureView();
    //?}
    }

    //?if >=26.1 {
    //?if >= 26.4-pre-2 {
    /*public void extractBackground(GuiGraphicsExtractor gui) {
        super.extractBackground(gui);
    *///?} else {
    public void extractBackground(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        super.extractBackground(gui, mouseX, mouseY, delta);
    //?}
    //?}else{
    /*@Override
    protected void renderBg(@NotNull GuiGraphicsExtractor gui, float delta, int mouseX, int mouseY) {
    *///?}

    //?if >= 1.21.11{
        //?if <26.1
        //RenderSystem.outputColorTextureOverride = wandInventoryTexture;
    //?}else{
        /*RenderSystem.setShaderTexture(0, INV_TEX.id());
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    *///?}
        int inventoryX = (width - imageWidth) / 2;
        int inventoryY = (height - imageHeight) / 2;
        Compat.blit(gui, INV_TEX, inventoryX, inventoryY, 0, 0, imageWidth, imageHeight, 256, 256);
    }

    @Override
    //?if >=26.1 {
    //?if >= 26.4-pre-2 {
    /*public void extractContents(GuiGraphicsExtractor gui) {
        super.extractContents(gui);
        int mouseX = gui.mouseX();
        int mouseY = gui.mouseY();
    *///?} else {
    public void extractContents(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta){
        super.extractContents(gui, mouseX, mouseY, delta);
    //?}
    //?}else{
    /*public void render(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta){
        super.render(gui, mouseX, mouseY, delta);
    *///?}

        // Draw green highlights on tool slots
        if (ClientRender.wand != null && ClientRender.wand.player_data != null) {
        //?if >= 1.21.11{
            int[] Tools = ClientRender.wand.player_data.getIntArray("Tools").orElse(empty_tools);
        //?}else{
            /*int[] Tools = ClientRender.wand.player_data.getIntArray("Tools");
        *///?}

            for (int toolSlotIndex : Tools) {
                Slot slot = this.menu.slots.get(toolSlotIndex);
                int slotScreenX = slot.x + this.leftPos;
                int slotScreenY = slot.y + this.topPos;
                gui.fillGradient(slotScreenX, slotScreenY, slotScreenX + 16, slotScreenY + 16, 0x8800AA00, 0x1000AA00);
            }
        }

        // Instruction text below title
        int instructionY = topPos + titleLabelY + font.lineHeight + 16;
        String[] instructionLines = Compat.translatable("screen.wands.tool_screen.instruction").getString().split("\n", -1);
        for (int i = 0; i < instructionLines.length; i++) {
            gui.text(font, instructionLines[i], leftPos + titleLabelX, instructionY + i * font.lineHeight, Compat.DARK_GRAY, false);
        }

        // Hand cursor over inventory slots
        boolean shouldBeHand = isOverInventorySlot(mouseX, mouseY);
        //?if >= 26.4-pre-2 {
        /*if (shouldBeHand) {
            gui.requestCursor(com.mojang.blaze3d.platform.cursor.CursorTypes.POINTING_HAND);
        }
        *///?} else {
        if (shouldBeHand != isHandCursor) {
            isHandCursor = shouldBeHand;
            //?if < 26.3 {
            long window = Compat.getWindow();
            if (shouldBeHand) {
                if (handCursor == 0) {
                    handCursor = GLFW.glfwCreateStandardCursor(GLFW.GLFW_HAND_CURSOR);
                }
                GLFW.glfwSetCursor(window, handCursor);
            } else {
                GLFW.glfwSetCursor(window, 0);
            }
            //?} else {
            /*if (shouldBeHand) {
                com.mojang.blaze3d.platform.cursor.CursorTypes.POINTING_HAND.select();
            } else {
                com.mojang.blaze3d.platform.cursor.CursorTypes.ARROW.select();
            }
            *///?}
        }
        //?}
        //?if <26.1
        //this.renderTooltip(gui, mouseX, mouseY);
    }

    private boolean isOverInventorySlot(int mx, int my) {
        for (int i = 0; i < 36; i++) {
            Slot slot = this.menu.slots.get(i);
            int slotX = slot.x + this.leftPos;
            int slotY = slot.y + this.topPos;
            if (mx >= slotX && mx < slotX + 16 && my >= slotY && my < slotY + 16) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onClose() {
        //?if < 26.3 {
        if (isHandCursor) {
            GLFW.glfwSetCursor(Compat.getWindow(), 0);
            isHandCursor = false;
        }
        if (handCursor != 0) {
            GLFW.glfwDestroyCursor(handCursor);
            handCursor = 0;
        }
        //?} else if < 26.4-pre-2 {
        /*if (isHandCursor) {
            com.mojang.blaze3d.platform.cursor.CursorTypes.ARROW.select();
            isHandCursor = false;
        }
        *///?}
        super.onClose();
    }

    @Override
    //?if >= 1.21.11{
    public boolean keyPressed(KeyEvent keyEvent) {
        //?if < 26.3 {
        int scancode = keyEvent.scancode();
        if (WandsModClient.wand_menu_km.matches(keyEvent) || scancode == 256) {
        //?} else {
        /*int scancode = keyEvent.keycode();
        if (WandsModClient.wand_menu_km.matches(keyEvent) || scancode == 256 || keyEvent.key() == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE) {
        *///?}
    //?}else{
        
        /*public boolean keyPressed(int scancode, int keysym, int k) {
        if (WandsModClient.wand_menu_km.matches(keysym, scancode) || scancode == 256) {
        
    *///?}
            onClose();
            return true;
        } else {
            //?if >= 1.21.11{
                return super.keyPressed(keyEvent);
            //?}else{
            
            /*return super.keyPressed(scancode, keysym, k);
            *///?}
        }
    }
}
