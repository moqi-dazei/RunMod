package com.moqi.runmod.test;

import com.moqi.runmod.api.IRunRadialEntry;
import com.moqi.runmod.api.RunContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.List;

public class DiamondSkillTwoTh implements IRunRadialEntry {

        @Override
        public String getName() {
            return "钻石技能";
        }

        @Override
        public Component getDisplayName() {
            return Component.translatable("key.runmod.diamondtwo");
        }

        @Override
        public ResourceLocation getId() {

            return ResourceLocation.fromNamespaceAndPath("mythic_weapons", "diamond_skill_th");
        }

        @Override
        public ItemStack getIcon() {

            return ItemStack.EMPTY;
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
    public boolean isClientOnly() {
        return false;
    }
    }


