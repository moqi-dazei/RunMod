package com.moqi.runmod.api;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class RunAPI {

    //Key 是技能的 ResourceLocation（唯一身份证），Value 是技能对象本身
    //ConcurrentHashMap 保证单步操作（put/get/remove）的原子性和可见性；
    //但需要"先查再改"时必须用 putIfAbsent/compute 等将多步合成单步的原子方法。
    //原子性（Atomicity）：一个操作不可分割
    //可见性（Visibility）：一个线程的修改，别的线程能立刻看到
    private static final Map<ResourceLocation, IRunRadialEntry> REGISTRY = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, IRunRadialEntry> REGISTRY_HOVER = new ConcurrentHashMap<>();
    private static final Map<UUID, Set<ResourceLocation>> LEARNED = new ConcurrentHashMap<>();

    private RunAPI(){
    }
    private static final Logger LOGGER = LogManager.getLogger("RunMod");

    public static void register(IRunRadialEntry entry) {
        // 判空处理
        if (entry == null || entry.getId() == null) {
            LOGGER.warn("RunMod：尝试注册一个空的功能或没有 ID 的功能");
            return;
        }

        //从被传入实现了IRadialEntry接口的类型的对象中get对象对应的id,再在下面将ID与entry绑定写入集合
        ResourceLocation id = entry.getId();

        //.putIfAbsent方法的作用是存在时不写入，抛出null，不存在时写入.put则是无论key与值是否存在数据，都会写入，有则覆盖
        //这里要检查集合内是否有重复id，所以使用.putIfAbsent
        IRunRadialEntry existing = REGISTRY.putIfAbsent(id, entry);

        // ID冲突处理,当列表被传入列表内部存在的ID时抛出报错
        if (existing != null) {
            LOGGER.warn("RunMod：功能 ID 冲突，已存在同 ID 的功能：" , id);

        }




    }
    public static void registerHover(IRunRadialEntry entry) {
        // 判空处理
        if (entry == null || entry.getId() == null) {
            LOGGER.warn("RunMod：尝试注册一个空的功能或没有 ID 的功能");
            return;
        }
        ResourceLocation id = entry.getId();
        IRunRadialEntry existing = REGISTRY_HOVER.putIfAbsent(id, entry);
        if (existing != null) {
            LOGGER.warn("RunMod：功能 ID 冲突，已存在同 ID 的功能：" , id);

        }
    }
    //获取集合内部所有已注册功能的映射的值
    public static Collection<IRunRadialEntry> getAllEntries() {
        return Collections.unmodifiableCollection(REGISTRY.values());
    }
    //通过传入的实参获取实参id对应的接口实现类的对象
    public static IRunRadialEntry getEntry(ResourceLocation id) {
            return id == null ? null : REGISTRY.get(id);

    }
    //返回Map对象（集合）中的键与映射值
    public static Set<Map.Entry<ResourceLocation, IRunRadialEntry>> getIDAndValues(){
        return REGISTRY.entrySet();
    }
    //获取集合内部所有已注册功能的映射的值
    public static Collection<IRunRadialEntry> getAllEntriesHover() {
        return Collections.unmodifiableCollection(REGISTRY_HOVER.values());
    }
    //通过id来查找对应id映射的值的功能实现
    public static IRunRadialEntry getEntryHover(ResourceLocation id) {
        return id == null ? null : REGISTRY_HOVER.get(id);

    }
    //返回Map对象（集合）中的键与映射值
    public static Set<Map.Entry<ResourceLocation, IRunRadialEntry>> getIDAndValuesHover(){
        return REGISTRY_HOVER.entrySet();
    }
    //判断集合中该玩家UUIDkey值是否有储存被传入的id对象
    public static boolean hasLearned(Player player, ResourceLocation id) {
        Set<ResourceLocation> set = LEARNED.get(player.getUUID());
        return set != null && set.contains(id);
    }
    //玩家学习技能时调用该方法,若传入的UUID没有对应的储存对象则新建一个集合储存被传入的id对象
    public static void learn(Player player, ResourceLocation id) {
        LEARNED.computeIfAbsent(player.getUUID(), k -> new HashSet<>()).add(id);
    }
    //玩家忘却技能时调用该方法
    public static void forget(Player player, ResourceLocation id) {
        Set<ResourceLocation> set = LEARNED.get(player.getUUID());
        if (set != null) set.remove(id);
    }

}
