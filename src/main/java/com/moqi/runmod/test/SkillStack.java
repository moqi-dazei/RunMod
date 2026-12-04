package com.moqi.runmod.test;

import com.moqi.runmod.api.IRunRadialEntry;
import com.moqi.runmod.api.RunContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class SkillStack implements IRunRadialEntry {
    @Override
    public String getName() {
        return "魔法文件夹";
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("key.runmod.diamond");
    }

    @Override
    public ResourceLocation getId() {
        return ResourceLocation.fromNamespaceAndPath("runmod","magic_folder");
    }

    @Override
    public ItemStack getIcon() {
        return new ItemStack(Items.BOOK);
    }

    @Override
    public void execute(RunContext context) {

    }

    @Override
    public List<IRunRadialEntry> getChildren() {
        List<IRunRadialEntry> children = new ArrayList<>();
        children.add(new SkillStack());
        for (int i = 0; i < 8; i++) {
            children.add(new DiamondSkill()); // 放8个钻石技能进去
        }
            return children;
    }
    @Override
    public boolean getPlayerIsUnlocked( RunContext context ){
        return true;
    }
}
