/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric;

import me.denarydev.crystal.Crystal;
import me.denarydev.crystal.Platform;
import me.denarydev.crystal.fabric.scheduler.FabricScheduler;
import me.denarydev.crystal.scheduler.Scheduler;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.ApiStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.jspecify.annotations.NullMarked;

import java.nio.file.Path;

@NullMarked
@ApiStatus.Internal
public final class CrystalFabric extends Crystal {
    public static final Logger LOGGER = LoggerFactory.getLogger("Crystal");

    private final Path dataFolder = FabricLoader.getInstance().getConfigDir().resolve("crystal");
    private final FabricScheduler scheduler;

    CrystalFabric(MinecraftServer server) {
        super(Platform.FABRIC);
        this.scheduler = new FabricScheduler(server);

        setInstance(this);
    }

    @Override
    public Logger logger() {
        return LOGGER;
    }

    @Override
    public Path dataFolder() {
        return this.dataFolder;
    }

    @Override
    public Scheduler scheduler() {
        return this.scheduler;
    }
}
