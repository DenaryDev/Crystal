/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.configurate.serializers;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.ToNumberPolicy;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import io.sapphiremc.lib.configurate.ConfigurationNode;
import io.sapphiremc.lib.configurate.serialize.SerializationException;
import io.sapphiremc.lib.configurate.serialize.TypeSerializer;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Type;
import java.util.function.Supplier;

/**
 * Uses a Minecraft codec to read and write a Configurate node.
 *
 * @param <T> the type handled by the codec.
 */
@NullMarked
public final class CodecSerializer<T> implements TypeSerializer<T> {
    private static final Gson GSON = new GsonBuilder()
        .setObjectToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE)
        .create();

    private final Codec<T> codec;
    private final Supplier<DynamicOps<JsonElement>> ops;

    /**
     * Creates a serializer that uses the supplied codec and JSON operations.
     *
     * @param codec the codec for the serialized type.
     * @param ops   supplies JSON operations with any required registry context.
     */
    public CodecSerializer(Codec<T> codec, Supplier<DynamicOps<JsonElement>> ops) {
        this.codec = codec;
        this.ops = ops;
    }

    @Override
    public T deserialize(Type type, ConfigurationNode node) throws SerializationException {
        return codec.parse(ops.get(), GSON.toJsonTree(node.raw()))
            .getOrThrow(message -> new SerializationException(node, type, message));
    }

    @Override
    public void serialize(Type type, @Nullable T value, ConfigurationNode node) throws SerializationException {
        if (value == null) {
            node.raw(null);
            return;
        }

        final JsonElement encoded = codec.encodeStart(ops.get(), value)
            .getOrThrow(message -> new SerializationException(node, type, message));

        node.raw(GSON.fromJson(encoded, Object.class));
    }
}
