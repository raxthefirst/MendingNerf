package com.nerf.mending.listeners;

import com.nerf.mending.MendingNERF;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.MerchantOffer;

public class MendingBlockListener {

    public static void register() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClientSide() && entity instanceof Villager villager) {
                var offers = villager.getOffers();
                for (int i = 0; i < offers.size(); i++) {
                    MerchantOffer offer = offers.get(i);
                    ItemStack result = offer.getResult();
                    
                    if (hasMending(result) && !isTraderMending(result)) {
                        ItemStack replacement = new ItemStack(Items.ENCHANTED_BOOK);

                        var enchantRegistry = world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                        var unbreakingKey = ResourceKey.create(Registries.ENCHANTMENT, Identifier.withDefaultNamespace("unbreaking"));
                        
                        enchantRegistry.get(unbreakingKey).ifPresent(holder -> {
                            ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
                            mutable.set(holder, 3);
                            replacement.set(DataComponents.STORED_ENCHANTMENTS, mutable.toImmutable());
                        });

                        offers.set(i, new MerchantOffer(
                                offer.getItemCostA(),
                                offer.getItemCostB(),
                                replacement,
                                offer.getUses(),
                                offer.getMaxUses(),
                                offer.getXp(),
                                offer.getPriceMultiplier()
                        ));
                    }
                }
            }
            return InteractionResult.PASS;
        });
    }

    public static boolean hasMending(ItemStack stack) {
        if (stack.isEmpty()) return false;

        ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored != null) {
            for (var entry : stored.entrySet()) {
                if (entry.getKey().is(Identifier.withDefaultNamespace("mending"))) return true;
            }
        }

        ItemEnchantments regular = stack.get(DataComponents.ENCHANTMENTS);
        if (regular != null) {
            for (var entry : regular.entrySet()) {
                if (entry.getKey().is(Identifier.withDefaultNamespace("mending"))) return true;
            }
        }
        return false;
    }

    public static boolean isTraderMending(ItemStack stack) {
        if (stack.isEmpty()) return false;
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            return customData.copyTag().getBoolean(MendingNERF.CUSTOM_MENDING_TAG_KEY).orElse(false);
        }
        return false;
    }

    // Metoda apelata de AnvilMenuMixin
    public static void applyTraderMendingTag(ItemStack stack) {
        if (stack.isEmpty()) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, c -> {
            CompoundTag tag = new CompoundTag();
            tag.putBoolean(MendingNERF.CUSTOM_MENDING_TAG_KEY, true);
            c.merge(tag);
        });
    }

    // Metoda apelata de LootTableMixin (pescuit, dungeon-uri, mob drops)
    public static void sanitizeItem(ItemStack stack, RegistryAccess registries) {
        if (stack.isEmpty() || !hasMending(stack) || isTraderMending(stack)) return;

        ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored != null) {
            ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(stored);
            mutable.removeIf(holder -> holder.is(Identifier.withDefaultNamespace("mending")));
            
            // Daca a ramas o carte goala dupa eliminarea Mending-ului, bagam Unbreaking III
            if (mutable.keySet().isEmpty() && registries != null && stack.is(Items.ENCHANTED_BOOK)) {
                var unbreakingKey = ResourceKey.create(Registries.ENCHANTMENT, Identifier.withDefaultNamespace("unbreaking"));
                registries.lookupOrThrow(Registries.ENCHANTMENT).get(unbreakingKey).ifPresent(holder -> {
                    mutable.set(holder, 3);
                });
            }
            stack.set(DataComponents.STORED_ENCHANTMENTS, mutable.toImmutable());
        }

        ItemEnchantments regular = stack.get(DataComponents.ENCHANTMENTS);
        if (regular != null) {
            ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(regular);
            mutable.removeIf(holder -> holder.is(Identifier.withDefaultNamespace("mending")));
            stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
        }
    }
}