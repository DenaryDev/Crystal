/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.configurate.common;

import io.sapphiremc.lib.configurate.objectmapping.ConfigSerializable;
import me.denarydev.crystal.fabric.utils.ComponentUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * An item display name and lore pair, suitable for serialization via Configurate.
 */
@NullMarked
@ConfigSerializable
public final class NameAndLore {
    private @Nullable String name;
    private @Nullable List<String> lore;

    private NameAndLore() {
    }

    private NameAndLore(String name, @Nullable List<String> lore) {
        this.name = name;
        this.lore = lore;
    }

    /**
     * Creates a name-and-lore pair with no lore.
     *
     * @param name the item display name.
     * @return a new instance with no lore.
     */
    @Contract(
        value = "_ -> new",
        pure = true
    )
    public static NameAndLore of(String name) {
        return new NameAndLore(name, null);
    }

    /**
     * Creates a name-and-lore pair with the given lore lines.
     *
     * @param name the item display name.
     * @param lore the lore lines.
     * @return a new instance with the given name and lore.
     */
    @Contract(
        value = "_, _ -> new",
        pure = true
    )
    public static NameAndLore of(String name, String... lore) {
        return new NameAndLore(name, Arrays.asList(lore));
    }

    /**
     * Creates a name-and-lore pair with the given lore list.
     *
     * @param name the item display name.
     * @param lore the lore lines.
     * @return a new instance with the given name and lore.
     */
    @Contract(
        value = "_, _ -> new",
        pure = true
    )
    public static NameAndLore of(String name, List<String> lore) {
        return new NameAndLore(name, lore);
    }

    /**
     * Returns the raw (unparsed) display name string.
     *
     * @return the display name, or {@code null} if absent from the configuration.
     * @see NameAndLore#name(TagResolver...)
     */
    public @Nullable String rawName() {
        return name;
    }

    /**
     * Returns the display name as a {@link Component} parsed by MiniMessage.
     *
     * @param placeholders the tag resolvers to apply.
     * @return the formatted display name.
     * @throws NullPointerException if the configuration has no display name.
     */
    public Component name(TagResolver... placeholders) {
        return ComponentUtils.deserialize(Objects.requireNonNull(name, "Item display name is missing"), placeholders);
    }

    /**
     * Returns the raw (unparsed) lore lines.
     *
     * @return the lore lines, or {@code null} if no lore was set.
     * @see NameAndLore#lore(TagResolver...)
     */
    public @Nullable List<String> rawLore() {
        return lore;
    }

    /**
     * Returns the lore as a list of {@link Component}s parsed by MiniMessage.
     *
     * @param tags the tag resolvers to apply.
     * @return the formatted lore lines, or {@code null} if no lore was set.
     */
    public @Nullable List<Component> lore(TagResolver... tags) {
        if (lore == null) {
            return null;
        }

        return lore.stream()
            .map(line -> ComponentUtils.deserialize(line, tags))
            .toList();
    }

    /**
     * Applies the display name and lore to the given item.
     *
     * @param item         the item to modify.
     * @param placeholders the tag resolvers to apply to the name and lore.
     * @return the same item with the updated display name and lore.
     * @throws NullPointerException if the configuration has no display name.
     */
    public ItemStack apply(ItemStack item, TagResolver... placeholders) {
        item.set(DataComponents.CUSTOM_NAME, name(placeholders));
        final List<Component> formattedLore = lore(placeholders);
        if (formattedLore != null) {
            item.set(DataComponents.LORE, new ItemLore(formattedLore));
        }

        return item;
    }
}
