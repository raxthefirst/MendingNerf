package com.nerf.mending.listeners;

import com.nerf.mending.MendingNERF;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.ChatFormatting;

import java.util.List;

public class TradeChestListener {

    private static final int REQUIRED_IRON_BLOCKS = 256;
    private static final int REQUIRED_GOLD_BLOCKS = 256;
    private static final int REQUIRED_NETHERSTARS = 32;
    private static final int REQUIRED_OAK_LOGS = 256;
    private static final int REQUIRED_SPRUCE_LOGS = 256;
    private static final int REQUIRED_GUNPOWDER = 256;
    private static final int REQUIRED_CARROTS = 320;

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (level.isClientSide()) return InteractionResult.PASS;

            BlockPos pos = hitResult.getBlockPos();
            BlockEntity blockEntity = level.getBlockEntity(pos);

            if (blockEntity instanceof ChestBlockEntity chest && isTradeChest((ServerLevel) level, pos)) {
                if (player instanceof ServerPlayer sp) {
                    checkAndTrade((ServerLevel) level, chest, sp);
                }
            }

            ///culoare galbena peste chest
            if (blockEntity instanceof ChestBlockEntity chest && isTradeChest((ServerLevel) level, pos)) {
                if (player instanceof ServerPlayer sp) {
                    
                    // 1. Facem verificarea pentru trade (ca înainte)
                    checkAndTrade((ServerLevel) level, chest, sp);
                    
                    // 2. Creăm o interfață nouă cu titlul care conține caracterul tău grafic
                    sp.openMenu(new SimpleMenuProvider(
                        (syncId, playerInventory, playerEntity) -> ChestMenu.threeRows(syncId, playerInventory, chest),
                        Component.literal("\uE231\uE001").withStyle(ChatFormatting.WHITE)
                    ));
                    
                    // 3. OPRIM interacțiunea default a jocului, astfel încât să nu deschidă cufărul de două ori
                    return InteractionResult.SUCCESS;
                }
            }

