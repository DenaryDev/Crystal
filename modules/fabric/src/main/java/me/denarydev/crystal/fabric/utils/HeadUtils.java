/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.utils;

import com.google.common.collect.ImmutableMultimap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import me.denarydev.crystal.fabric.item.ItemBuilder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collection;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Creates and textures Minecraft player heads.
 */
@NullMarked
public final class HeadUtils {
    private static final Pattern TEXTURE_HASH = Pattern.compile("[0-9a-fA-F]+");
    private static final Pattern TEXTURE_URL = Pattern.compile("https?://textures\\.minecraft\\.net/texture/([0-9a-fA-F]+)");

    private HeadUtils() {
    }

    /**
     * Creates a single player head with an unsigned texture.
     *
     * @param texture the Base64-encoded texture value or texture hash.
     * @return the textured player head.
     */
    public static ItemStack createHead(String texture) {
        return createHead(texture, null, 1);
    }

    /**
     * Creates a stack of player heads with an unsigned texture.
     * @param texture the Base64-encoded texture value or texture hash.
     * @param amount the stack count, clamped to 1–99.
     * @return the textured player heads.
     */
    public static ItemStack createHead(String texture, int amount) {
        return createHead(texture, null, amount);
    }

    /**
     * Creates a stack of player heads with the given texture.
     *
     * @param texture   the Base64-encoded texture value or, for unsigned textures, the texture hash.
     * @param signature the texture signature, or {@code null} for an unsigned texture.
     * @param amount    the stack count, clamped to 1–99.
     * @return the textured player heads.
     */
    public static ItemStack createHead(String texture, @Nullable String signature, int amount) {
        return ItemBuilder.fromItem(Items.PLAYER_HEAD)
            .amount(Math.clamp(amount, 1, ItemBuilder.MAXIMUM_STACK_SIZE))
            .texture(texture, signature)
            .build();
    }

    /**
     * Replaces the profile component on the supplied stack with one containing the given texture.
     *
     * @param head      the player head to update.
     * @param texture   the Base64-encoded texture value or, for unsigned textures, the texture hash.
     * @param signature the texture signature, or {@code null} for an unsigned texture.
     */
    public static void setTexture(ItemStack head, String texture, @Nullable String signature) {
        final String value = signature == null && TEXTURE_HASH.matcher(texture).matches()
            ? encodeTextureHash(texture)
            : texture;
        final PropertyMap properties = new PropertyMap(
            ImmutableMultimap.of("textures", new Property("textures", value, signature))
        );

        head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(new GameProfile(UUID.randomUUID(), "", properties)));
    }

    /**
     * Extracts the hash from an unsigned profile containing only a Minecraft skin URL.
     *
     * @param profile the player head profile.
     * @return the texture hash, or {@code null} if saving only the hash would discard profile data.
     */
    public static @Nullable String extractTextureHash(ResolvableProfile profile) {
        final GameProfile partial = profile.partialProfile();
        final Collection<Property> textures = partial.properties().get("textures");
        if (!(profile instanceof ResolvableProfile.Static) || !partial.name().isEmpty()
            || partial.properties().size() != 1 || textures.isEmpty()
            || !profile.skinPatch().equals(PlayerSkin.Patch.EMPTY)) {
            return null;
        }

        final Property texture = textures.iterator().next();
        if (texture.signature() != null) {
            return null;
        }

        final JsonElement payload;
        try {
            final byte[] decoded = Base64.getDecoder().decode(texture.value());
            payload = JsonParser.parseString(new String(decoded, StandardCharsets.UTF_8));
        } catch (IllegalArgumentException | JsonParseException exception) {
            return null;
        }

        if (payload instanceof JsonObject root && root.size() == 1
            && root.get("textures") instanceof JsonObject skins && skins.size() == 1
            && skins.get("SKIN") instanceof JsonObject skin && skin.size() == 1
            && skin.get("url") instanceof JsonPrimitive url && url.isString()) {
            final Matcher matcher = TEXTURE_URL.matcher(url.getAsString());
            return matcher.matches() ? matcher.group(1) : null;
        }

        return null;
    }

    private static String encodeTextureHash(String hash) {
        final String json = "{\"textures\":{\"SKIN\":{\"url\":\"https://textures.minecraft.net/texture/" + hash + "\"}}}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
