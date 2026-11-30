package com.enzodrumondlage.livingmindsai.voice;

import com.enzodrumondlage.livingmindsai.LivingMindsAI;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;

/**
 * Ponto de entrada do Simple Voice Chat para Fabric.
 * A API é detectada, mas captura de microfone, transcrição e áudio de resposta
 * ainda não foram implementados nesta versão.
 */
public final class LivingMindsVoicePlugin implements VoicechatPlugin {
    @Override
    public String getPluginId() {
        return LivingMindsAI.MOD_ID;
    }

    @Override
    public void initialize(VoicechatApi api) {
        LivingMindsAI.LOGGER.info("API do Simple Voice Chat conectada ao Living Minds AI Fabric.");
    }
}
