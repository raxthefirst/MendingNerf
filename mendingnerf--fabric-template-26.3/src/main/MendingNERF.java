package com.nerf.mending;

import com.nerf.commands.StartFunCommand;
import com.nerf.mending.listeners.FragmentLootListener;
import com.nerf.mending.listeners.MendingBlockListener;
import com.nerf.mending.listeners.TradeChestListener;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MendingNERF implements ModInitializer {
    public static final String MOD_ID = "mendingnerf";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final String TRADE_CHEST_TAG_KEY = "trade_chest_block";
    public static final String CUSTOM_MENDING_TAG_KEY = "legit_trader_mending";

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("chest")
                .requires(source -> {
                    if (source.getEntity() instanceof ServerPlayer player) {
                        return source.getServer().getPlayerList().isOp(player.nameAndId());
                    }
                    return true;
                })
                .executes(context -> {
                    if (!(context.getSource().getEntity() instanceof ServerPlayer player)) {
                        context.getSource().sendFailure(Component.literal("§cComanda poate fi rulata doar de jucatori!"));
                        return 0;
                    }

                    ItemStack chestItem = createTradeChestItem();

                    if (!player.getInventory().add(chestItem)) {
                        ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), chestItem);
                        player.level().addFreshEntity(drop);
                        player.sendSystemMessage(Component.literal("§eInventarul tau a fost plin, cufarul a fost aruncat pe jos! Poti plasa cufarul oricand doresti tu. Cu cat dureaza mai mult pana il pui... cu atat mai interesant va deveni viiotrul. §cSingura CONDITIE !OBILIGATORIE! este sa vada toata lumea unde il pui. §e(trebuie sa ii chemi pe toti cand il pui pe jos)"));
                    } else {
                        player.sendSystemMessage(Component.literal("§ePoti plasa cufarul pe jos oricand doresti tu. Cu cat dureaza mai mult pana il pui... cu atat mai interesant va deveni viiotrul. §cSingura CONDITIE !OBILIGATORIE! este sa vada toata lumea unde il pui. §e(trebuie sa ii chemi pe toti cand il pui pe jos)"));
                    }
                    return 1;
                })
            );

            StartFunCommand.register(dispatcher);
        });

        TradeChestListener.register();
        MendingBlockListener.register();
        FragmentLootListener.register();

        LOGGER.info("MendingNERF a fost activat cu succes!");
    }

    public static ItemStack createTradeChestItem() {
        ItemStack chest = new ItemStack(Items.CHEST);
        chest.set(DataComponents.CUSTOM_NAME, Component.literal("§6§lChest"));

        CompoundTag tag = new CompoundTag();
        tag.putBoolean(TRADE_CHEST_TAG_KEY, true);
        CustomData.update(DataComponents.CUSTOM_DATA, chest, c -> c.merge(tag));

        return chest;
    }
}