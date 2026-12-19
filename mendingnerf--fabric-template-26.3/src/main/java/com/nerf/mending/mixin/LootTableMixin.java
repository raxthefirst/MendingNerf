package com.nerf.mending.mixin;

import com.nerf.mending.listeners.MendingBlockListener;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LootTable.class)
public class LootTableMixin {

    // 1. Intercepteaza tot loot-ul aruncat de mobi, pescuit si piglini
    @Inject(method = "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;", at = @At("RETURN"))
    private void onGetRandomItems(LootParams params, CallbackInfoReturnable<ObjectArrayList<ItemStack>> cir) {
        ObjectArrayList<ItemStack> items = cir.getReturnValue();
        if (items != null) {
            RegistryAccess registryAccess = params.getLevel().registryAccess();
            for (ItemStack item : items) {
                MendingBlockListener.sanitizeItem(item, registryAccess);
            }
        }
    }

    // 2. Intercepteaza loot-ul generat direct in cuferele din structuri / dungeons
    @Inject(method = "fill", at = @At("RETURN"))
    private void onFill(Container container, LootParams params, long seed, CallbackInfo ci) {
        RegistryAccess registryAccess = params.getLevel().registryAccess();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            MendingBlockListener.sanitizeItem(stack, registryAccess);
        }
    }
}