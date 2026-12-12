/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.item;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Stores a stack and optional MiniMessage overrides for its name and lore.
 */
@NullMarked
public final class ItemTemplate {
    private final ItemStack baseItem;
    private final @Nullable String name;
    private final @Nullable List<String> lore;

    private ItemTemplate(ItemStack item, @Nullable String name, @Nullable List<String> lore) {
        this.baseItem = item.copy();
        this.name = name;
        this.lore = lore == null ? null : List.copyOf(lore);
    }

    /**
     * Creates a template builder with a stack of the given item type.
     *
     * @param item the base item type.
     * @return the template builder.
     */
    public static Builder builder(ItemLike item) {
        return of(new ItemStack(item)).toBuilder();
    }

    /**
     * Creates a template from a copy of the supplied stack.
     *
     * @param item the base stack.
     * @return the template.
     */
    public static ItemTemplate of(ItemStack item) {
        return new ItemTemplate(item, null, null);
    }

    /**
     * Returns a copy of the base stack.
     *
     * @return the base stack copy.
     */
    public ItemStack baseItem() {
        return this.baseItem.copy();
    }

    /**
     * Returns the raw MiniMessage display name.
     *
     * @return the display name override, or {@code null} to use the base name.
     */
    public @Nullable String name() {
        return this.name;
    }

    /**
     * Returns the raw MiniMessage lore.
     *
     * @return the immutable lore override, or {@code null} to use the base lore.
     */
    public @Nullable List<String> lore() {
        return this.lore;
    }

    /**
     * Builds a stack with the configured text overrides.
     *
     * @param resolvers the MiniMessage tag resolvers.
     */
    public ItemStack build(TagResolver... resolvers) {
        return build(UnaryOperator.identity(), resolvers);
    }

    /**
     * Processes the configured name and each lore line before parsing MiniMessage.
     *
     * @param preprocessor the transformation applied to each configured string.
     * @param resolvers    the MiniMessage tag resolvers.
     */
    public ItemStack build(UnaryOperator<String> preprocessor, TagResolver... resolvers) {
        final ItemBuilder item = ItemBuilder.fromItem(this.baseItem);
        if (this.name != null) {
            item.displayNameRich(preprocessor.apply(this.name), resolvers);
        }

        if (this.lore != null) {
            item.loreRich(this.lore.stream().map(preprocessor).toList(), resolvers);
        }

        return item.build();
    }

    /**
     * Creates a builder initialized with this template's settings.
     *
     * @return the template builder.
     */
    public Builder toBuilder() {
        return new Builder(baseItem())
            .name(this.name)
            .lore(this.lore);
    }

    /**
     * Configures the base stack and text overrides for an item template.
     */
    public static final class Builder {
        private ItemStack item;
        private @Nullable String name;
        private @Nullable List<String> lore;

        private Builder(ItemStack item) {
            this.item = item;
        }

        /**
         * Replaces the base stack with a copy of the supplied stack.
         *
         * @param item the new base stack.
         */
        public Builder item(ItemStack item) {
            this.item = item.copy();
            return this;
        }

        /**
         * Sets the base stack count.
         *
         * @param amount the positive stack count.
         * @throws IllegalArgumentException if the amount is less than one.
         */
        public Builder amount(int amount) {
            item = ItemBuilder.fromItem(item).amount(amount).build();
            return this;
        }

        /**
         * Sets the MiniMessage name override.
         *
         * @param name the display name, or {@code null} to use the base name.
         */
        public Builder name(@Nullable String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the MiniMessage lore override.
         *
         * @param lore the lore lines, or {@code null} to use the base lore.
         */
        public Builder lore(@Nullable List<String> lore) {
            this.lore = lore;
            return this;
        }

        /**
         * Creates a template from the configured stack and overrides.
         */
        public ItemTemplate build() {
            return new ItemTemplate(item, name, lore);
        }
    }
}
