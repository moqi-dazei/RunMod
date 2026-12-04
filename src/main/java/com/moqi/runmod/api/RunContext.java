package com.moqi.runmod.api;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class RunContext {
    //定义RunContext对象可承载的参数属性
    public final Player player;
    public final ItemStack item;
    public final Screen screen;


    public RunContext(Player player,ItemStack item,Screen screen){
        this.player = player;
        this.item = item;
        this.screen = screen;

    }
}
