/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.skin;

import me.denarydev.crystal.skin.SkinProperty;
import me.denarydev.crystal.skin.SkinProvider;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;

import java.util.Optional;
import java.util.UUID;

/**
 * Reads skin textures from the game profiles of online players.
 */
@NullMarked
@ApiStatus.Internal
public final class FabricSkinProvider extends SkinProvider {
    private final MinecraftServer server;

    public FabricSkinProvider(MinecraftServer server) {
        this.server = server;
    }

    @Override
    public Optional<SkinProperty> playerSkin(UUID uuid) {
        return Optional.ofNullable(server.getPlayerList().getPlayer(uuid)).flatMap(FabricSkinProvider::readSkin);
    }

    @Override
    public Optional<SkinProperty> playerSkin(String name) {
        return Optional.ofNullable(server.getPlayerList().getPlayerByName(name)).flatMap(FabricSkinProvider::readSkin);
    }

    private static Optional<SkinProperty> readSkin(ServerPlayer player) {
        return player.getGameProfile().properties().get("textures").stream()
            .findFirst()
            .map(property -> new SkinProperty(property.value(), property.signature()));
    }
}
