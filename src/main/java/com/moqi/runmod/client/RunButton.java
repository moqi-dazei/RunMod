package com.moqi.runmod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class RunButton extends Button {
    private final ResourceLocation texture;
    private final ResourceLocation texturetwo;
    private int hitOffsetX;
    private int hitOffsetY;
    private int hitWidth;
    private int hitHeight;
    private int centerX;
    private int centerY;
    private int control;


    public RunButton(int x, int y, int width, int height, Component message, OnPress onPress, CreateNarration createNarration,ResourceLocation texture,ResourceLocation texturetwo) {
        super(x , y , width , height , message , onPress, createNarration);
        this.texture = texture;
        this.texturetwo = texturetwo;
        this.centerX = this.getX();
        this.centerY = this.getY();
    }
    public RunButton(int x, int y, int width, int height, Component message, OnPress onPress,ResourceLocation texture,ResourceLocation texturetow){
        this( x,  y, width,height,message,onPress,Button.DEFAULT_NARRATION,texture,texturetow);
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick){
        if (control == 0){
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        graphics.blit(this.texture,centerX , centerY ,this.getWidth(),this.getHeight(),0,0,this.getWidth(),this.getHeight(),this.getWidth(),this.getHeight());
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        graphics.drawCenteredString(Minecraft.getInstance().font,this.getMessage(),centerX +26 , centerY + 7,0xFFFFFF);
        if (mouseX >= centerX && mouseY >= centerY && mouseX < centerX + this.hitWidth && mouseY < centerY + this.hitHeight){
            graphics.blit(this.texturetwo,centerX , centerY ,this.getWidth(),this.getHeight(),0,0,this.getWidth(),this.getHeight(),this.getWidth(),this.getHeight());
            }
        }
    }
    public void setHitbox(int offsetX, int offsetY, int width, int height) {
        this.hitOffsetX = offsetX;
        this.hitOffsetY = offsetY;
        this.hitWidth = width;
        this.hitHeight = height;
    }
    public void setControl(int x){
        this.control = x;
    }
    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        int hx = centerX + this.hitOffsetX;
        int hy = centerY + this.hitOffsetY;

        return this.active && this.visible
                    && mouseX >= hx && mouseY >= hy
                    && mouseX < hx + this.hitWidth
                    && mouseY < hy + this.hitHeight;
    }
}
