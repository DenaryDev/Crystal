/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.item;

import com.google.common.base.Preconditions;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.minecraft.core.component.DataComponents;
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
    private final int requestedAmount;
    private final @Nullable Integer maxStackSize;
    private final @Nullable String name;
    private final @Nullable List<String> lore;

    private ItemTemplate(Builder builder) {
        this.baseItem = builder.item.copy();
        this.requestedAmount = builder.requestedAmount;
        this.maxStackSize = builder.maxStackSize;
        this.name = builder.name;
        this.lore = builder.lore == null ? null : List.copyOf(builder.lore);
    }

    /**
     * Creates a template builder with a stack of the given item type.
     *
     * @param item the base item type.
     * @return the template builder.
     */
    public static Builder builder(ItemLike item) {
        return new Builder(new ItemStack(item));
    }

    /**
     * Creates a template from a copy of the supplied stack.
     *
     * @param item the base stack.
     * @return the template.
     */
    public static ItemTemplate of(ItemStack item) {
        return new Builder(item).build();
    }

    /**
     * Builds a copy of the base stack with its configured count and limit.
     *
     * @return the base stack copy.
     */
    public ItemStack baseItem() {
        return itemBuilder().build();
    }

    /**
     * Returns the explicit stack limit or the non-default limit of the original stack, if present.
     */
    public @Nullable Integer maxStackSize() {
        if (this.maxStackSize != null) {
            return this.maxStackSize;
        }
        return this.baseItem.getMaxStackSize() == this.baseItem.getItem().getDefaultMaxStackSize()
            ? null
            : this.baseItem.get(DataComponents.MAX_STACK_SIZE);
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
        final ItemBuilder item = itemBuilder();
        if (this.name != null) {
            item.displayNameRich(preprocessor.apply(this.name), resolvers);
        }

        if (this.lore != null) {
            item.loreRich(this.lore.stream().map(preprocessor).toList(), resolvers);
        }

        return item.build();
    }

    private ItemBuilder itemBuilder() {
        final ItemBuilder item = ItemBuilder.fromItem(this.baseItem);
        if (this.requestedAmount != 0) {
            item.amount(this.requestedAmount);
        }

        if (this.maxStackSize != null) {
            item.maxStackSize(this.maxStackSize);
        }

        return item;
    }

    /**
     * Creates a builder initialized with this template's settings.
     *
     * @return the template builder.
     */
    public Builder toBuilder() {
        final Builder builder = new Builder(this.baseItem.copy())
            .maxStackSize(this.maxStackSize)
            .name(this.name)
            .lore(this.lore);

        builder.requestedAmount = this.requestedAmount;

        return builder;
    }

    /**
     * Configures the base stack and text overrides for an item template.
     */
    public static final class Builder {
        private ItemStack item;
        private int requestedAmount;
        private @Nullable Integer maxStackSize;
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
            this.requestedAmount = 0;
            return this;
        }

        /**
         * Sets the base stack count (1–99).
         *
         * @param amount the requested stack count.
         */
        public Builder amount(int amount) {
            Preconditions.checkArgument(amount > 0 && amount <= ItemBuilder.MAXIMUM_STACK_SIZE,
                "amount must be between 1 and %s", ItemBuilder.MAXIMUM_STACK_SIZE);
            this.requestedAmount = amount;
            return this;
        }

        /**
         * Sets an explicit stack limit (1–99), or {@code null} to use the base stack's limit.
         */
        public Builder maxStackSize(@Nullable Integer maxStackSize) {
            Preconditions.checkArgument(maxStackSize == null || (maxStackSize > 0 && maxStackSize <= ItemBuilder.MAXIMUM_STACK_SIZE),
                "max stack size must be between 1 and %s", ItemBuilder.MAXIMUM_STACK_SIZE);
            this.maxStackSize = maxStackSize;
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
            return new ItemTemplate(this);
        }
    }
}
