/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.utils;

import net.kyori.adventure.platform.modcommon.MinecraftAudiences;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.ComponentSerializer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NullMarked;

import java.util.List;

/**
 * Converts between MiniMessage strings and native Minecraft text components.
 */
@NullMarked
public final class ComponentUtils {
    private static final ComponentSerializer<net.kyori.adventure.text.Component, net.kyori.adventure.text.Component, Component> BRIDGE =
        MinecraftAudiences.nonWrappingSerializer(() -> RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));

    private ComponentUtils() {
    }

    /**
     * Parses a MiniMessage string into a Minecraft component.
     *
     * @param message the MiniMessage string.
     * @param tags    additional tag resolvers.
     * @return the parsed component.
     */
    public static Component deserialize(String message, TagResolver... tags) {
        return BRIDGE.serialize(MiniMessage.miniMessage().deserialize(message, tags));
    }

    /**
     * Parses a list of MiniMessage strings into Minecraft components in the same order.
     *
     * @param messages the MiniMessage strings.
     * @param tags     additional tag resolvers applied to each string.
     * @return the parsed components.
     */
    public static List<Component> deserialize(List<String> messages, TagResolver... tags) {
        return messages.stream()
            .map(message -> deserialize(message, tags))
            .toList();
    }

    /**
     * Serializes a Minecraft component to MiniMessage.
     *
     * @param component the Minecraft component.
     * @return the MiniMessage string.
     */
    public static String serialize(Component component) {
        return MiniMessage.miniMessage().serialize(BRIDGE.deserialize(component));
    }

    /**
     * Serializes a list of Minecraft components to MiniMessage strings in the same order.
     *
     * @param components the Minecraft components.
     * @return the MiniMessage strings.
     */
    public static List<String> serialize(List<Component> components) {
        return components.stream()
            .map(ComponentUtils::serialize)
            .toList();
    }
}
