package com.enzodrumondlage.livingmindsai.ai;

import com.enzodrumondlage.livingmindsai.config.LivingMindsConfig;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Primeira camada jogável para Fabric: personalidades, memória em execução,
 * respostas ao chat digitado e comentários espontâneos.
 *
 * A memória desta primeira versão fica na RAM e é perdida ao reiniciar o mundo.
 * Não é uma IA generativa nem faz reconhecimento de fala.
 */
public final class LivingMindsBrain {
    private static final Random RANDOM = new Random();
    private static final Map<UUID, MindState> MINDS = new ConcurrentHashMap<>();
    private static final String[] PERSONALITIES = {"curioso", "amigável", "tímido", "rabugento"};

    private LivingMindsBrain() {
    }

    public static void onPlayerChat(net.minecraft.network.message.SignedMessage message,
                                    ServerPlayerEntity player,
                                    net.minecraft.network.message.MessageType.Parameters params) {
        if (!LivingMindsConfig.AI_ENABLED) return;
        Text contentText = message.getContent();
        if (contentText == null) return;
        String content = contentText.getString();
        if (content.trim().isEmpty()) return;

        ServerWorld world = player.getServerWorld();
        int range = LivingMindsConfig.PERCEPTION_RANGE;
        Box area = player.getBoundingBox().expand(range);
        List<MobEntity> nearby = world.getEntitiesByClass(
                MobEntity.class, area,
                mob -> mob.isAlive() && mob.squaredDistanceTo(player) <= (double) range * range
        );
        nearby.sort(Comparator.comparingDouble(mob -> mob.squaredDistanceTo(player)));

        for (MobEntity mob : nearby) {
            MindState mind = mindFor(mob);
            long now = world.getTime();
            if (player.getUuid().equals(mind.lastPlayer) && mind.cooldownUntil > now) continue;
            if (RANDOM.nextFloat() > 0.48F) continue;

            mind.lastPlayer = player.getUuid();
            mind.lastMessage = content.substring(0, Math.min(180, content.length()));
            mind.messageCount++;
            mind.cooldownUntil = now + 80L;

            String reply = makeReply(mob, mind, content);
            player.sendMessage(Text.literal("§b[" + mob.getDisplayName().getString() + "] §f" + reply), false);
            break;
        }
    }

    public static void onWorldTick(ServerWorld world) {
        if (!LivingMindsConfig.AI_ENABLED || !LivingMindsConfig.SPONTANEOUS_CHAT) return;
        if (world.getTime() % 20L != 0L || world.getPlayers(player -> true).isEmpty()) return;

        int processed = 0;
        int range = LivingMindsConfig.PERCEPTION_RANGE;
        for (ServerPlayerEntity player : world.getPlayers(player -> true)) {
            Box area = player.getBoundingBox().expand(range);
            List<MobEntity> nearby = world.getEntitiesByClass(
                    MobEntity.class, area,
                    mob -> mob.isAlive() && mob.squaredDistanceTo(player) <= (double) range * range
            );
            for (MobEntity mob : nearby) {
                if (processed++ >= LivingMindsConfig.MAX_INTELLIGENT_MOBS) return;
                MindState mind = mindFor(mob);
                if (mind.nextAmbientAt == 0L) {
                    schedule(mind, world.getTime());
                    continue;
                }
                if (world.getTime() < mind.nextAmbientAt) continue;
                if (RANDOM.nextFloat() < 0.28F) {
                    player.sendMessage(Text.literal("§b[" + mob.getDisplayName().getString()
                            + "] §f" + ambientLine(mind.personality)), false);
                }
                schedule(mind, world.getTime());
            }
        }
    }

    private static MindState mindFor(MobEntity mob) {
        return MINDS.computeIfAbsent(mob.getUuid(), id -> {
            int index = Math.floorMod(id.hashCode(), PERSONALITIES.length);
            return new MindState(PERSONALITIES[index]);
        });
    }

    private static String makeReply(MobEntity mob, MindState mind, String message) {
        String lower = message.toLowerCase(Locale.ROOT);
        if (containsAny(lower, "oi", "olá", "ola", "bom dia", "boa tarde", "boa noite")) {
            return switch (mind.personality) {
                case "tímido" -> "Oi... eu ouvi você.";
                case "rabugento" -> "Oi. Só não faça muito barulho.";
                case "curioso" -> "Olá! O que está acontecendo por aqui?";
                default -> "Olá! Que bom encontrar você.";
            };
        }
        if (containsAny(lower, "quem é você", "quem e voce", "seu nome")) {
            return "Sou " + mob.getDisplayName().getString() + ". Ainda estou descobrindo quem sou.";
        }
        if (containsAny(lower, "segue", "vem", "venha")) {
            return mind.personality.equals("tímido")
                    ? "Talvez... vou ficar por perto." : "Vou observar você por enquanto.";
        }
        if (containsAny(lower, "tchau", "adeus", "até mais", "ate mais")) {
            return "Até mais!";
        }
        if (mind.personality.equals("rabugento")) return "Hum. Não sei se gostei disso.";
        if (mind.personality.equals("tímido")) return "Eu ouvi, mas não sei muito bem o que responder...";
        if (mind.personality.equals("curioso")) return "Interessante... pode me contar mais sobre isso?";
        return "Entendi. Vou guardar isso na memória: " + mind.lastMessage;
    }

    private static String ambientLine(String personality) {
        return switch (personality) {
            case "curioso" -> "O que será que existe além daqui?";
            case "amigável" -> "Gosto quando o lugar está tranquilo.";
            case "tímido" -> "Espero que ninguém esteja me observando...";
            default -> "Hoje está tudo muito quieto.";
        };
    }

    private static void schedule(MindState mind, long now) {
        int min = LivingMindsConfig.MIN_CHAT_INTERVAL_SECONDS;
        int max = Math.max(min, LivingMindsConfig.MAX_CHAT_INTERVAL_SECONDS);
        mind.nextAmbientAt = now + (min + RANDOM.nextInt(max - min + 1)) * 20L;
    }

    private static boolean containsAny(String value, String... terms) {
        for (String term : terms) if (value.contains(term)) return true;
        return false;
    }

    private static final class MindState {
        private final String personality;
        private UUID lastPlayer;
        private String lastMessage = "";
        private int messageCount;
        private long cooldownUntil;
        private long nextAmbientAt;

        private MindState(String personality) {
            this.personality = personality;
        }
    }
}
