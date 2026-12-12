/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.velocity.skin;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.util.GameProfile;
import me.denarydev.crystal.skin.SkinProperty;
import me.denarydev.crystal.skin.SkinProvider;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApiStatus.Internal
public final class VelocitySkinProvider extends SkinProvider {

    private final ProxyServer proxy;

    public VelocitySkinProvider(ProxyServer proxy) {
        this.proxy = proxy;
    }

    @Override
    public Optional<SkinProperty> playerSkin(@NonNull UUID uuid) {
        final Optional<Player> opt = this.proxy.getPlayer(uuid);
        if (opt.isEmpty()) return Optional.empty();

        return playerSkin(opt.get());
    }

    @Override
    public Optional<SkinProperty> playerSkin(@NonNull String name) {
        final Optional<Player> opt = this.proxy.getPlayer(name);
        if (opt.isEmpty()) return Optional.empty();

        return playerSkin(opt.get());
    }

    private Optional<SkinProperty> playerSkin(@NonNull Player player) {
        final List<GameProfile.Property> properties = player.getGameProfile().getProperties();
        for (GameProfile.Property property : properties) {
            if (property.getName().equals("textures")) {
                final String value = property.getValue();
                final String signature = property.getSignature();

                return Optional.of(new SkinProperty(value, signature));
            }
        }

        return Optional.empty();
    }
}
