package com.nerf.mending.listeners;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class FragmentLootListener {

    private static final float CHANCE_FLOAT = 0.02f;

    private record FragmentData(int index, String encodedName, int amount, int nameIndent, int amountIndent) {}

    private static final List<FragmentData> FRAGMENTS = List.of(
            new FragmentData(1, "LURQ EORFNV", 256, 6, 12),     // IRON BLOCKS
            new FragmentData(2, "JROG EORFNV", 256, 6, 12),     // GOLD BLOCKS
            new FragmentData(3, "QHWKHU VWDUV", 32, 5, 13),     // NETHER STARS
            new FragmentData(4, "RDN ORJV", 256, 8, 12),        // OAK LOGS
            new FragmentData(5, "VSUXFH ORJV", 256, 5, 12),     // SPRUCE LOGS
            new FragmentData(6, "JXQSRZGHU", 256, 7, 12),       // GUNPOWDER
            new FragmentData(7, "FDUURWV", 320, 8, 12)          // CARROTS
    );

    public static void register() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (source.isBuiltin() && key.identifier().getPath().startsWith("chests/")) {
                int randomIndex = ThreadLocalRandom.current().nextInt(FRAGMENTS.size());
                FragmentData data = FRAGMENTS.get(randomIndex);

                String title = "Fragment " + data.index() + "/7";
                String spacesName = " ".repeat(data.nameIndent());
                String spacesAmount = " ".repeat(data.amountIndent());

                String pageContent = "\n == FRAGMENT " + data.index() + "/7 ==\n\n\n"
                        + "     LQJUHGLHQWV:\n\n"
                        + spacesName + data.encodedName() + "\n\n\n"
                        + spacesAmount + data.amount();

                WrittenBookContent content = new WrittenBookContent(
                        Filterable.passThrough(title),
                        "§kXXXXX",
                        0,
                        List.of(Filterable.passThrough(Component.literal(pageContent))),
                        true
                );

                // Extragem functiile in variabile pentru a evita conflictele de wildcards generice din IDE
                var nameFunction = SetComponentsFunction.setComponent(DataComponents.CUSTOM_NAME, Component.literal("§6§l" + title));
                var contentFunction = SetComponentsFunction.setComponent(DataComponents.WRITTEN_BOOK_CONTENT, content);

                LootPool pool = LootPool.lootPool()
                        .when(LootItemRandomChanceCondition.randomChance(CHANCE_FLOAT))
                        .add(LootItem.lootTableItem(Items.WRITTEN_BOOK)
                                .apply(nameFunction)
                                .apply(contentFunction)
                        )
                        .build();

                tableBuilder.pool(pool);
            }
        });
    }
}