package com.enzodrumondlage.livingmindsai.ai;

import com.enzodrumondlage.livingmindsai.config.LivingMindsConfig;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Camada de comportamento para Fabric 1.20.1.
 * Inclui ordens simples, identificação por espécie, respostas sobre alimentação
 * e conversas sociais simuladas. Não é IA generativa nem reconhecimento de voz.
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
        String original = contentText.getString().trim();
        if (original.isEmpty()) return;

        ServerWorld world = player.getServerWorld();
        MobEntity mob = findNearestMob(world, player);
        if (mob == null) return;

        MindState mind = mindFor(mob);
        String command = normalize(original);
        long now = world.getTime();
        mind.lastPlayer = player.getUuid();
        mind.lastMessage = original.substring(0, Math.min(180, original.length()));
        mind.messageCount++;

        // Ordens explícitas sempre têm prioridade sobre respostas de conversa.
        if (containsAny(command, "fique parado", "fica parado", "pare", "para ai",
                "espere", "espera ai", "nao saia do lugar", "fica aqui")) {
            mind.mode = BehaviorMode.STAY;
            mind.followTarget = null;
            mind.attentionUntil = 0L;
            mob.getNavigation().stop();
            tell(player, mob, "Tudo bem. Vou ficar parado aqui.");
            return;
        }

        if (containsAny(command, "me siga", "siga me", "vem comigo", "venha comigo",
                "me acompanha", "siga o jogador")) {
            mind.mode = BehaviorMode.FOLLOW;
            mind.followTarget = player.getUuid();
            mind.attentionUntil = 0L;
            tell(player, mob, "Certo! Vou seguir você.");
            return;
        }

        if (containsAny(command, "pode andar", "volte a andar", "esta liberado",
                "pode ir", "ande normalmente", "fique livre")) {
            mind.mode = BehaviorMode.FREE;
            mind.followTarget = null;
            mind.attentionUntil = 0L;
            mob.getNavigation().stop();
            tell(player, mob, "Beleza! Estou livre para andar.");
            return;
        }

        if (containsAny(command, "converse com os outros mobs", "converse com outros mobs",
                "fale com os outros mobs", "converse com os animais", "fale com os outros")) {
            mind.mode = BehaviorMode.SOCIAL;
            mind.followTarget = null;
            mind.nextSocialAt = now;
            tell(player, mob, "Vou procurar alguém por perto para conversar.");
            return;
        }

        if (containsAny(command, "qual sua comida favorita", "qual e sua comida favorita",
                "o que voce come", "do que voce gosta de comer", "qual comida voce gosta",
                "o que voce gosta de comer", "comida favorita")) {
            tell(player, mob, favoriteFood(mob));
            mind.attentionUntil = now + 50L;
            return;
        }

        if (containsAny(command, "quem e voce", "o que voce e", "qual sua especie",
                "que animal voce e", "qual animal voce e")) {
            tell(player, mob, "Eu sou " + speciesName(mob) + "! " + speciesFact(mob));
            mind.attentionUntil = now + 50L;
            return;
        }

        if (containsAny(command, "oi", "ola", "bom dia", "boa tarde", "boa noite")) {
            tell(player, mob, greeting(mind));
            mind.attentionUntil = now + 50L;
            return;
        }

        if (containsAny(command, "tchau", "adeus", "ate mais")) {
            tell(player, mob, "Até mais! Cuide-se.");
            mind.attentionUntil = now + 30L;
            return;
        }

        tell(player, mob, makeReply(mob, mind, command));
        mind.attentionUntil = now + 50L;
    }

    public static void onWorldTick(ServerWorld world) {
        if (!LivingMindsConfig.AI_ENABLED || world.getTime() % 5L != 0L) return;

        long now = world.getTime();
        int processed = 0;
        int range = LivingMindsConfig.PERCEPTION_RANGE;

        for (ServerPlayerEntity player : world.getPlayers(p -> true)) {
            Box area = player.getBoundingBox().expand(range);
            List<MobEntity> nearby = world.getEntitiesByClass(
                    MobEntity.class, area,
                    mob -> mob.isAlive() && mob.squaredDistanceTo(player) <= (double) range * range
            );
            nearby.sort(Comparator.comparingDouble(mob -> mob.squaredDistanceTo(player)));

            for (MobEntity mob : nearby) {
                if (processed++ >= LivingMindsConfig.MAX_INTELLIGENT_MOBS) return;
                MindState mind = mindFor(mob);

                if (mind.mode == BehaviorMode.STAY || now < mind.attentionUntil) {
                    mob.getNavigation().stop();
                    continue;
                }

                if (mind.mode == BehaviorMode.FOLLOW && mind.followTarget != null) {
                    ServerPlayerEntity target = findPlayer(world, mind.followTarget);
                    if (target == null || !target.isAlive()) {
                        mind.mode = BehaviorMode.FREE;
                        mind.followTarget = null;
                        mob.getNavigation().stop();
                    } else if (mob.squaredDistanceTo(target) > 3.0D * 3.0D) {
                        mob.getNavigation().startMovingTo(target, 1.12D);
                    } else {
                        mob.getNavigation().stop();
                    }
                }

                if (mind.mode == BehaviorMode.SOCIAL && now >= mind.nextSocialAt) {
                    haveMobConversation(world, mob, mind, range);
                    mind.nextSocialAt = now + 160L + RANDOM.nextInt(160);
                }
            }
        }
    }

    private static MobEntity findNearestMob(ServerWorld world, ServerPlayerEntity player) {
        int range = LivingMindsConfig.PERCEPTION_RANGE;
        Box area = player.getBoundingBox().expand(range);
        List<MobEntity> nearby = world.getEntitiesByClass(
                MobEntity.class, area,
                mob -> mob.isAlive() && mob.squaredDistanceTo(player) <= (double) range * range
        );
        nearby.sort(Comparator.comparingDouble(mob -> mob.squaredDistanceTo(player)));
        return nearby.isEmpty() ? null : nearby.get(0);
    }

    private static ServerPlayerEntity findPlayer(ServerWorld world, UUID uuid) {
        List<ServerPlayerEntity> matches = world.getPlayers(player -> player.getUuid().equals(uuid));
        return matches.isEmpty() ? null : matches.get(0);
    }

    private static void haveMobConversation(ServerWorld world, MobEntity speaker, MindState mind, int range) {
        Box area = speaker.getBoundingBox().expand(7.0D);
        List<MobEntity> others = world.getEntitiesByClass(
                MobEntity.class, area,
                other -> other.isAlive() && other != speaker
                        && other.squaredDistanceTo(speaker) <= 49.0D
        );
        if (others.isEmpty()) return;

        MobEntity other = others.get(RANDOM.nextInt(others.size()));
        MindState otherMind = mindFor(other);
        String first = socialLine(speaker, other);
        String second = socialReply(other, speaker, otherMind);
        for (ServerPlayerEntity observer : world.getPlayers(player ->
                player.squaredDistanceTo(speaker) <= (double) range * range)) {
            observer.sendMessage(Text.literal("§b[" + speaker.getDisplayName().getString()
                    + "] §f" + first), false);
            observer.sendMessage(Text.literal("§d[" + other.getDisplayName().getString()
                    + "] §f" + second), false);
        }
    }

    private static MindState mindFor(MobEntity mob) {
        return MINDS.computeIfAbsent(mob.getUuid(), id -> {
            int index = Math.floorMod(id.hashCode(), PERSONALITIES.length);
            return new MindState(PERSONALITIES[index]);
        });
    }

    private static void tell(ServerPlayerEntity player, MobEntity mob, String message) {
        player.sendMessage(Text.literal("§b[" + mob.getDisplayName().getString() + "] §f" + message), false);
    }

    private static String favoriteFood(MobEntity mob) {
        if (mob.getType() == EntityType.PIG) return "Gosto de cenouras, batatas e beterrabas!";
        if (mob.getType() == EntityType.COW || mob.getType() == EntityType.MOOSHROOM
                || mob.getType() == EntityType.SHEEP || mob.getType() == EntityType.GOAT) {
            return "Gosto muito de trigo!";
        }
        if (mob.getType() == EntityType.CHICKEN) return "Eu gosto de sementes!";
        if (mob.getType() == EntityType.RABBIT) return "Adoro cenouras e folhas de dente-de-leão!";
        if (mob.getType() == EntityType.WOLF) return "Gosto de carne!";
        if (mob.getType() == EntityType.CAT) return "Gosto de peixe, especialmente salmão e bacalhau!";
        if (mob.getType() == EntityType.HORSE || mob.getType() == EntityType.DONKEY
                || mob.getType() == EntityType.MULE) return "Maçãs e cenouras são ótimas!";
        if (mob.getType() == EntityType.FOX) return "Gosto de frutas doces e de caçar pequenos animais!";
        if (mob.getType() == EntityType.BEE) return "Eu adoro flores! O néctar é uma delícia.";
        if (mob.getType() == EntityType.TURTLE) return "Adoro ervas marinhas!";
        if (mob.getType() == EntityType.PANDA) return "Bambu! Eu poderia comer bambu o dia inteiro!";
        return "Ainda não conheço bem todos os alimentos. O que você acha que eu deveria experimentar?";
    }

    private static String speciesName(MobEntity mob) {
        return mob.getType().getName().getString();
    }

    private static String speciesFact(MobEntity mob) {
        if (mob.getType() == EntityType.PIG) return "Gosto de fuçar por aí e posso farejar comida.";
        if (mob.getType() == EntityType.COW) return "Sou um animal tranquilo e gosto de pastar.";
        if (mob.getType() == EntityType.CHICKEN) return "Sou uma galinha e gosto de ciscar pelo chão.";
        if (mob.getType() == EntityType.SHEEP) return "Minha lã me protege e posso pastar.";
        if (mob.getType() == EntityType.WOLF) return "Sou um lobo e tenho instintos de matilha.";
        if (mob.getType() == EntityType.CAT) return "Sou um gato curioso e gosto de explorar.";
        if (mob.getType() == EntityType.VILLAGER) return "Sou um aldeão e conheço a vida da vila.";
        return "Tenho meus próprios hábitos e características.";
    }

    private static String greeting(MindState mind) {
        return switch (mind.personality) {
            case "tímido" -> "Oi... que bom que veio falar comigo.";
            case "rabugento" -> "Oi. O que você precisa?";
            case "curioso" -> "Olá! O que vamos descobrir hoje?";
            default -> "Olá! É bom conversar com você.";
        };
    }

    private static String makeReply(MobEntity mob, MindState mind, String message) {
        if (containsAny(message, "obrigado", "obrigada", "valeu")) return "Por nada!";
        if (containsAny(message, "como voce esta", "tudo bem")) return "Estou bem! E você?";
        if (containsAny(message, "meu nome e")) return "Prazer em conhecer você!";
        if (mind.personality.equals("rabugento")) return "Não entendi direito. Pode falar de outro jeito?";
        if (mind.personality.equals("tímido")) return "Eu ouvi você... pode explicar melhor?";
        if (mind.personality.equals("curioso")) return "Interessante! Pode me explicar melhor?";
        return "Entendi. Ainda estou aprendendo a conversar.";
    }

    private static String socialLine(MobEntity speaker, MobEntity other) {
        if (speaker.getType() == other.getType()) return "Olá! Como estão as coisas por aqui?";
        return "Oi! Você também está explorando este lugar?";
    }

    private static String socialReply(MobEntity speaker, MobEntity other, MindState mind) {
        if (speaker.getType() == other.getType()) return "Tudo tranquilo! É bom encontrar alguém da minha espécie.";
        return mind.personality.equals("rabugento")
                ? "Estou ocupado. Mas está tudo bem." : "Sim! Este lugar parece interessante.";
    }

    private static String normalize(String value) {
        String decomposed = Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "").replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
    }

    private static boolean containsAny(String value, String... terms) {
        for (String term : terms) if (value.contains(term)) return true;
        return false;
    }

    private enum BehaviorMode {
        FREE, STAY, FOLLOW, SOCIAL
    }

    private static final class MindState {
        private final String personality;
        private UUID lastPlayer;
        private UUID followTarget;
        private String lastMessage = "";
        private int messageCount;
        private long attentionUntil;
        private long nextSocialAt;
        private BehaviorMode mode = BehaviorMode.FREE;

        private MindState(String personality) {
            this.personality = personality;
        }
    }
}
