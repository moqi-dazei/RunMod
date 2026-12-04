package com.moqi.runmod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public class RunModEntry extends ObjectSelectionList.Entry<RunModEntry>{

    private final String modId;
    private final Consumer<String> onSelect;


    public RunModEntry(String modId, Consumer<String> onSelect) {
        this.modId = modId;
        this.onSelect = onSelect;
    }

    @Override
    public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean isMouseOver, float partialTick) {
        // 绘制模组名称，垂直居中
        graphics.drawString(Minecraft.getInstance().font, getModName(this.modId), left + 5  , top + (height-8)/2 , 0xFFFFFF);
        if (isMouseOver) {
            graphics.fill(left, top, left + width, top + height, 0x40FFFFFF);
        }
    }


    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) { // 左键点击
            this.onSelect.accept(this.modId);
            return true;
        }
        return false;
    }
    @Override
    public Component getNarration() {
        return Component.literal(getModName(this.modId));
    }

    public String getModName(String modId){
        Component translated = Component.translatable("runmod.mod_name." + modId);
        String text = translated.getString();
        return text.equals("runmod.mod_name." + modId) ? modId : text;
    }

}
