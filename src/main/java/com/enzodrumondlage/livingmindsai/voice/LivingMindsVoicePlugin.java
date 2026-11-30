package com.enzodrumondlage.livingmindsai.voice;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import com.enzodrumondlage.livingmindsai.LivingMindsAI;

/**
 * Entry point discovered by Simple Voice Chat.
 *
 * Audio capture/transcription handlers will be added in the next development stage.
 * This class deliberately does not capture or transmit microphone audio yet.
 */
@ForgeVoicechatPlugin
public final class LivingMindsVoicePlugin implements VoicechatPlugin {
    @Override
    public String getPluginId() {
        return LivingMindsAI.MOD_ID;
    }

    @Override
    public void initialize(VoicechatApi api) {
        LivingMindsAI.LOGGER.info("API do Simple Voice Chat conectada ao Living Minds AI.");
    }
}
