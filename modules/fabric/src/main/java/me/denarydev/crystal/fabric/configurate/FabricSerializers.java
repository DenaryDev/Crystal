/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.configurate;

import com.google.gson.JsonElement;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import io.sapphiremc.lib.configurate.serialize.TypeSerializerCollection;
import me.denarydev.crystal.fabric.configurate.serializers.CodecSerializer;
import me.denarydev.crystal.fabric.configurate.serializers.ComponentSerializer;
import me.denarydev.crystal.fabric.configurate.serializers.ItemStackSerializer;
import me.denarydev.crystal.fabric.configurate.serializers.ItemTemplateSerializer;
import me.denarydev.crystal.fabric.item.ItemTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NullMarked;

import java.util.function.Supplier;

/**
 * Configurate serializers for native Minecraft types and Fabric item templates.
 */
@NullMarked
public final class FabricSerializers {
    private FabricSerializers() {
    }

    /**
     * Returns the Configurate defaults and Minecraft serializers backed by plain JSON operations.
     *
     * @return the combined serializer collection.
     */
    public static TypeSerializerCollection get() {
        final TypeSerializerCollection.Builder builder = TypeSerializerCollection.builder()
            .registerAll(TypeSerializerCollection.defaults());

        apply(builder);

        return builder.build();
    }

    /**
     * Returns the Configurate defaults and Minecraft serializers with access to dynamic registries.
     *
     * @param registries the registry lookup provider used for values such as enchantments and potions.
     * @return the combined serializer collection.
     */
    public static TypeSerializerCollection get(HolderLookup.Provider registries) {
        final TypeSerializerCollection.Builder builder = TypeSerializerCollection.builder()
            .registerAll(TypeSerializerCollection.defaults());

        apply(builder, registries);

        return builder.build();
    }

    /**
     * Registers Fabric serializers backed by plain JSON operations.
     *
     * @param builder the collection builder to update.
     */
    public static void apply(TypeSerializerCollection.Builder builder) {
        final Supplier<DynamicOps<JsonElement>> ops = () -> JsonOps.INSTANCE;
        register(builder, ops, new ComponentSerializer(ops));
    }

    /**
     * Registers Fabric serializers with access to dynamic Minecraft registries.
     *
     * @param builder    the collection builder to update.
     * @param registries the registry lookup provider.
     */
    public static void apply(TypeSerializerCollection.Builder builder, HolderLookup.Provider registries) {
        final Supplier<DynamicOps<JsonElement>> ops = () -> registries.createSerializationContext(JsonOps.INSTANCE);
        register(builder, ops, new ComponentSerializer(ops, () -> registries));
    }

    private static void register(
        TypeSerializerCollection.Builder builder,
        Supplier<DynamicOps<JsonElement>> ops,
        ComponentSerializer components
    ) {
        final ItemTemplateSerializer templates = new ItemTemplateSerializer(ops, components);
        builder
            .register(Component.class, components)
            .register(ItemTemplate.class, templates)
            .register(ItemStack.class, new ItemStackSerializer(templates))
            .register(Identifier.class, new CodecSerializer<>(Identifier.CODEC, ops))
            .register(Item.class, new CodecSerializer<>(BuiltInRegistries.ITEM.byNameCodec(), ops))
            .register(CustomModelData.class, new CodecSerializer<>(CustomModelData.CODEC, ops))
            .register(BlockPos.class, new CodecSerializer<>(PositionCodecs.BLOCK_POS, ops))
            .register(GlobalPos.class, new CodecSerializer<>(PositionCodecs.GLOBAL_POS, ops))
            .register(Vec3.class, new CodecSerializer<>(PositionCodecs.VEC3, ops));
    }
}
