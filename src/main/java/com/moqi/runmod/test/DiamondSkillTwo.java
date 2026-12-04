package com.moqi.runmod.test;

import com.moqi.runmod.api.IRunRadialEntry;
import com.moqi.runmod.api.RunContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.Collections;
import java.util.List;

public class DiamondSkillTwo implements IRunRadialEntry {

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

            return ResourceLocation.fromNamespaceAndPath("tech_industry", "diamond_skill_two");
        }

        @Override
        public ItemStack getIcon() {

            return ItemStack.EMPTY;
        }

        @Override
        public void execute(RunContext context) {
            Player player = context.player;
            if (player == null) return;

            ItemStack stack = player.getMainHandItem();
            if (stack.isEmpty()) return;

            var enchantments = player.level()
                    .registryAccess()
                    .lookupOrThrow(Registries.ENCHANTMENT);

            var sharpness = enchantments.getOrThrow(Enchantments.SHARPNESS);

            stack.enchant(sharpness, 5);

            player.sendSystemMessage(Component.literal("已附魔锋利 V"));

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


