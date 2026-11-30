package com.enzodrumondlage.livingmindsai;

import com.enzodrumondlage.livingmindsai.ai.LivingMindsBrain;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LivingMindsAI implements ModInitializer {
    public static final String MOD_ID = "livingmindsai";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ServerMessageEvents.CHAT_MESSAGE.register(LivingMindsBrain::onPlayerChat);
        ServerTickEvents.END_WORLD_TICK.register(LivingMindsBrain::onWorldTick);
        LOGGER.info("Living Minds AI Fabric inicializado: personalidades e conversas por texto ativadas.");
    }
}
