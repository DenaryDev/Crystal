/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.scheduler;

import me.denarydev.crystal.scheduler.Scheduler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Util;
import org.jspecify.annotations.NullMarked;

import java.util.concurrent.Executor;

/**
 * Supplies executors for background work and work on the Minecraft server thread.
 */
@NullMarked
public final class FabricScheduler implements Scheduler {
    private final MinecraftServer server;

    /**
     * Creates a scheduler for the given server.
     *
     * @param server the Minecraft server.
     */
    public FabricScheduler(MinecraftServer server) {
        this.server = server;
    }

    /**
     * Returns Minecraft's shared background I/O executor.
     *
     * @return the background executor.
     */
    @Override
    public Executor async() {
        return Util.ioPool();
    }

    /**
     * Returns the executor that runs work on the server thread.
     *
     * @return the server executor.
     */
    @Override
    public Executor sync() {
        return server;
    }
}
