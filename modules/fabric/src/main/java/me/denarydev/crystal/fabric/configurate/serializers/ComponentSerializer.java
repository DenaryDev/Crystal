/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.configurate.serializers;

import com.google.gson.JsonElement;
import com.mojang.serialization.DynamicOps;
import io.sapphiremc.lib.configurate.ConfigurationNode;
import io.sapphiremc.lib.configurate.serialize.SerializationException;
import io.sapphiremc.lib.configurate.serialize.TypeSerializer;
import net.kyori.adventure.platform.modcommon.MinecraftAudiences;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Type;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Reads Minecraft text components from MiniMessage or their native representation.
 * Writes MiniMessage when it preserves the full component.
 */
@NullMarked
public final class ComponentSerializer implements TypeSerializer<Component> {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final CodecSerializer<Component> nativeSerializer;
    private final net.kyori.adventure.text.serializer.ComponentSerializer<
        net.kyori.adventure.text.Component, net.kyori.adventure.text.Component, Component
    > bridge;

    /**
     * Creates a serializer for native Minecraft text components.
     *
     * @param ops supplies JSON operations for reading native components, with any required registry context.
     */
    public ComponentSerializer(Supplier<DynamicOps<JsonElement>> ops) {
        this(ops, () -> RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
    }

    /**
     * Creates a serializer with access to dynamic registries for component contents.
     *
     * @param ops        supplies JSON operations for native components.
     * @param registries supplies the registries used by Adventure's Minecraft converter.
     */
    public ComponentSerializer(Supplier<DynamicOps<JsonElement>> ops, Supplier<HolderLookup.Provider> registries) {
        this.nativeSerializer = new CodecSerializer<>(ComponentSerialization.CODEC, ops);
        this.bridge = MinecraftAudiences.nonWrappingSerializer(registries);
    }

    @Override
    public Component deserialize(Type type, ConfigurationNode node) throws SerializationException {
        if (node.rawScalar() instanceof String message) {
            try {
                return parseMiniMessage(message);
            } catch (RuntimeException exception) {
                throw new SerializationException(node, type, "Could not read the MiniMessage component", exception);
            }
        }

        return nativeSerializer.deserialize(type, node);
    }

    @Override
    public void serialize(Type type, @Nullable Component component, ConfigurationNode node) throws SerializationException {
        if (component == null) {
            node.raw(null);
            return;
        }

        final String message = losslessMiniMessage(component);
        if (message != null) {
            node.raw(message);
            return;
        }

        nativeSerializer.serialize(type, component, node);
        if (node.rawScalar() instanceof String text) {
            node.raw(Map.of("text", text));
        }
    }

    Component parseMiniMessage(String message) {
        return bridge.serialize(MINI_MESSAGE.deserialize(message));
    }

    @Nullable String losslessMiniMessage(Component component) {
        try {
            final String message = MINI_MESSAGE.serialize(bridge.deserialize(component));
            if (component.equals(parseMiniMessage(message))) {
                return message;
            }
        } catch (RuntimeException ignored) {
            // Some native events and payloads have no equivalent Adventure component or MiniMessage tag.
        }

        return null;
    }
}
