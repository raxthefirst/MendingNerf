package com.nerf.mending.commands;

import com.nerf.mending.MendingNERF;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class StartFunCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("startfun")
            .requires(source -> {
                if (source.getEntity() instanceof ServerPlayer player) {
                    return source.getServer().getPlayerList().isOp(player.nameAndId());
                }
                return true;
            })
            .executes(context -> {
                MinecraftServer server = context.getSource().getServer();
                List<ServerPlayer> players = server.getPlayerList().getPlayers();

                if (players.isEmpty()) {
                    context.getSource().sendFailure(Component.literal("§cNu exista niciun jucator online pe server!"));
                    return 0;
                }

                startCountdown(server);
                return 1;
            })
        );
    }

    private static void playSound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
    player.connection.send(new ClientboundSoundPacket(
        BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
        SoundSource.PLAYERS,
        player.getX(), player.getY(), player.getZ(),
        volume, pitch,
        player.level().getRandom().nextLong()
    ));
}

    private static void startCountdown(MinecraftServer server) {
        final int[] ticks = {0};
        final boolean[] finished = {false};

        ServerTickEvents.EndTick listener = new ServerTickEvents.EndTick() {
            @Override
            public void onEndTick(MinecraftServer currentServer) {
                if (finished[0]) return;

                ticks[0]++;
                if (ticks[0] % 20 != 0) return;

                int secondsPassed = ticks[0] / 20;
                List<ServerPlayer> players = currentServer.getPlayerList().getPlayers();

                if (secondsPassed == 1) {
                    for (ServerPlayer p : players) {
                        sendTitle(p, "§cUn jucator va fi ales aleatoriu.", 10, 60, 10);
                        playSound(p, SoundEvents.BEACON_DEACTIVATE, 1.0f, 0.6f);
                    }
                } else if (secondsPassed == 5) {
                    for (ServerPlayer p : players) {
                        sendTitle(p, "§cEl va primi un mic spoiler.", 10, 80, 10);
                        playSound(p, SoundEvents.AMBIENT_CAVE, 1.0f, 0.8f);
                    }
                } else if (secondsPassed == 53) {
                    for (ServerPlayer p : players) {
                        sendTitle(p, "§aI se va arata viitorul...", 10, 80, 10);
                        playSound(p, SoundEvents.NOTE_BLOCK_DIDGERIDOO, 1.0f, 0.8f);
                    }
                } else if (secondsPassed == 57) {
                    sendCountdown(players, "3", 1.0f);
                } else if (secondsPassed == 58) {
                    sendCountdown(players, "2", 1.2f);
                } else if (secondsPassed == 59) {
                    sendCountdown(players, "1", 1.5f);
                } else if (secondsPassed >= 60) {
                    giveChestToLuckyPlayer(currentServer);
                    finished[0] = true;
                }
            }
        };

        ServerTickEvents.END_SERVER_TICK.register(listener);
    }

    private static void sendCountdown(List<ServerPlayer> players, String text, float pitch) {
        for (ServerPlayer p : players) {
            sendTitle(p, "§ain " + text, 2, 16, 2);
            playSound(p, SoundEvents.NOTE_BLOCK_DIDGERIDOO, 1.0f, pitch);
        }
    }

    private static void sendTitle(ServerPlayer player, String text, int fadeIn, int stay, int fadeOut) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(text)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.empty()));
    }

    private static void playSound(ServerPlayer player, Holder<SoundEvent> sound, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(
            sound,
            SoundSource.PLAYERS,
            player.getX(), player.getY(), player.getZ(),
            volume, pitch,
            player.level().getRandom().nextLong()
        ));
    }

    private static void giveChestToLuckyPlayer(MinecraftServer server) {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;

        ServerPlayer luckyPlayer = players.get(ThreadLocalRandom.current().nextInt(players.size()));
        ItemStack chestItem = MendingNERF.createTradeChestItem();

        playSound(luckyPlayer, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);

        if (!luckyPlayer.getInventory().add(chestItem)) {
            ItemEntity drop = new ItemEntity(luckyPlayer.level(), luckyPlayer.getX(), luckyPlayer.getY(), luckyPlayer.getZ(), chestItem);
            luckyPlayer.level().addFreshEntity(drop);
        }

        luckyPlayer.sendSystemMessage(Component.literal("§ePoti plasa cufarul pe jos oricand doresti tu. Cu cat dureaza mai mult pana il pui... cu atat mai interesant va deveni viiotrul. §cSingura CONDITIE !OBILIGATORIE! este sa vada toata lumea unde il pui. §e(trebuie sa ii chemi pe toti cand il pui pe jos)"));

        for (ServerPlayer p : players) {
            if (!p.getUUID().equals(luckyPlayer.getUUID())) {
                sendTitle(p, "§cAnumite informatii i-au fost dezvaluite unui jucator.", 10, 80, 20);
                playSound(p, SoundEvents.ELDER_GUARDIAN_CURSE, 0.7f, 1.2f);
            }
        }
    }
}