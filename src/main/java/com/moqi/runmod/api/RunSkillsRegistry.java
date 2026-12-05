package com.moqi.runmod.api;

import com.moqi.runmod.compat.jeicompat.JeiCompat;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;


public class RunSkillsRegistry {
    public static void registerAll() {
        // 将实现接口的技能塞进RunAPI
        if (FMLEnvironment.dist == Dist.CLIENT && ModList.get().isLoaded("jei")) {
            JeiCompat.registerHover();
            JeiCompat.register();
        }
        /*测试用
        RunAPI.register(new TestClass());
        RunAPI.registerHover(new TestClass());
          */
        //测试时需要加载新功能可以在这一行增加
        //模组本身适配该模组时不需要加在这里

    }
    private RunSkillsRegistry(){

    }

}
