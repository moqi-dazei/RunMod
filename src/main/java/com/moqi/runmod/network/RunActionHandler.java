package com.moqi.runmod.network;

import com.moqi.runmod.RunMod;
import com.moqi.runmod.api.IRunRadialEntry;
import com.moqi.runmod.api.RunAPI;
import com.moqi.runmod.api.RunContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class RunActionHandler {
    private RunActionHandler() {
    }

    public static void handle(RunActionPayload payload, IPayloadContext context) {
        RunMod.LOGGER.debug("服务端收到技能请求: {}", payload.skillId());

        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }

            IRunRadialEntry entry = RunAPI.getEntry(payload.skillId());
            if (entry == null) {
                return;
            }

            ItemStack stack = payload.stack();
            if (stack.isEmpty()) {
                RunMod.LOGGER.warn("技能请求没有携带物品: {}", payload.skillId());
                return;
            }

            // 防作弊：确认这个物品确实在玩家当前容器/背包里
            boolean found = false;
            for (var slot : player.containerMenu.slots) {
                if (ItemStack.isSameItemSameComponents(slot.getItem(), stack)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                RunMod.LOGGER.warn("客户端携带的物品不在容器中，丢弃: {}", payload.skillId());
                return;
            }

            RunContext runContext = new RunContext(player, stack, null);

            if (!entry.isApplicable(stack) || !entry.canUse(runContext)) {
                RunMod.LOGGER.warn("技能条件不满足: {}", payload.skillId());
                return;
            }

            RunMod.LOGGER.debug("服务端执行技能: {}", payload.skillId());
            entry.execute(runContext);
        });
    }
}