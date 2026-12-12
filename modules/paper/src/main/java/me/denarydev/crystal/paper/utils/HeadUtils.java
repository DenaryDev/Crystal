/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.paper.utils;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import me.denarydev.crystal.paper.item.ItemBuilder;
import me.denarydev.crystal.utils.LRUCache;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utilities for creating and configuring player head items.
 */
@NullMarked
public final class HeadUtils {
    private static final Pattern TEXTURE_HASH = Pattern.compile("[0-9a-fA-F]+");
    private static final Pattern SIMPLE_SKIN = Pattern.compile("""
        \\s* \\{ \\s* "textures" \\s* : \\s* \\{
        \\s* "SKIN" \\s* : \\s* \\{
        \\s* "url" \\s* : \\s* "https?://textures\\.minecraft\\.net/texture/([0-9a-fA-F]+)"
        \\s* } \\s* } \\s* } \\s*
        """, Pattern.COMMENTS);

    private static final LRUCache<String, ProfileProperty> PROPERTY_CACHE = new LRUCache<>(512);

    private HeadUtils() {
    }

    /**
     * Creates a player head item with the given texture.
     *
     * @param texture the Base64-encoded texture value or texture hash.
     * @return an {@link ItemStack} with the texture applied.
     */
    public static ItemStack createHead(final String texture) {
        return createHead(texture, null, 1);
    }

    /**
     * Creates a player head item stack with the given texture and quantity.
     *
     * @param texture the Base64-encoded texture value or texture hash.
     * @param amount  the stack size (clamped to 1–99).
     * @return an {@link ItemStack} with the texture applied.
     */
    public static ItemStack createHead(final String texture, final int amount) {
        return createHead(texture, null, amount);
    }

    /**
     * Creates a player head item with the given texture and signature.
     *
     * @param texture   the Base64-encoded texture value.
     * @param signature the Mojang signature for the texture, or {@code null} if unavailable.
     * @return an {@link ItemStack} with the texture applied.
     */
    public static ItemStack createHead(final String texture, final String signature) {
        return createHead(texture, signature, 1);
    }

    /**
     * Creates a player head item stack with the given texture, signature, and quantity.
     *
     * @param texture   the Base64-encoded texture value.
     * @param signature the Mojang signature for the texture, or {@code null} if unavailable.
     * @param amount    the stack size (clamped to 1–99).
     * @return an {@link ItemStack} with the texture applied.
     */
    public static ItemStack createHead(final String texture, @Nullable final String signature, final int amount) {
        return ItemBuilder.fromMaterial(Material.PLAYER_HEAD)
            .amount(Math.clamp(amount, 1, ItemBuilder.MAXIMUM_STACK_SIZE))
            .editMeta(meta -> setTexture((SkullMeta) meta, texture, signature))
            .build();
    }

    /**
     * Applies the given texture to a skull's metadata.
     *
     * @param meta    the skull metadata to modify.
     * @param texture the Base64-encoded texture value or texture hash.
     */
    public static void setTexture(final SkullMeta meta, final String texture) {
        setTexture(meta, texture, null);
    }

    /**
     * Applies the given texture and optional signature to a skull's metadata.
     *
     * @param meta      the skull metadata to modify.
     * @param texture   the Base64-encoded texture value or texture hash.
     * @param signature the Mojang signature for the texture, or {@code null} if unavailable.
     */
    public static void setTexture(final SkullMeta meta, final String texture, @Nullable final String signature) {
        final UUID profileId = UUID.nameUUIDFromBytes(texture.getBytes(StandardCharsets.UTF_8));
        final PlayerProfile profile = Bukkit.createProfile(profileId, null);

        if (signature != null || !TEXTURE_HASH.matcher(texture).matches()) {
            profile.setProperty(new ProfileProperty("textures", texture, signature));
        } else {
            profile.setProperty(PROPERTY_CACHE.computeIfAbsent(texture, HeadUtils::encodeTextureHash));
        }

        meta.setPlayerProfile(profile);
    }

    /**
     * Extracts the hash from a Base64 texture value containing only a Minecraft skin URL.
     *
     * @param texture the Base64-encoded texture property.
     * @return the texture hash, or {@code null} if saving only the hash would discard texture data.
     */
    public static @Nullable String extractTextureHash(String texture) {
        final byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(texture);
        } catch (IllegalArgumentException exception) {
            return null;
        }

        final Matcher matcher = SIMPLE_SKIN.matcher(new String(decoded, StandardCharsets.UTF_8));
        return matcher.matches() ? matcher.group(1) : null;
    }

    private static ProfileProperty encodeTextureHash(final String hash) {
        final String json = "{\"textures\":{\"SKIN\":{\"url\":\"https://textures.minecraft.net/texture/" + hash + "\"}}}";
        return new ProfileProperty("textures", Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8)));
    }
}
