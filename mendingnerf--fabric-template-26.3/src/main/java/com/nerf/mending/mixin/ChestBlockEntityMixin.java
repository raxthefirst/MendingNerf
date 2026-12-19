package com.nerf.mending.mixin;

import com.nerf.mending.listeners.TradeChestListener;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChestBlockEntity.class)
public class ChestBlockEntityMixin {

    // ID-ul sunetului din resource pack
    private static final Identifier CHEST_MUSIC_ID = Identifier.withDefaultNamespace("custom.chestmusic");

    @Inject(method = "startOpen", at = @At("HEAD"))
    private void onStartOpen(ContainerUser user, CallbackInfo ci) {
        ChestBlockEntity chest = (ChestBlockEntity) (Object) this;
        
        if (user instanceof ServerPlayer player) {
            if (chest.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel && TradeChestListener.isTradeChest(serverLevel, chest.getBlockPos())) {
                
                // Creăm un eveniment de sunet temporar
                SoundEvent customSound = SoundEvent.createVariableRangeEvent(CHEST_MUSIC_ID);
                
                // Folosim ClientboundSoundPacket standard cu un Holder direct
                player.connection.send(new ClientboundSoundPacket(
                        Holder.direct(customSound),
                        SoundSource.MASTER,
                        player.getX(),
                        player.getY(),
                        player.getZ(),
                        0.2f,
                        0.8f,
                        player.getRandom().nextLong()
                ));
            }
        }
    }

    @Inject(method = "stopOpen", at = @At("HEAD"))
    private void onStopOpen(ContainerUser user, CallbackInfo ci) {
        ChestBlockEntity chest = (ChestBlockEntity) (Object) this;
        
        if (user instanceof ServerPlayer player) {
            if (chest.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel && TradeChestListener.isTradeChest(serverLevel, chest.getBlockPos())) {

                // ClientboundStopSoundPacket folosește în continuare doar Identifier-ul
                player.connection.send(new ClientboundStopSoundPacket(
                        CHEST_MUSIC_ID,
                        SoundSource.MASTER
                ));
            }
        }
    }
}