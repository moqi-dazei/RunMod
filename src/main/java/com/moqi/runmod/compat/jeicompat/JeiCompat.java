package com.moqi.runmod.compat.jeicompat;

import com.moqi.runmod.api.IRunRadialEntry;
import com.moqi.runmod.api.RunAPI;
import com.moqi.runmod.api.RunContext;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class JeiCompat {
    private JeiCompat(){

    }
    public static void registerHover(){
        RunAPI.registerHover(new BookmarkEntry());
        RunAPI.registerHover(new RecipeEntry());
        RunAPI.registerHover(new UsesEntry());
    }
    public static void register(){
        RunAPI.register(new BookmarkEntry());
        RunAPI.register(new RecipeEntry());
        RunAPI.register(new UsesEntry());
    }

    private static class BookmarkEntry implements IRunRadialEntry{
        @Override
        public String getName() {
                    return Component.translatable("key.runmod.jei_bookmark").getString();
                }

                @Override
                public Component getDisplayName() {
                    return Component.translatable("key.runmod.jei_bookmark");
                }

                @Override
                public ResourceLocation getId() {
                    return ResourceLocation.fromNamespaceAndPath("jei", "jei_bookmark");
                }

                @Override
                public ItemStack getIcon() {
                    return ItemStack.EMPTY;
                }

                @Override
                public boolean isApplicable(ItemStack stack) {
                    return stack != null && !stack.isEmpty();
                }

                @Override
                public void execute(RunContext context) {
                    IJeiRuntime runtime = RunJeiPlugin.getRuntime();
                    if (runtime == null || context.item.isEmpty()) return;

                    runtime.getIngredientManager()
                            .createTypedIngredient(VanillaTypes.ITEM_STACK, context.item, true)
                            .ifPresent(typed -> {
                                var manager = runtime.getGuiRuntime().getBookmarkManager();
                                if (manager.contains(typed)) {
                                    manager.remove(typed);
                                } else {
                                    manager.add(typed);
                                }
                            });
                }
                @Override
                public boolean getPlayerIsUnlocked( RunContext context ){
                    return true;
                }
            }

            private static class RecipeEntry implements IRunRadialEntry{
                @Override
                public String getName() {
                    return Component.translatable("key.runmod.jei_recipe").getString();
                }

                @Override
                public Component getDisplayName() {
                    return Component.translatable("key.runmod.jei_recipe");
                }

                @Override
                public ResourceLocation getId() {
                    return ResourceLocation.fromNamespaceAndPath("jei", "jei_recipe");
                }

                @Override
                public ItemStack getIcon() {
                    return ItemStack.EMPTY;
                }

                @Override
                public boolean isApplicable(ItemStack stack) {
                    return stack != null && !stack.isEmpty();
                }

                @Override
                public void execute(RunContext context) {
                    IJeiRuntime runtime = RunJeiPlugin.getRuntime();
                    if (runtime == null || context.item.isEmpty()) return;

                    var focus = runtime.getJeiHelpers().getFocusFactory()
                            .createFocus(RecipeIngredientRole.OUTPUT,
                                    VanillaTypes.ITEM_STACK, context.item);
                    Minecraft.getInstance().execute(() ->
                            runtime.getGuiRuntime().getRecipesGui().show(focus));
                }
                @Override
                public boolean getPlayerIsUnlocked( RunContext context ){
                    return true;
                }
            }

            private static class UsesEntry implements IRunRadialEntry{
                @Override
                public String getName() {
                    return Component.translatable("key.runmod.jei_uses").getString();
                }

                @Override
                public Component getDisplayName() {
                    return Component.translatable("key.runmod.jei_uses");
                }

                @Override
                public ResourceLocation getId() {
                    return ResourceLocation.fromNamespaceAndPath("jei", "jei_uses");
                }

                @Override
                public ItemStack getIcon() {
                    return ItemStack.EMPTY;
                }

                @Override
                public boolean isApplicable(ItemStack stack) {
                    return stack != null && !stack.isEmpty();
                }

                @Override
                public void execute(RunContext context) {
                    IJeiRuntime runtime = RunJeiPlugin.getRuntime();
                    if (runtime == null || context.item.isEmpty()) return;

                    var focus = runtime.getJeiHelpers().getFocusFactory()
                            .createFocus(RecipeIngredientRole.INPUT,
                                    VanillaTypes.ITEM_STACK, context.item);
                    Minecraft.getInstance().execute(() ->
                            runtime.getGuiRuntime().getRecipesGui().show(focus));
                }
                @Override
                public boolean getPlayerIsUnlocked( RunContext context ){
                    return true;
                }
            }


}

