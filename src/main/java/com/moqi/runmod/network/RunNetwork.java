package com.moqi.runmod.network;

import com.moqi.runmod.RunMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = RunMod.MODID)
public final class RunNetwork {
    private RunNetwork() {
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
                RunActionPayload.TYPE,
                RunActionPayload.STREAM_CODEC,
                RunActionHandler::handle
        );
    }
}
