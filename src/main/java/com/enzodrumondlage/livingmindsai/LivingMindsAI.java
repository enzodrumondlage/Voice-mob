package com.enzodrumondlage.livingmindsai;

import com.enzodrumondlage.livingmindsai.ai.LivingMindsBrain;
import com.enzodrumondlage.livingmindsai.config.LivingMindsConfig;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(LivingMindsAI.MOD_ID)
public final class LivingMindsAI {
    public static final String MOD_ID = "livingmindsai";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public LivingMindsAI() {
        ModLoadingContext.get().registerConfig(
                ModConfig.Type.COMMON,
                LivingMindsConfig.COMMON_SPEC
        );

        MinecraftForge.EVENT_BUS.register(LivingMindsBrain.class);
        LOGGER.info("Living Minds AI inicializado: personalidades, memória local e conversas por texto ativadas.");
    }
}
