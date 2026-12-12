/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.item;

import com.google.common.base.Preconditions;
import me.denarydev.crystal.fabric.utils.ComponentUtils;
import me.denarydev.crystal.fabric.utils.HeadUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ItemLike;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Builds Minecraft item stacks by configuring their data components.
 */
@NullMarked
public final class ItemBuilder {

    /** The largest stack size Minecraft supports. */
    public static final int MAXIMUM_STACK_SIZE = 99;

    private ItemStack itemStack;
    private int requestedAmount;
    private int requestedMaxStackSize;

    //region Builder factory methods

    /**
     * Creates a builder for an empty stack. Select an item with {@link #type(ItemLike)} before configuring it.
     *
     * @return the item builder.
     */
    public static ItemBuilder empty() {
        return new ItemBuilder(ItemStack.EMPTY);
    }

    /**
     * Creates a builder for a new stack of the given item type.
     *
     * @param item the item type.
     * @return the item builder.
     */
    public static ItemBuilder fromItem(ItemLike item) {
        return new ItemBuilder(new ItemStack(item));
    }

    /**
     * Creates a builder initialized with a copy of the given stack.
     *
     * @param item the stack to copy.
     * @return the item builder.
     */
    public static ItemBuilder fromItem(ItemStack item) {
        return new ItemBuilder(item.copy());
    }

    /**
     * Creates a builder for a player head with an unsigned texture.
     *
     * @param texture the Base64-encoded texture value or texture hash.
     * @return the item builder.
     */
    public static ItemBuilder playerHead(String texture) {
        return playerHead(texture, null);
    }

    /**
     * Creates a builder for a textured player head.
     *
     * @param texture   the Base64-encoded texture value or, for unsigned textures, the texture hash.
     * @param signature the texture signature, or {@code null} for an unsigned texture.
     * @return the item builder.
     */
    public static ItemBuilder playerHead(String texture, @Nullable String signature) {
        return new ItemBuilder(HeadUtils.createHead(texture, signature, 1));
    }

    //endregion

    private ItemBuilder(ItemStack itemStack) {
        this.itemStack = itemStack;
    }

    //region Type, display name, lore

    /**
     * Changes the item type, retaining the current count and component changes on a nonempty stack.
     *
     * @param type the new item type.
     */
    public ItemBuilder type(ItemLike type) {
        this.itemStack = this.itemStack.isEmpty() ? new ItemStack(type) : this.itemStack.transmuteCopy(type);

        return this;
    }

    /**
     * Applies an unsigned texture if the current item is a player head.
     *
     * @param texture the Base64-encoded texture value or texture hash.
     */
    public ItemBuilder texture(String texture) {
        return texture(texture, null);
    }

    /**
     * Applies a texture if the current item is a player head.
     *
     * @param texture   the Base64-encoded texture value or, for unsigned textures, the texture hash.
     * @param signature the texture signature, or {@code null} for an unsigned texture.
     */
    public ItemBuilder texture(String texture, @Nullable String signature) {
        if (this.itemStack.is(Items.PLAYER_HEAD)) {
            HeadUtils.setTexture(this.itemStack, texture, signature);
        }

        return this;
    }

    /**
     * Sets the count to apply at build time. The stack limit is raised to that count if needed
     * unless set explicitly via {@link #maxStackSize(int)}.
     *
     * @param amount the stack count (1–99).
     */
    public ItemBuilder amount(int amount) {
        Preconditions.checkArgument(amount > 0, "amount less than 1");
        Preconditions.checkArgument(amount <= MAXIMUM_STACK_SIZE, "amount greater than " + MAXIMUM_STACK_SIZE);

        this.requestedAmount = amount;

        return this;
    }

    /**
     * Sets an explicit stack limit to apply at build time.
     *
     * @param maxStackSize the stack limit (1–99).
     */
    public ItemBuilder maxStackSize(int maxStackSize) {
        Preconditions.checkArgument(maxStackSize > 0 && maxStackSize <= MAXIMUM_STACK_SIZE,
            "max stack size must be between 1 and %s", MAXIMUM_STACK_SIZE);

        this.requestedMaxStackSize = maxStackSize;

        return this;
    }

