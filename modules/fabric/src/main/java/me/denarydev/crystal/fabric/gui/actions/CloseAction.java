/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.gui.actions;

import me.denarydev.crystal.fabric.gui.Menu;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.NullMarked;

/**
 * An action executed after a Crystal menu closes.
 */
@NullMarked
@FunctionalInterface
public interface CloseAction {
    /**
     * Handles a menu close on the server thread.
     *
     * @param menu   the menu that closed.
     * @param player the player who was viewing it.
     */
    void close(Menu menu, ServerPlayer player);
}
