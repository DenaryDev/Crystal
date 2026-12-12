/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.paper.item;

import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.inventory.ItemStackMock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ItemBuilderTest {

    @BeforeEach
    public void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    private static List<String> plainLore(ItemStack item) {
        final List<Component> lore = item.lore();
        assertNotNull(lore);

        return lore.stream().map(PlainTextComponentSerializer.plainText()::serialize).toList();
    }

    @Test
    public void glow_setsAndResetsGlintOverride() {
        final ItemStack glowing = ItemBuilder.fromMaterial(Material.STONE).glow(true).build();
        final ItemStack reset = ItemBuilder.fromItem(glowing).resetGlow().build();

        assertEquals(Boolean.TRUE, glowing.getItemMeta().getEnchantmentGlintOverride());
        assertFalse(reset.getItemMeta().hasEnchantmentGlintOverride());
    }

    @Test
    public void itemModel_setsAndResets() {
        final NamespacedKey model = NamespacedKey.minecraft("writable_book");
        final ItemStack withModel = ItemBuilder.fromMaterial(Material.PAPER).itemModel(model).build();
        final ItemStack reset = ItemBuilder.fromItem(withModel).resetItemModel().build();

        assertEquals(model, withModel.getItemMeta().getItemModel());
        assertFalse(reset.getItemMeta().hasItemModel());
    }

    @Test
    public void appendLore_toEmptyItemBecomesLore() {
        final ItemStack item = ItemBuilder.fromMaterial(Material.STONE)
            .appendLore(Component.text("a"))
            .build();

        assertEquals(List.of("a"), plainLore(item));
    }

    @Test
    public void appendLore_keepsExistingLines() {
        final ItemStack item = ItemBuilder.fromMaterial(Material.STONE)
            .lorePlain(List.of("a"))
            .appendLore(Component.text("b"), Component.text("c"))
            .appendLorePlain(List.of("d"))
            .appendLoreRich(List.of("<name>"), Placeholder.unparsed("name", "e"))
            .build();

        assertEquals(List.of("a", "b", "c", "d", "e"), plainLore(item));
    }

    @Test
    public void appendLore_disablesDefaultItalic() {
        final ItemStack item = ItemBuilder.fromMaterial(Material.STONE)
            .appendLore(Component.text("plain"), Component.text("italic").decorate(TextDecoration.ITALIC))
            .build();

        final List<Component> lore = item.lore();
        assertNotNull(lore);
        assertEquals(TextDecoration.State.FALSE, lore.get(0).decoration(TextDecoration.ITALIC));
        assertEquals(TextDecoration.State.TRUE, lore.get(1).decoration(TextDecoration.ITALIC));
    }

    @Test
    public void appendLore_doesNotModifyExistingLines() {
        final ItemStack source = ItemStack.of(Material.STONE);
        source.lore(List.of(Component.text("vanilla")));

        final ItemStack item = ItemBuilder.fromItem(source)
            .appendLore(Component.text("added"))
            .build();

        final List<Component> lore = item.lore();
        assertNotNull(lore);
        assertEquals(TextDecoration.State.NOT_SET, lore.get(0).decoration(TextDecoration.ITALIC));
        assertEquals(List.of("vanilla", "added"), plainLore(item));
        assertEquals(1, source.lore().size());
    }

    @Test
    public void type_onEmptyBuilderProducesVisibleItem() {
        final ItemStack item = ItemBuilder.empty()
            .type(Material.PAPER)
            .build();

        assertEquals(Material.PAPER, item.getType());
        assertEquals(1, item.getAmount());
        assertFalse(item.isEmpty());
    }

    @Test
    public void type_keepsAmountOfExistingItem() {
        final ItemStack item = ItemBuilder.fromItem(ItemStack.of(Material.STONE, 5))
            .type(Material.PAPER)
            .build();

        assertEquals(Material.PAPER, item.getType());
        assertEquals(5, item.getAmount());
    }

    @Test
    public void amount_raisesLimitForTheFinalType() {
        final ItemBuilder builder = ItemBuilder.empty()
            .amount(64)
            .type(Material.ENDER_PEARL);

        final ItemStack stack = builder.duplicate().build();
        final ItemStack single = builder.amount(1).build();

        assertEquals(64, stack.getAmount());
        assertEquals(64, stack.getMaxStackSize());
        assertEquals(1, single.getAmount());
        assertEquals(16, single.getMaxStackSize());
    }

    @Test
    public void amount_preservesAnExistingLimitWhenItFits() {
        final ItemStack item = ItemBuilder.fromMaterial(Material.PAPER)
            .amount(20)
            .editMeta(meta -> meta.setMaxStackSize(30))
            .build();

        assertEquals(20, item.getAmount());
        assertEquals(30, item.getMaxStackSize());
    }

    @Test
    public void amount_rejectsCountsOutsideTheSupportedRange() {
        final ItemBuilder builder = ItemBuilder.fromMaterial(Material.STONE);

        assertThrows(IllegalArgumentException.class, () -> builder.amount(0));
        assertThrows(IllegalArgumentException.class, () -> builder.amount(100));
    }

    @Test
    public void maxStackSize_appliesExplicitLimitWhenBuildingADuplicate() {
        final ItemStack item = ItemBuilder.empty()
            .amount(20)
            .maxStackSize(30)
            .type(Material.ENDER_PEARL)
            .duplicate()
            .build();

        assertEquals(20, item.getAmount());
        assertEquals(30, item.getMaxStackSize());
    }

    @Test
    public void maxStackSize_rejectsAConflictWithTheExistingAmountAtBuildTime() {
        final ItemBuilder builder = ItemBuilder.fromItem(ItemStack.of(Material.STONE, 5))
            .maxStackSize(4);

        assertThrows(IllegalStateException.class, builder::build);
        assertEquals(4, builder.amount(4).build().getMaxStackSize());
    }

    @Test
    public void maxStackSize_rejectsLimitsOutsideTheSupportedRange() {
        final ItemBuilder builder = ItemBuilder.fromMaterial(Material.STONE);

        assertThrows(IllegalArgumentException.class, () -> builder.maxStackSize(0));
        assertThrows(IllegalArgumentException.class, () -> builder.maxStackSize(100));
        assertEquals(99, builder.maxStackSize(99).build().getMaxStackSize());
    }

    @Test
    public void maxStackSize_respectsDurabilityOfASingleItem() {
        final ItemBuilder builder = ItemBuilder.fromItem(new SwordStackMock()).maxStackSize(2);

        assertThrows(IllegalStateException.class, builder::build);

        final ItemStack stack = builder.duplicate().amount(2).build();
        assertEquals(2, stack.getMaxStackSize());
        assertFalse(stack.hasData(DataComponentTypes.MAX_DAMAGE));
        assertFalse(stack.hasData(DataComponentTypes.DAMAGE));

        final ItemStack single = builder.maxStackSize(1).build();
        assertEquals(8, single.getData(DataComponentTypes.DAMAGE));
    }

    @Test
    public void lore_nullRemoves() {
        final ItemStack item = ItemBuilder.fromMaterial(Material.STONE)
            .lorePlain(List.of("a"))
            .lore(null)
            .build();

        assertNull(item.lore());
    }

    // MockBukkit does not copy data components in its ItemStackMock clone.
    private static final class SwordStackMock extends ItemStackMock {
        private SwordStackMock() {
            super(Material.DIAMOND_SWORD);
            setData(DataComponentTypes.MAX_DAMAGE, 100);
            setData(DataComponentTypes.DAMAGE, 8);
        }

        @Override
        public ItemStack clone() {
            return new SwordStackMock();
        }
    }
}