            ItemStack held = player.getItemInHand(hand);
            CustomData customData = held.get(DataComponents.CUSTOM_DATA);
            if (customData != null && customData.copyTag().getBoolean(MendingNERF.TRADE_CHEST_TAG_KEY).orElse(false)) {
                BlockPos placePos = pos.relative(hitResult.getDirection());
                level.getServer().execute(() -> {
                    
                    // Accesăm registrul entităților fix cum am accesat registrul de enchant-uri
                    var entityRegistry = level.registryAccess().lookupOrThrow(Registries.ENTITY_TYPE);
                    var markerKey = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.withDefaultNamespace("marker"));
                    var markerHolder = entityRegistry.get(markerKey);

                    markerHolder.ifPresent(holder -> {
                        EntityType<?> markerType = holder.value();
                        // Creăm entitatea specificând motivul spawnării (pentru a satisface noul API din 1.21+)
                        Entity marker = markerType.create((ServerLevel) level, EntitySpawnReason.COMMAND);
                        if (marker != null) {
                            marker.setPos(placePos.getX() + 0.5, placePos.getY() + 0.5, placePos.getZ() + 0.5);
                            marker.setCustomName(Component.literal("sacred_chest_marker"));
                            ((ServerLevel) level).addFreshEntity(marker);
                        }
                    });
                    
                    player.sendSystemMessage(Component.literal("§eInformatia urmatoare o poti pastra pentru tine. O poti spune tuturor. Este decizia ta. Poate fi importanta sau poate nu va avea nicio semnificatie. TU DECIZI daca o citesti cu voce tare sau nu: §6AUTORUL operei 'Commentarii de Bello Gallico' a scris in cartea sa: <<Omul care nu cunoaste limba straina nu stie nimic despre propria sa limba.>>"));
                });
            }

            return InteractionResult.PASS;
        });

        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            if (!level.isClientSide() && isTradeChest((ServerLevel) level, pos)) {
                boolean isOp = level.getServer().getPlayerList().isOp(player.nameAndId());
                if (!isOp || !player.isShiftKeyDown()) {
                    if (player instanceof ServerPlayer sp) {
                        sp.sendSystemMessage(Component.literal("§cNu distruge acest cufar! Va fi foarte important in viitor."));
                    }
                    return false;
                } else if (player instanceof ServerPlayer sp) {
                    sp.sendSystemMessage(Component.literal("§eAi spart Cufarul Sacru :))"));
                    
                    AABB boundingBox = new AABB(pos);
                    for (Entity entity : ((ServerLevel) level).getEntities((Entity) null, boundingBox)) {
                        if (entity.hasCustomName() && "sacred_chest_marker".equals(entity.getCustomName().getString())) {
                            entity.discard();
                        }
                    }
                }
            }
            return true;
        });
    }

    public static boolean isTradeChest(ServerLevel level, BlockPos pos) {
        AABB boundingBox = new AABB(pos);
        for (Entity entity : level.getEntities((Entity) null, boundingBox)) {
            if (entity.hasCustomName() && "sacred_chest_marker".equals(entity.getCustomName().getString())) {
                return true;
            }
        }
        return false;
    }

    public static void checkAndTrade(ServerLevel level, ChestBlockEntity chest, ServerPlayer player) {
        int iron = countItem(chest, Items.IRON_BLOCK);
        int gold = countItem(chest, Items.GOLD_BLOCK);
        int netherStars = countItem(chest, Items.NETHER_STAR);
        int oak = countItem(chest, Items.OAK_LOG);
        int spruce = countItem(chest, Items.SPRUCE_LOG);
        int gunpowder = countItem(chest, Items.GUNPOWDER);
        int carrots = countItem(chest, Items.CARROT);

        if (iron >= REQUIRED_IRON_BLOCKS && gold >= REQUIRED_GOLD_BLOCKS &&
            netherStars >= REQUIRED_NETHERSTARS && oak >= REQUIRED_OAK_LOGS &&
            spruce >= REQUIRED_SPRUCE_LOGS && gunpowder >= REQUIRED_GUNPOWDER &&
            carrots >= REQUIRED_CARROTS) {

            removeItem(chest, Items.IRON_BLOCK, REQUIRED_IRON_BLOCKS);
            removeItem(chest, Items.GOLD_BLOCK, REQUIRED_GOLD_BLOCKS);
            removeItem(chest, Items.NETHER_STAR, REQUIRED_NETHERSTARS);
            removeItem(chest, Items.OAK_LOG, REQUIRED_OAK_LOGS);
            removeItem(chest, Items.SPRUCE_LOG, REQUIRED_SPRUCE_LOGS);
            removeItem(chest, Items.GUNPOWDER, REQUIRED_GUNPOWDER);
            removeItem(chest, Items.CARROT, REQUIRED_CARROTS);

            ItemStack mendingBook = createTraderMendingBook(level);

            BlockPos pos = chest.getBlockPos();
            ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, mendingBook);
            level.addFreshEntity(drop);

            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
            level.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.8f, 1.2f);

            player.sendSystemMessage(Component.literal("§6✦ Foloseste-o cu intelepciune!"));
        }
    }

    private static int countItem(ChestBlockEntity chest, Item item) {
        int count = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void removeItem(ChestBlockEntity chest, Item item, int amount) {
        int left = amount;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                int count = stack.getCount();
                if (count <= left) {
                    left -= count;
                    chest.setItem(i, ItemStack.EMPTY);
                } else {
                    stack.shrink(left);
                    left = 0;
                }
                if (left <= 0) break;
            }
        }
    }

    public static ItemStack createTraderMendingBook(ServerLevel level) {
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);

        var enchantmentRegistry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var mendingKey = ResourceKey.create(Registries.ENCHANTMENT, Identifier.withDefaultNamespace("mending"));
        var mendingHolder = enchantmentRegistry.get(mendingKey);

        mendingHolder.ifPresent(holder -> {
            ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            mutable.set(holder, 1);
            book.set(DataComponents.STORED_ENCHANTMENTS, mutable.toImmutable());
        });

        book.set(DataComponents.CUSTOM_NAME, Component.literal("§d§lMending"));
        book.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("§5Truda sa-ti fie rasplatita!"))));

        CompoundTag tag = new CompoundTag();
        tag.putBoolean(MendingNERF.CUSTOM_MENDING_TAG_KEY, true);
        CustomData.update(DataComponents.CUSTOM_DATA, book, c -> c.merge(tag));

        return book;
    }
}