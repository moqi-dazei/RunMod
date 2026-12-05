package com.moqi.runmod.api;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.List;

public interface IRunRadialEntry {
    //接口内的变量默认为，public static final的静态常量,而方法则是默认为public的抽象方法，所以建议只用来声明工具方法
    //虽然接口本身拥有声明变量与方法的功能，但他的主要作用是整理，筛选以让正确的使用者能够接收到被处理过（实现了接口的对象）的对象。就像一个转接头，也就是接口的作用
    //因为接口存在强制性，所以用他来声明方法的约束性要比用一般类高得多，能够保证被使用的信息一定安全
    //建议实现该接口时使用内部静态类，以便于注册在全局与悬停轮盘中

    // 功能的名字
    String getName();
    //获取功能翻译键,需要在语言文件中写入对应翻译键的对应文本
    Component getDisplayName();

    //获取对象的注册名，若希望轮盘的modId搜索页面显示中文需要按照以下规范在你的语言文件中写入对应文本
    //"runmod.mod_name."+modId,对象注册名的左侧文本
    //例："runmod.mod_name.runmod": "R键轮盘"
    ResourceLocation getId();

    // 点击后执行什么逻辑,逻辑对象必须是RunContext对象能够承载的属性
    void execute(RunContext context);
    //如果这是个文件夹，返回里面的子功能,默认实现空文件夹
    //建议使用变量储存集合对象,在构造方法调用装入内容的方法，不要在getChildren()方法内部处理文件夹的内部对象
    default List<IRunRadialEntry> getChildren(){
        return Collections.emptyList();
    }
    //设置能够使用该功能的物品对象（在gui中通过for循环遍历与判断获得该物品能够使用的所有功能），默认为所有物品都能使用
    default boolean isApplicable(ItemStack stack) {
        return true;
    }
    //设置玩家能够使用功能的状态
    default boolean canUse(RunContext context) { return true; }
    default ItemStack getIcon(){ return ItemStack.EMPTY; }// 功能的图标
    //设置玩家激活该功能的要求，若激活则装入全局轮盘
    //若不想设置功能激活要求则直接返回true即可
    default boolean getPlayerIsUnlocked( RunContext context ){
        return context.player == null || RunAPI.hasLearned(context.player,this.getId());
    }
    //功能是否仅供客户端执行
    default boolean isClientOnly() {
        return true;
    }
}


