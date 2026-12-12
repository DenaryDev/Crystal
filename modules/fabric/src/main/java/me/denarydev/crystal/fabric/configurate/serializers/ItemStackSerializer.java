/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.configurate.serializers;

import io.sapphiremc.lib.configurate.ConfigurationNode;
import io.sapphiremc.lib.configurate.serialize.SerializationException;
import io.sapphiremc.lib.configurate.serialize.TypeSerializer;
import me.denarydev.crystal.fabric.item.ItemTemplate;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Type;

/**
 * Reads and writes item stacks in the same format as {@link ItemTemplate}.
 */
@NullMarked
public final class ItemStackSerializer implements TypeSerializer<ItemStack> {
    private final ItemTemplateSerializer templates;

    /**
     * Creates a stack serializer using the supplied template serializer.
     *
     * @param templates the item template serializer.
     */
    public ItemStackSerializer(ItemTemplateSerializer templates) {
        this.templates = templates;
    }

    @Override
    public ItemStack deserialize(Type type, ConfigurationNode node) throws SerializationException {
        return templates.buildStack(templates.deserialize(type, node), node);
    }

    @Override
    public void serialize(Type type, @Nullable ItemStack stack, ConfigurationNode node) throws SerializationException {
        templates.serialize(type, stack == null ? null : ItemTemplate.of(stack), node);
    }
}
