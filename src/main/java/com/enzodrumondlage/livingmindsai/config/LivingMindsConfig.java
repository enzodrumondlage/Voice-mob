package com.enzodrumondlage.livingmindsai.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class LivingMindsConfig {
    public static final ForgeConfigSpec COMMON_SPEC;

    public static final ForgeConfigSpec.BooleanValue AI_ENABLED;
    public static final ForgeConfigSpec.BooleanValue SPONTANEOUS_CHAT;
    public static final ForgeConfigSpec.BooleanValue VOICE_ENABLED;
    public static final ForgeConfigSpec.IntValue PERCEPTION_RANGE;
    public static final ForgeConfigSpec.IntValue MAX_INTELLIGENT_MOBS;
    public static final ForgeConfigSpec.IntValue MIN_CHAT_INTERVAL_SECONDS;
    public static final ForgeConfigSpec.IntValue MAX_CHAT_INTERVAL_SECONDS;
    public static final ForgeConfigSpec.ConfigValue<String> LANGUAGE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("general");
        AI_ENABLED = builder
                .comment("Ativa os sistemas de inteligência dos mobs.")
                .define("aiEnabled", true);
        SPONTANEOUS_CHAT = builder
                .comment("Permite que mobs iniciem conversas espontaneamente.")
                .define("spontaneousChat", true);
        VOICE_ENABLED = builder
                .comment("Ativa respostas faladas. Requer Simple Voice Chat.")
                .define("voiceEnabled", true);
        LANGUAGE = builder
                .comment("Idioma usado nas conversas.")
                .define("language", "pt-BR");
        builder.pop();

        builder.push("performance");
        PERCEPTION_RANGE = builder
                .comment("Distância máxima de percepção em blocos.")
                .defineInRange("perceptionRange", 16, 4, 64);
        MAX_INTELLIGENT_MOBS = builder
                .comment("Limite de mobs processados por dimensão.")
                .defineInRange("maxIntelligentMobs", 40, 1, 300);
        MIN_CHAT_INTERVAL_SECONDS = builder
                .comment("Intervalo mínimo entre falas espontâneas.")
                .defineInRange("minChatIntervalSeconds", 20, 5, 600);
        MAX_CHAT_INTERVAL_SECONDS = builder
                .comment("Intervalo máximo entre falas espontâneas.")
                .defineInRange("maxChatIntervalSeconds", 90, 10, 1800);
        builder.pop();

        COMMON_SPEC = builder.build();
    }

    private LivingMindsConfig() {
    }
}
