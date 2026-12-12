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
import com.mojang.serialization.JsonOps;
import io.sapphiremc.lib.configurate.BasicConfigurationNode;
import io.sapphiremc.lib.configurate.ConfigurationNode;
import io.sapphiremc.lib.configurate.serialize.SerializationException;
import io.sapphiremc.lib.configurate.serialize.TypeSerializer;
import me.denarydev.crystal.Crystal;
import me.denarydev.crystal.fabric.CrystalFabric;
import me.denarydev.crystal.fabric.item.ItemBuilder;
import me.denarydev.crystal.fabric.item.ItemTemplate;
import me.denarydev.crystal.fabric.utils.HeadUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Reads and writes item templates with MiniMessage text and a native Minecraft component patch.
 * Template fields such as {@code name}, {@code lore}, and {@code tooltip-display} override the corresponding
 * entries in {@code components}. MiniMessage placeholders are resolved when the template is built.
 *
 * @see
 * <a href="https://feedback.minecraft.net/hc/en-us/articles/35298208390797-Minecraft-Java-Edition-1-21-5-Spring-to-Life#:~:text=tooltip_display">Minecraft tooltip display format</a>
 */
@NullMarked
public final class ItemTemplateSerializer implements TypeSerializer<ItemTemplate> {

    private static final String CUSTOM_NAME = "minecraft:custom_name";
    private static final String LORE = "minecraft:lore";
    private static final String PROFILE = "minecraft:profile";
    private static final String UNBREAKABLE = "minecraft:unbreakable";
    private static final String CUSTOM_MODEL_DATA = "minecraft:custom_model_data";
    private static final String MAX_STACK_SIZE = "minecraft:max_stack_size";

    private static final List<ItemField> FIELDS = List.of(
        new ItemField("damage", "minecraft:damage"),
        new ItemField("enchants", "minecraft:enchantments"),
        new ItemField("glow", "minecraft:enchantment_glint_override"),
        new ItemField("item-model", "minecraft:item_model"),
        new ItemField("custom-model-data", CUSTOM_MODEL_DATA),
        new ItemField("tooltip-display", "minecraft:tooltip_display")
    );

    private final CodecSerializer<ItemStack> stacks;
    private final CodecSerializer<ResolvableProfile> profiles;
    private final ComponentSerializer text;

    /**
     * Creates a serializer using the built-in Minecraft registries.
     */
    public ItemTemplateSerializer() {
        this(() -> JsonOps.INSTANCE, new ComponentSerializer(() -> JsonOps.INSTANCE));
    }

    /**
     * Creates a serializer using the supplied Minecraft codec context and text serializer.
     *
     * @param ops  supplies the JSON operations used by native codecs.
     * @param text the serializer used for item names and lore.
     */
    public ItemTemplateSerializer(Supplier<DynamicOps<JsonElement>> ops, ComponentSerializer text) {
        this.stacks = new CodecSerializer<>(ItemStack.OPTIONAL_CODEC, ops);
        this.profiles = new CodecSerializer<>(ResolvableProfile.CODEC, ops);
        this.text = text;
    }

