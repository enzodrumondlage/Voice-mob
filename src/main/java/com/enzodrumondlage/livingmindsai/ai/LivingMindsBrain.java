package com.enzodrumondlage.livingmindsai.ai;

import com.enzodrumondlage.livingmindsai.LivingMindsAI;
import com.enzodrumondlage.livingmindsai.config.LivingMindsConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * First playable brain layer: persistent personality, simple memory,
 * proximity reactions to typed chat, and occasional ambient speech.
 *
 * This is deliberately local and deterministic; it does not claim to be
 * a generative AI or speech-to-text system.
 */
public final class LivingMindsBrain {
    private static final String PERSONALITY = "livingminds_personality";
    private static final String LAST_PLAYER = "livingminds_last_player";
    private static final String LAST_MESSAGE = "livingminds_last_message";
    private static final String MESSAGE_COUNT = "livingminds_message_count";
    private static final String NEXT_CHAT = "livingminds_next_chat";
    private static final String LAST_REACTED = "livingminds_last_reacted";
    private static final Random RANDOM = new Random();

    private static final String[] PERSONALITIES = {
            "curioso", "amigável", "tímido", "rabugento"
    };

    private LivingMindsBrain() {
    }

    @SubscribeEvent
    public static void onPlayerChat(ServerChatEvent event) {
        if (!LivingMindsConfig.AI_ENABLED.get()) return;

        ServerPlayer player = event.getPlayer();
        ServerLevel level = player.serverLevel();
        int range = LivingMindsConfig.PERCEPTION_RANGE.get();
        AABB area = player.getBoundingBox().inflate(range);

        List<Mob> nearby = level.getEntitiesOfClass(Mob.class, area,
                mob -> mob.isAlive() && mob.distanceToSqr(player) <= (double) range * range);
        nearby.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(player)));

        String message = event.getMessage().getString().trim();
        if (message.isEmpty()) return;

        // One nearby mob answers each message, preventing chat spam.
        for (Mob mob : nearby) {
            ensureMind(mob);
            if (mob.getPersistentData().getUUID(LAST_REACTED) != null
                    && mob.getPersistentData().getUUID(LAST_REACTED).equals(player.getUUID())
                    && mob.getPersistentData().getLong("livingminds_react_cooldown") > level.getGameTime()) {
                continue;
            }
            if (RANDOM.nextFloat() > 0.48F) continue;

            remember(mob, player, message);
            String answer = makeReply(mob, message);
            player.sendSystemMessage(Component.literal("§b[" + mob.getName().getString() + "] §f" + answer));
            mob.getPersistentData().putUUID(LAST_REACTED, player.getUUID());
            mob.getPersistentData().putLong("livingminds_react_cooldown", level.getGameTime() + 80L);
            break;
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (!LivingMindsConfig.AI_ENABLED.get() || !LivingMindsConfig.SPONTANEOUS_CHAT.get()) return;
        if (level.getGameTime() % 20L != 0L || level.players().isEmpty()) return;

        int range = LivingMindsConfig.PERCEPTION_RANGE.get();
        int max = LivingMindsConfig.MAX_INTELLIGENT_MOBS.get();
        int processed = 0;

        for (ServerPlayer player : level.players()) {
            AABB area = player.getBoundingBox().inflate(range);
            List<Mob> nearby = level.getEntitiesOfClass(Mob.class, area,
                    mob -> mob.isAlive() && mob.distanceToSqr(player) <= (double) range * range);
            for (Mob mob : nearby) {
                if (processed++ >= max) return;
                ensureMind(mob);
                long next = mob.getPersistentData().getLong(NEXT_CHAT);
                if (next == 0L) {
                    scheduleNextChat(mob, level.getGameTime());
                    continue;
                }
                if (level.getGameTime() < next) continue;
                if (RANDOM.nextFloat() < 0.28F) {
                    player.sendSystemMessage(Component.literal("§b[" + mob.getName().getString()
                            + "] §f" + ambientLine(mob)));
                }
                scheduleNextChat(mob, level.getGameTime());
            }
        }
    }

    private static void ensureMind(Mob mob) {
        if (!mob.getPersistentData().contains(PERSONALITY)) {
            mob.getPersistentData().putString(PERSONALITY,
                    PERSONALITIES[Math.floorMod(mob.getUUID().hashCode(), PERSONALITIES.length)]);
        }
    }

    private static void remember(Mob mob, Player player, String message) {
        mob.getPersistentData().putString(LAST_PLAYER, player.getName().getString());
        mob.getPersistentData().putString(LAST_MESSAGE, message.substring(0, Math.min(180, message.length())));
        mob.getPersistentData().putInt(MESSAGE_COUNT,
                mob.getPersistentData().getInt(MESSAGE_COUNT) + 1);
    }

    private static String makeReply(Mob mob, String message) {
        String lower = message.toLowerCase(Locale.ROOT);
        String personality = mob.getPersistentData().getString(PERSONALITY);
        String remembered = mob.getPersistentData().getString(LAST_MESSAGE);

        if (containsAny(lower, "oi", "olá", "ola", "bom dia", "boa tarde", "boa noite")) {
            return switch (personality) {
                case "tímido" -> "Oi... eu ouvi você.";
                case "rabugento" -> "Oi. Só não faça muito barulho.";
                case "curioso" -> "Olá! O que está acontecendo por aqui?";
                default -> "Olá! Que bom encontrar você.";
            };
        }
        if (containsAny(lower, "quem é você", "quem e voce", "seu nome")) {
            return "Sou " + mob.getName().getString() + ". Acho que ainda estou descobrindo quem sou.";
        }
        if (containsAny(lower, "segue", "vem", "venha")) {
            return personality.equals("tímido") ? "Talvez... vou ficar por perto." : "Vou observar você por enquanto.";
        }
        if (containsAny(lower, "tchau", "adeus", "até mais", "ate mais")) {
            return "Até mais, " + mob.getPersistentData().getString(LAST_PLAYER) + "!";
        }
        if (personality.equals("rabugento")) return "Hum. Não sei se gostei disso.";
        if (personality.equals("tímido")) return "Eu ouvi, mas não sei muito bem o que responder...";
        if (personality.equals("curioso")) return "Interessante... pode me contar mais sobre isso?";
        return "Entendi. Vou guardar isso na memória: " + remembered;
    }

    private static String ambientLine(Mob mob) {
        return switch (mob.getPersistentData().getString(PERSONALITY)) {
            case "curioso" -> "O que será que existe além daqui?";
            case "amigável" -> "Gosto quando o lugar está tranquilo.";
            case "tímido" -> "Espero que ninguém esteja me observando...";
            default -> "Hoje está tudo muito quieto.";
        };
    }

    private static void scheduleNextChat(Mob mob, long now) {
        int min = LivingMindsConfig.MIN_CHAT_INTERVAL_SECONDS.get();
        int max = Math.max(min, LivingMindsConfig.MAX_CHAT_INTERVAL_SECONDS.get());
        int delay = min + RANDOM.nextInt(max - min + 1);
        mob.getPersistentData().putLong(NEXT_CHAT, now + delay * 20L);
    }

    private static boolean containsAny(String value, String... terms) {
        for (String term : terms) if (value.contains(term)) return true;
        return false;
    }
}