    /**
     * Sets the display name from a {@link Component}.
     * <p>
     * Passing {@code null} removes the display name.
     *
     * @param displayName the Minecraft component, or {@code null} to remove the custom name.
     */
    public ItemBuilder displayName(@Nullable Component displayName) {
        return component(DataComponents.CUSTOM_NAME, displayName);
    }

    /**
     * Sets the display name from a MiniMessage-formatted string with optional tag resolvers.
     * <p>
     * Passing {@code null} leaves the display name unchanged.
     *
     * @param displayName the MiniMessage string, or {@code null} to remove the custom name.
     * @param tags        additional tag resolvers.
     */
    public ItemBuilder displayNameRich(@Nullable String displayName, TagResolver... tags) {
        if (displayName != null) {
            return displayName(ComponentUtils.deserialize(displayName, tags));
        }

        return this;
    }

    /**
     * Sets the custom display name from literal text.
     *
     * @param displayName the plain text, or {@code null} to remove the custom name.
     */
    public ItemBuilder displayNamePlain(@Nullable String displayName) {
        if (displayName != null) {
            return displayName(Component.literal(displayName));
        }

        return this;
    }

    /**
     * Sets the lore from a list of {@link Component}s.
     * <p>
     * Passing {@code null} removes the lore.
     *
     * @param lore the Minecraft components, or {@code null} to remove the lore component.
     */
    public ItemBuilder lore(@Nullable List<Component> lore) {
        return component(DataComponents.LORE, lore == null ? null : new ItemLore(List.copyOf(lore)));
    }

    /**
     * Sets the lore from a list of MiniMessage-formatted strings with optional tag resolvers.
     * <p>
     * Passing {@code null} leaves the lore unchanged.
     *
     * @param lore the MiniMessage lines, or {@code null} to remove the lore component.
     * @param tags additional tag resolvers.
     */
    public ItemBuilder loreRich(@Nullable List<String> lore, TagResolver... tags) {
        if (lore != null) {
            return lore(lore.stream()
                .map(line -> ComponentUtils.deserialize(line, tags))
                .toList());
        }

        return this;
    }

    /**
     * Sets the lore from a list of plain (unformatted) strings.
     * <p>
     * Passing {@code null} leaves the lore unchanged.
     *
     * @param lore the plain text lines, or {@code null} to remove the lore component.
     */
    public ItemBuilder lorePlain(@Nullable List<String> lore) {
        if (lore != null) {
            return lore(lore.stream().map(Component::literal).collect(Collectors.toList()));
        }

        return this;
    }

    /**
     * Appends the given {@link Component}s to the end of the existing lore.
     *
     * @param lines the lore lines to append.
     * @see #appendLore(List)
     */
    public ItemBuilder appendLore(Component... lines) {
        return appendLore(Arrays.asList(lines));
    }

    /**
     * Appends MiniMessage-formatted lines with optional tag resolvers to the end of the existing lore.
     *
     * @param lines the MiniMessage lines to append.
     * @param tags  tag resolvers for placeholder substitution.
     * @see #appendLore(List)
     */
    public ItemBuilder appendLoreRich(List<String> lines, TagResolver... tags) {
        return appendLore(lines.stream()
            .map(line -> ComponentUtils.deserialize(line, tags))
            .toList());
    }

    /**
     * Appends plain (unformatted) lines to the end of the existing lore.
     *
     * @param lines the plain lines to append.
     * @see #appendLore(List)
     */
    public ItemBuilder appendLorePlain(List<String> lines) {
        return appendLore(lines.stream().map(Component::literal).toList());
    }

    /**
     * Appends the given {@link Component}s to the end of the existing lore.
     * <p>
     * If the item has no lore yet, the lines become the lore.
     * Unlike vanilla, lore lines are not italic unless the italic decoration is explicitly set.
     *
     * @param lines the lore lines to append.
     */
    public ItemBuilder appendLore(List<? extends Component> lines) {
        final List<Component> lore = new ArrayList<>(this.itemStack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());

        lore.addAll(lines);

        return lore(lore);
    }