    @Override
    public ItemTemplate deserialize(Type type, ConfigurationNode node) throws SerializationException {
        final ConfigurationNode material = field(node, "item", "material");
        if (!(material.rawScalar() instanceof String id)) {
            throw new SerializationException(material, type, "Item template requires an item identifier");
        }

        final ConfigurationNode count = field(node, "count", "amount");
        final ConfigurationNode limit = node.node("max-stack-size");
        final Integer maxStackSize = limit.get(Integer.class);
        if (!limit.virtual() && (maxStackSize == null || maxStackSize < 1 || maxStackSize > ItemBuilder.MAXIMUM_STACK_SIZE
            || (limit.rawScalar() instanceof Number number && number.doubleValue() != maxStackSize))) {
            throw new SerializationException(limit, Integer.class, "Stack limit must be between 1 and " + ItemBuilder.MAXIMUM_STACK_SIZE);
        }

        final ConfigurationNode encoded = BasicConfigurationNode.root(node.options());
        encoded.node("id").raw(id);
        if (!count.virtual()) {
            encoded.node("count").from(count);
        }

        final ConfigurationNode configuredComponents = node.node("components");
        if (!configuredComponents.virtual() && !configuredComponents.isMap()) {
            throw new SerializationException(configuredComponents, type, "Expected a map of Minecraft data components");
        }

        final ConfigurationNode patch = encoded.node("components");
        if (!configuredComponents.virtual()) {
            patch.from(configuredComponents);
        }

        final ConfigurationNode name = node.node("name");
        final ConfigurationNode lore = node.node("lore");
        suppressConflict(name, patch, CUSTOM_NAME);
        suppressConflict(lore, patch, LORE);
        suppressConflict(limit, patch, MAX_STACK_SIZE);
        readFields(node, patch);

        if (id.equals("minecraft:air") || id.equals("air")) {
            if (!patch.childrenMap().isEmpty() || !name.virtual() || !lore.virtual() || count.getInt(1) != 1 || maxStackSize != null) {
                throw new SerializationException(node, type, "An empty item cannot have a count, stack limit, or components");
            }

            return ItemTemplate.of(ItemStack.EMPTY);
        }

        final ItemStack stack;
        try {
            stack = stacks.deserialize(ItemStack.class, encoded);
        } catch (SerializationException exception) {
            throw new SerializationException(node, type, "Invalid item or Minecraft data components", exception);
        }

        if (maxStackSize != null) {
            if (maxStackSize < stack.getCount()) {
                throw new SerializationException(limit, Integer.class, "Stack limit cannot be smaller than count " + stack.getCount());
            }

            if (maxStackSize > 1) {
                stack.remove(DataComponents.MAX_DAMAGE);
                stack.remove(DataComponents.DAMAGE);
            }
        }

        return ItemTemplate.of(stack).toBuilder()
            .amount(stack.getCount())
            .maxStackSize(maxStackSize)
            .name(name.virtual() ? null : name.get(String.class))
            .lore(lore.virtual() ? null : lore.getList(String.class))
            .build();
    }

    private void readFields(ConfigurationNode node, ConfigurationNode patch) throws SerializationException {
        for (ItemField field : FIELDS) {
            final ConfigurationNode input = node.node(field.name());
            if (!input.virtual()) {
                suppressConflict(input, patch, field.component());
                final ConfigurationNode target = patch.node(field.component());
                if (field.component().equals(CUSTOM_MODEL_DATA)) {
                    readCustomModelData(input, target);
                } else {
                    target.from(input);
                }
            }
        }

        final ConfigurationNode unbreakable = node.node("unbreakable");
        if (!unbreakable.virtual()) {
            suppressConflict(unbreakable, patch, UNBREAKABLE);
            final Boolean enabled = unbreakable.get(Boolean.class);
            if (enabled == null) {
                throw new SerializationException(unbreakable, Boolean.class, "Expected true or false");
            }

            patch.node(enabled ? UNBREAKABLE : "!" + UNBREAKABLE).raw(Map.of());
        }

        final ConfigurationNode texture = node.node("texture");
        if (!texture.virtual()) {
            suppressConflict(texture, patch, PROFILE);
            if (texture.rawScalar() instanceof String value) {
                profiles.serialize(ResolvableProfile.class, HeadUtils.createHead(value).get(DataComponents.PROFILE), patch.node(PROFILE));
            } else if (texture.isMap()) {
                patch.node(PROFILE).from(texture);
            } else {
                throw new SerializationException(texture, ResolvableProfile.class, "Expected a texture string or a profile map");
            }
        }
    }

    private static void readCustomModelData(ConfigurationNode source, ConfigurationNode target) throws SerializationException {
        if (source.rawScalar() instanceof Number value) {
            target.node("floats").raw(List.of(value.floatValue()));
            return;
        }

        target.from(source);
        final ConfigurationNode colors = target.node("colors");
        for (ConfigurationNode color : colors.childrenList()) {
            if (color.rawScalar() instanceof String hex && hex.startsWith("#")) {
                try {
                    color.raw(Integer.parseInt(hex.substring(1), 16));
                } catch (NumberFormatException exception) {
                    throw new SerializationException(source.node("colors"), Integer.class, "Invalid RGB color: " + hex, exception);
                }
            }
        }
    }

