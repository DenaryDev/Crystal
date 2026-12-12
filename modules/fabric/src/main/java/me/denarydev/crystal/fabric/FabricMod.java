/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric;

import me.denarydev.crystal.Crystal;
import me.denarydev.crystal.fabric.input.ChatPrompt;
import me.denarydev.crystal.fabric.skin.FabricSkinProvider;
import me.denarydev.crystal.skin.SkinProvider;
import me.denarydev.crystal.skin.provider.SkinsRestorerSkinProvider;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.players.UserNameToIdResolver;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/**
 * Registers Crystal services and chat prompt listeners on a dedicated Fabric server.
 */
@NullMarked
@ApiStatus.Internal
public final class FabricMod implements DedicatedServerModInitializer {
    private @Nullable CrystalFabric crystal;

    @Override
    public void onInitializeServer() {
        ChatPrompt.registerEvents();

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            final CrystalFabric instance = new CrystalFabric(server);
            this.crystal = instance;
            instance.enable();
        });

        ServerLifecycleEvents.SERVER_STARTED.register(this::registerSkinProvider);

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (this.crystal != null) {
                this.crystal.disable();
                this.crystal = null;
            }
        });
    }

    private void registerSkinProvider(MinecraftServer server) {
        if (FabricLoader.getInstance().isModLoaded("skinsrestorer")) {
            final PlayerList players = server.getPlayerList();
            final UserNameToIdResolver profiles = server.services().nameToIdCache();

            try {
                SkinProvider.use(new SkinsRestorerSkinProvider(
                    name -> Optional.ofNullable(players.getPlayerByName(name))
                        .map(ServerPlayer::getUUID)
                        .or(() -> profiles.get(name).map(NameAndId::id)),
                    uuid -> Optional.ofNullable(players.getPlayer(uuid))
                        .map(player -> player.getGameProfile().name())
                        .or(() -> profiles.get(uuid).map(NameAndId::name)),
                    server.usesAuthentication(),
                    ServerPlayer.class,
                    uuid -> Optional.ofNullable(players.getPlayer(uuid))
                ));

                return;
            } catch (IllegalStateException exception) {
                Crystal.instance().logger().warn("SkinsRestorer API is unavailable. Using the native skin provider.", exception);
            }
        }

        SkinProvider.use(new FabricSkinProvider(server));
    }
}
