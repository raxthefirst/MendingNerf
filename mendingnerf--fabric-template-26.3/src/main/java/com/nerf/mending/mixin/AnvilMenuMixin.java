package com.nerf.mending.mixin;

import com.nerf.mending.listeners.MendingBlockListener;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public class AnvilMenuMixin {

    @Inject(method = "createResult", at = @At("RETURN"))
    private void onCreateResult(CallbackInfo ci) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        
        // Slot 0 = Unelata de baza, Slot 1 = Cartea / Materialul de adaos, Slot 2 = Rezultatul
        ItemStack firstItem = menu.getSlot(0).getItem();
        ItemStack secondItem = menu.getSlot(1).getItem();
        ItemStack result = menu.getSlot(2).getItem();

        if (!result.isEmpty()) {
            // Verifica daca macar un item are tag-ul de legitimitate de la Trader
            boolean isLegit = MendingBlockListener.isTraderMending(firstItem) || MendingBlockListener.isTraderMending(secondItem);
            
            if (isLegit) {
                MendingBlockListener.applyTraderMendingTag(result);
            }
        }
    }
}