    @Override
    public void serialize(Type type, @Nullable ItemTemplate template, ConfigurationNode node) throws SerializationException {
        if (template == null) {
            node.raw(null);
            return;
        }

        final ItemStack stack = template.baseItem();
        final ConfigurationNode encoded = BasicConfigurationNode.root(node.options());
        stacks.serialize(ItemStack.class, stack, encoded);

        final ConfigurationNode output = BasicConfigurationNode.root(node.options());
        output.node("item").raw(stack.isEmpty() ? "minecraft:air" : encoded.node("id").raw());
        if (!encoded.node("count").virtual()) {
            output.node("count").from(encoded.node("count"));
        }

        final ConfigurationNode patch = encoded.node("components");

        final Integer maxStackSize = stack.get(DataComponents.MAX_STACK_SIZE);
        if (!stack.isEmpty() && maxStackSize != null
            && (maxStackSize != stack.getItem().getDefaultMaxStackSize() || maxStackSize.equals(template.maxStackSize()))) {
            output.node("max-stack-size").raw(maxStackSize);
            patch.removeChild(MAX_STACK_SIZE);
            if (maxStackSize > 1) {
                patch.removeChild("!minecraft:max_damage");
                patch.removeChild("!minecraft:damage");
            }
        }

        writeText(template, stack, output, patch);
        writeFields(stack, output, patch);
        if (!patch.childrenMap().isEmpty()) {
            output.node("components").from(patch);
        }

        node.raw(output.raw());
    }

    private void writeText(ItemTemplate template, ItemStack stack, ConfigurationNode output, ConfigurationNode patch) {
        String name = template.name();
        if (name == null && patch.hasChild(CUSTOM_NAME)) {
            final Component customName = stack.get(DataComponents.CUSTOM_NAME);
            if (customName != null) {
                name = text.losslessMiniMessage(customName);
            }
        }

        if (name != null) {
            output.node("name").raw(name);
            patch.removeChild(CUSTOM_NAME);
            patch.removeChild("!" + CUSTOM_NAME);
        }

        List<String> lore = template.lore();
        if (lore == null && patch.hasChild(LORE)) {
            final ItemLore stackLore = stack.get(DataComponents.LORE);
            if (stackLore != null) {
                lore = miniMessageLore(stackLore);
            }
        }

        if (lore != null) {
            output.node("lore").raw(lore);
            patch.removeChild(LORE);
            patch.removeChild("!" + LORE);
        }
    }

    private @Nullable List<String> miniMessageLore(ItemLore lore) {
        final List<String> lines = new ArrayList<>(lore.lines().size());
        for (Component line : lore.lines()) {
            final String message = text.losslessMiniMessage(line);
            if (message == null) {
                return null;
            }

            lines.add(message);
        }

        return lines;
    }

    private static void writeFields(ItemStack stack, ConfigurationNode output, ConfigurationNode patch) {
        for (ItemField field : FIELDS) {
            if (patch.hasChild(field.component())) {
                output.node(field.name()).from(patch.node(field.component()));
                patch.removeChild(field.component());
            }
        }

        if (patch.removeChild(UNBREAKABLE)) {
            output.node("unbreakable").raw(true);
        } else if (patch.removeChild("!" + UNBREAKABLE)) {
            output.node("unbreakable").raw(false);
        }

        final ResolvableProfile profile = stack.get(DataComponents.PROFILE);
        if (patch.hasChild(PROFILE) && profile != null && profile.partialProfile().properties().containsKey("textures")) {
            final String hash = HeadUtils.extractTextureHash(profile);
            if (hash == null) {
                output.node("texture").from(patch.node(PROFILE));
            } else {
                output.node("texture").raw(hash);
            }
            patch.removeChild(PROFILE);
        }
    }

    ItemStack buildStack(ItemTemplate template, ConfigurationNode node) throws SerializationException {
        final ItemBuilder item = ItemBuilder.fromItem(template.baseItem());
        final String name = template.name();
        if (name != null) {
            item.displayName(text.deserialize(Component.class, node.node("name")));
        }

        final List<String> lore = template.lore();
        if (lore != null) {
            final List<Component> lines = new ArrayList<>(lore.size());
            for (ConfigurationNode line : node.node("lore").childrenList()) {
                lines.add(text.deserialize(Component.class, line));
            }

            item.lore(lines);
        }

        return item.build();
    }

    private static ConfigurationNode field(ConfigurationNode node, String preferred, String alias) {
        return node.hasChild(preferred) ? node.node(preferred) : node.node(alias);
    }

    private static void suppressConflict(ConfigurationNode field, ConfigurationNode patch, String component) {
        if (field.virtual()) {
            return;
        }

        final String unqualified = component.substring("minecraft:".length());
        for (String key : List.of(component, unqualified, "!" + component, "!" + unqualified)) {
            if (patch.removeChild(key)) {
                final Crystal crystal = Crystal.instance();
                final Logger logger = crystal == null ? CrystalFabric.LOGGER : crystal.logger();
                logger.warn("Ignoring components.{} because item field {} takes precedence", key, field.path());
            }
        }
    }

    private record ItemField(String name, String component) {
    }
}
