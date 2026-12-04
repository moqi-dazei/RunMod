package com.moqi.runmod.test;

import com.moqi.runmod.api.IRunRadialEntry;
import com.moqi.runmod.api.RunContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Collections;
import java.util.List;

public class DiamondSkill implements IRunRadialEntry {

        @Override
        public String getName() {
            return "钻石技能";
        }

        @Override
        public Component getDisplayName() {
            return Component.translatable("key.runmod.diamond");
        }

        @Override
        public ResourceLocation getId() {

            return ResourceLocation.fromNamespaceAndPath("runmod", "diamond_skill");
        }

        @Override
        public ItemStack getIcon() {

            return new ItemStack(Items.DIAMOND);
        }

        @Override
        public void execute(RunContext context) {
            context.player.sendSystemMessage(Component.literal("释放了钻石技能！"));

        }

        @Override
        public List<IRunRadialEntry> getChildren() {

            return  Collections.emptyList();//返回一个空集合
        }
        public boolean isApplicable(ItemStack stack) {
            if (stack.isEnchanted()){
                return true;
            }return false;
        }
        @Override
        public boolean getPlayerIsUnlocked( RunContext context ){
        return true;
    }
    }


