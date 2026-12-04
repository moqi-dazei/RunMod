package com.moqi.runmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.moqi.runmod.RunMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.util.Lazy;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = RunMod.MODID,
        value = Dist.CLIENT)
public class RunClientEvent {
    //记录边沿状态的变量
    private static boolean wasDown = false;
    public static int holdTicks = 0;
    //20tick为一秒
    public static final int MAX_HOLD = 20;
    public static boolean isHolding = false;
    //使用Lazy的规范进行延迟实例化，防止在错误时机被加载而报错
    public static final Lazy<KeyMapping> RUN_KEY = Lazy.of(() -> new KeyMapping(
            "key.runmod.run", // 按键名称的翻译键，必须在 lang 文件中提供
            KeyConflictContext.UNIVERSAL, // 触发上下文：全局生效
            InputConstants.Type.KEYSYM, // 输入类型：键盘按键
            GLFW.GLFW_KEY_R, // 默认键位：R 键
            "key.categories.runmod")); // 所属分类的翻译键，决定显示在"控制"设置的哪个分组

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        //在被注册时通过get（）方法获取值
        //按键的注册方法
        event.register(RUN_KEY.get());

    }

    //工具类需要私有化构造函数，防止被实例化创建对象
    private RunClientEvent() {


    }

    @SubscribeEvent
    //ClientTickEvent.Post event监听的是游戏刻,InputEvent.Key event监听的是按键本身
    public static void onClientKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) return;
        //给按键事件监听的对象赋予RUN_KEY的值，随后判断按键对象的状态（GLFW.GLFW_PRESS按下）（GLFW.GLFW_RELEASE释放==抬起）
        if (event.getKey() == RUN_KEY.get().getKey().getValue() && event.getAction() == GLFW.GLFW_PRESS) {
            // 在这里打开你的全局轮盘
            mc.setScreen(new RunGui());
        }
    }
    @SubscribeEvent
    //监听界面内按键事件
    public static void onScreenKeyPressed(ScreenEvent.KeyPressed.Pre event){
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) return;

        if (event.getScreen() instanceof AbstractContainerScreen<?> container){
            if (event.getKeyCode() == RUN_KEY.get().getKey().getValue()) {
                if (wasDown) {
                    event.setCanceled(true);
                    return;
                }
                wasDown = true;
                //获取鼠标悬停的物品
                Slot slot = container.getSlotUnderMouse();
                if (slot != null && slot.hasItem()) {
                    ItemStack hoveredItem = slot.getItem().copy();
                    //为悬停轮盘对象传递物品与界面属性
                    Minecraft.getInstance().setScreen(new RunGuiHover(hoveredItem,container));
                }
                // 取消事件，阻止背包界面继续处理这个按键
                event.setCanceled(true);
            }
        }
    }
    @SubscribeEvent
    //监听按键松开事件将边沿变量的值重置
    public static void onScreenKeyReleased(ScreenEvent.KeyReleased.Pre event) {
        if (event.getKeyCode() == RUN_KEY.get().getKey().getValue()) {
            wasDown = false;
        }
    }

}