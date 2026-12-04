package com.moqi.runmod.network;

import com.moqi.runmod.RunMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public record RunActionPayload(ResourceLocation skillId, ItemStack stack) implements CustomPacketPayload {

    public static final Type<RunActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RunMod.MODID, "run_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RunActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ResourceLocation.STREAM_CODEC,
                    RunActionPayload::skillId,
                    ItemStack.OPTIONAL_STREAM_CODEC,
                    RunActionPayload::stack,
                    RunActionPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
