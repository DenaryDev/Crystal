/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.item;

import io.sapphiremc.lib.configurate.BasicConfigurationNode;
import io.sapphiremc.lib.configurate.ConfigurationNode;
import io.sapphiremc.lib.configurate.serialize.SerializationException;
import me.denarydev.crystal.fabric.configurate.serializers.ItemStackSerializer;
import me.denarydev.crystal.fabric.configurate.serializers.ItemTemplateSerializer;
import me.denarydev.crystal.fabric.utils.HeadUtils;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemStackLimitsTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())
            .forEach(DataComponentInitializers.PendingComponents::apply);
    }

    @Test
    void buildersSetTheLimitAtBuildTime() {
        final ItemStack pearls = ItemBuilder.empty().amount(64).type(Items.ENDER_PEARL).duplicate().build();
        assertEquals(64, pearls.getCount());
        assertEquals(64, pearls.getMaxStackSize());
        assertEquals(16, ItemBuilder.fromItem(Items.ENDER_PEARL).amount(8).build().getMaxStackSize());

        final ItemTemplate template = ItemTemplate.builder(Items.ENDER_PEARL).maxStackSize(32).amount(8).build();
        assertEquals(32, template.toBuilder().build().build().getMaxStackSize());
        assertThrows(IllegalStateException.class, () -> template.toBuilder().amount(33).build().build());
        assertThrows(IllegalStateException.class, () -> ItemBuilder.fromItem(Items.DIAMOND_PICKAXE).maxStackSize(16).build());
        assertFalse(ItemBuilder.fromItem(Items.DIAMOND_PICKAXE).amount(2).build().has(DataComponents.MAX_DAMAGE));
    }

    @Test
    void configRestoresAnIndividuallyStackableTool() throws SerializationException {
        final ItemStackSerializer serializer = new ItemStackSerializer(new ItemTemplateSerializer());
        final ConfigurationNode input = BasicConfigurationNode.root();
        input.node("item").set("minecraft:diamond_pickaxe");
        input.node("damage").set(7);
        input.node("max-stack-size").set(16);

        final ItemStack tool = serializer.deserialize(ItemStack.class, input);
        assertEquals(1, tool.getCount());
        assertEquals(16, tool.getMaxStackSize());
        assertFalse(tool.has(DataComponents.MAX_DAMAGE));
        assertFalse(tool.has(DataComponents.DAMAGE));
        assertTrue(ItemStack.validateStrict(tool).isSuccess());

        final ConfigurationNode saved = BasicConfigurationNode.root();
        serializer.serialize(ItemStack.class, tool, saved);
        assertEquals(16, saved.node("max-stack-size").getInt());
        assertFalse(saved.hasChild("components"));
        assertTrue(ItemStack.validateStrict(serializer.deserialize(ItemStack.class, saved)).isSuccess());
    }

    @Test
    void configIncreasesTheLimitAndRejectsAnExplicitConflict() throws SerializationException {
        final ItemTemplateSerializer serializer = new ItemTemplateSerializer();
        final ConfigurationNode input = BasicConfigurationNode.root();
        input.node("item").set("minecraft:ender_pearl");
        input.node("amount").set(64);

        final ItemStack stack = serializer.deserialize(ItemTemplate.class, input).build();
        assertEquals(64, stack.getCount());
        assertEquals(64, stack.getMaxStackSize());

        input.node("max-stack-size").set(32);
        assertThrows(SerializationException.class, () -> serializer.deserialize(ItemTemplate.class, input));
        input.node("max-stack-size").set(100);
        assertThrows(SerializationException.class, () -> serializer.deserialize(ItemTemplate.class, input));
    }

    @Test
    void explicitLimitTakesPrecedenceOverTheNativeComponent() throws SerializationException {
        final ItemTemplateSerializer serializer = new ItemTemplateSerializer();
        final ConfigurationNode input = BasicConfigurationNode.root();
        input.node("item").set("minecraft:ender_pearl");
        input.node("count").set(8);
        input.node("components", "minecraft:max_stack_size").set(24);
        assertEquals(24, serializer.deserialize(ItemTemplate.class, input).build().getMaxStackSize());

        input.node("max-stack-size").set(32);
        final ItemTemplate template = serializer.deserialize(ItemTemplate.class, input);
        assertEquals(32, template.build().getMaxStackSize());

        final ConfigurationNode saved = BasicConfigurationNode.root();
        serializer.serialize(ItemTemplate.class, template, saved);
        assertEquals(32, saved.node("max-stack-size").getInt());
        assertFalse(saved.hasChild("components"));
    }

    @Test
    void headsAreClampedToTheSupportedRange() {
        final ItemStack heads = HeadUtils.createHead("abc123", 100);
        assertEquals(99, heads.getCount());
        assertEquals(99, heads.getMaxStackSize());
        assertTrue(heads.has(DataComponents.PROFILE));
        assertEquals(1, HeadUtils.createHead("abc123", 0).getCount());
    }
}