    //endregion

    //region Tooltip, unbreakability, damage

    /**
     * Sets whether the given data component appears in the tooltip.
     *
     * @param type   the component type.
     * @param hidden whether to hide the component from the tooltip.
     */
    public ItemBuilder tooltipHidden(DataComponentType<?> type, boolean hidden) {
        return component(DataComponents.TOOLTIP_DISPLAY,
            this.itemStack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT).withHidden(type, hidden)
        );
    }

    /**
     * Makes the stack unbreakable.
     *
     */
    public ItemBuilder unbreakable() {
        return unbreakable(true);
    }

    /**
     * Sets whether the stack is unbreakable.
     *
     * @param unbreakable whether to make the stack unbreakable.
     */
    public ItemBuilder unbreakable(boolean unbreakable) {
        return component(DataComponents.UNBREAKABLE, unbreakable ? Unit.INSTANCE : null);
    }

    /**
     * Sets the damage value if the item is damageable.
     *
     * @param damage the damage value.
     */
    public ItemBuilder damage(int damage) {
        if (this.itemStack.isDamageableItem()) {
            this.itemStack.setDamageValue(damage);
        }

        return this;
    }

    /**
     * Overrides the stack's enchantment glint.
     *
     * @param glow whether to show the glint.
     */
    public ItemBuilder glow(boolean glow) {
        return component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, glow);
    }

    /**
     * Removes the glint override so Minecraft determines whether to show it.
     *
     */
    public ItemBuilder resetGlow() {
        return component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, null);
    }

    //endregion

    //region Item model and custom data

    /**
     * Sets the item model component.
     *
     * @param model the model identifier, or {@code null} to remove the component.
     */
    public ItemBuilder itemModel(@Nullable Identifier model) {
        return component(DataComponents.ITEM_MODEL, model);
    }

    /**
     * Restores the default model component for the current item type.
     *
     */
    public ItemBuilder resetItemModel() {
        return component(DataComponents.ITEM_MODEL, this.itemStack.getItem().components().get(DataComponents.ITEM_MODEL));
    }

    /**
     * Sets the custom model data component.
     *
     * @param data the custom model data, or {@code null} to remove it.
     */
    public ItemBuilder customModelData(@Nullable CustomModelData data) {
        return component(DataComponents.CUSTOM_MODEL_DATA, data);
    }

    /**
     * Replaces the float values used by resource pack models.
     *
     * @param floats the float values, or an empty list to clear them.
     * @return this builder.
     */
    public ItemBuilder customModelDataFloats(List<Float> floats) {
        final CustomModelData data = this.itemStack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
        return customModelData(new CustomModelData(List.copyOf(floats), data.flags(), data.strings(), data.colors()));
    }

    /**
     * Replaces the boolean flags used by resource pack models.
     *
     * @param flags the boolean flags, or an empty list to clear them.
     * @return this builder.
     */
    public ItemBuilder customModelDataFlags(List<Boolean> flags) {
        final CustomModelData data = this.itemStack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
        return customModelData(new CustomModelData(data.floats(), List.copyOf(flags), data.strings(), data.colors()));
    }

    /**
     * Replaces the strings used by resource pack models.
     *
     * @param strings the strings, or an empty list to clear them.
     * @return this builder.
     */
    public ItemBuilder customModelDataStrings(List<String> strings) {
        final CustomModelData data = this.itemStack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
        return customModelData(new CustomModelData(data.floats(), data.flags(), List.copyOf(strings), data.colors()));
    }

    /**
     * Replaces the RGB colors used by resource pack models.
     *
     * @param colors the colors as packed RGB integers such as {@code 0xFFCC00}, or an empty list to clear them.
     * @return this builder.
     */
    public ItemBuilder customModelDataColors(List<Integer> colors) {
        final CustomModelData data = this.itemStack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
        return customModelData(new CustomModelData(data.floats(), data.flags(), data.strings(), List.copyOf(colors)));
    }

    //endregion

    //region Enchantments

    /**
     * Sets an applied enchantment level.
     *
     * @param enchantment the enchantment to update.
     * @param level       the enchantment level.
     */
    public ItemBuilder enchantment(Holder<Enchantment> enchantment, int level) {
        return enchantment(DataComponents.ENCHANTMENTS, enchantment, level);
    }

    /**
     * Sets each given enchantment to level one and preserves the other enchantments on the stack.
     *
     * @param enchantments the enchantments to apply.
     * @return this builder.
     */
    @SafeVarargs
    public final ItemBuilder enchantments(Holder<Enchantment>... enchantments) {
        return enchantments(levelOneEnchantments(enchantments));
    }

    /**
     * Sets the levels of the given enchantments and preserves the other enchantments on the stack.
     *
     * @param enchantments the enchantments keyed to their levels.
     * @return this builder.
     */
    public ItemBuilder enchantments(Map<? extends Holder<Enchantment>, Integer> enchantments) {
        return enchantments(DataComponents.ENCHANTMENTS, enchantments);
    }

    //endregion

    //region Potion effects

    /**
     * Sets the base potion while retaining the other potion contents.
     *
     * @param potion the base potion.
     */
    public ItemBuilder potionType(Holder<Potion> potion) {
        return component(DataComponents.POTION_CONTENTS,
            this.itemStack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).withPotion(potion)
        );
    }

    /**
     * Adds a copy of a custom effect to the potion contents.
     *
     * @param effect the effect to add.
     */
    public ItemBuilder potionEffect(MobEffectInstance effect) {
        return component(DataComponents.POTION_CONTENTS,
            this.itemStack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).withEffectAdded(new MobEffectInstance(effect))
        );
    }

    /**
     * Removes all custom potion effects of the given type.
     * The base potion, custom color, and custom name are preserved.
     *
     * @param type the custom effect type to remove.
     * @return this builder.
     */
    public ItemBuilder removePotionEffect(Holder<MobEffect> type) {
        final PotionContents contents = this.itemStack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) {
            return this;
        }

        final List<MobEffectInstance> effects = contents.customEffects();
        final List<MobEffectInstance> remaining = effects.stream()
            .filter(effect -> !effect.getEffect().is(type))
            .toList();

        return remaining.size() == effects.size() ? this : replacePotionEffects(contents, remaining);
    }

    /**
     * Clears all custom potion effects while preserving the base potion, custom color, and custom name.
     *
     * @return this builder.
     */
    public ItemBuilder clearPotionEffects() {
        final PotionContents contents = this.itemStack.get(DataComponents.POTION_CONTENTS);
        if (contents == null || contents.customEffects().isEmpty()) {
            return this;
        }

        return replacePotionEffects(contents, List.of());
    }

    //endregion

    //region Stored enchantments (enchanted books)

    /**
     * Sets a stored enchantment level using the component used by enchanted books.
     *
     * @param enchantment the enchantment to update.
     * @param level       the enchantment level.
     */
    public ItemBuilder storedEnchantment(Holder<Enchantment> enchantment, int level) {
        return enchantment(DataComponents.STORED_ENCHANTMENTS, enchantment, level);
    }

    /**
     * Stores each given enchantment at level one and preserves the other stored enchantments.
     * Uses the stored enchantments component used by enchanted books.
     *
     * @param enchantments the enchantments to store.
     * @return this builder.
     */
    @SafeVarargs
    public final ItemBuilder storedEnchantments(Holder<Enchantment>... enchantments) {
        return storedEnchantments(levelOneEnchantments(enchantments));
    }

    /**
     * Sets the levels of the given stored enchantments and preserves the other stored enchantments.
     * Uses the stored enchantments component used by enchanted books.
     *
     * @param enchantments the enchantments keyed to their levels.
     * @return this builder.
     */
    public ItemBuilder storedEnchantments(Map<? extends Holder<Enchantment>, Integer> enchantments) {
        return enchantments(DataComponents.STORED_ENCHANTMENTS, enchantments);
    }

    //endregion

    /**
     * Sets the custom data component from a copy of the supplied NBT compound.
     *
     * @param data the custom NBT data.
     */
    public ItemBuilder customData(CompoundTag data) {
        return component(DataComponents.CUSTOM_DATA, CustomData.of(data.copy()));
    }

    /**
     * Sets or removes a data component on a nonempty stack.
     *
     * @param <T>   the component value type.
     * @param type  the component type.
     * @param value the value to set, or {@code null} to remove the component.
     */
    public <T> ItemBuilder component(DataComponentType<T> type, @Nullable T value) {
        if (!this.itemStack.isEmpty()) {
            if (value == null) {
                this.itemStack.remove(type);
            } else {
                this.itemStack.set(type, value);
            }
        }

        return this;
    }

    /**
     * Returns a copy of the configured stack.
     *
     * @return the constructed stack.
     * @throws IllegalStateException if the explicit limit is smaller than the count,
     *                               or exceeds 1 for a single item with durability.
     */
    public ItemStack build() {
        final ItemStack stack = this.itemStack.copy();
        if (stack.isEmpty() || (this.requestedAmount == 0 && this.requestedMaxStackSize == 0)) {
            return stack;
        }

        final int amount = this.requestedAmount == 0 ? stack.getCount() : this.requestedAmount;
        final boolean hasDurability = stack.has(DataComponents.MAX_DAMAGE);

        if (this.requestedMaxStackSize != 0) {
            Preconditions.checkState(amount <= this.requestedMaxStackSize,
                "amount %s exceeds explicit stack limit %s", amount, this.requestedMaxStackSize
            );
            Preconditions.checkState(this.requestedMaxStackSize == 1 || amount > 1 || !hasDurability,
                "a single item with durability cannot have a stack limit greater than 1"
            );

            stack.set(DataComponents.MAX_STACK_SIZE, this.requestedMaxStackSize);
        } else if (amount > stack.getMaxStackSize()) {
            stack.set(DataComponents.MAX_STACK_SIZE, amount);
        }

        if (amount > 1 && hasDurability) {
            stack.remove(DataComponents.MAX_DAMAGE);
            stack.remove(DataComponents.DAMAGE);
        }

        stack.setCount(amount);

        return stack;
    }

    /**
     * Creates another builder initialized with a copy of the current stack.
     *
     * @return the new item builder.
     */
    public ItemBuilder duplicate() {
        final ItemBuilder copy = fromItem(this.itemStack);
        copy.requestedAmount = this.requestedAmount;
        copy.requestedMaxStackSize = this.requestedMaxStackSize;

        return copy;
    }

    //region Internal methods

    private ItemBuilder enchantment(DataComponentType<ItemEnchantments> type, Holder<Enchantment> enchantment, int level) {
        final ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(this.itemStack.getOrDefault(type, ItemEnchantments.EMPTY));
        enchantments.set(enchantment, level);

        return component(type, enchantments.toImmutable());
    }

    private ItemBuilder enchantments(DataComponentType<ItemEnchantments> type, Map<? extends Holder<Enchantment>, Integer> enchantments) {
        if (enchantments.isEmpty()) {
            return this;
        }

        final ItemEnchantments.Mutable itemEnchantments = new ItemEnchantments.Mutable(
            this.itemStack.getOrDefault(type, ItemEnchantments.EMPTY)
        );

        enchantments.forEach(itemEnchantments::set);

        return component(type, itemEnchantments.toImmutable());
    }

    @SafeVarargs
    private static Map<Holder<Enchantment>, Integer> levelOneEnchantments(Holder<Enchantment>... enchantments) {
        final Map<Holder<Enchantment>, Integer> levels = new HashMap<>();
        for (Holder<Enchantment> enchantment : enchantments) {
            levels.putIfAbsent(enchantment, 1);
        }

        return levels;
    }

    private ItemBuilder replacePotionEffects(PotionContents contents, List<MobEffectInstance> effects) {
        return component(DataComponents.POTION_CONTENTS,
            new PotionContents(contents.potion(), contents.customColor(), effects, contents.customName())
        );
    }

    //endregion
}
