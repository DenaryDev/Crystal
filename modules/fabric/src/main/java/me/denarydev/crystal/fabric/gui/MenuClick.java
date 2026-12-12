/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.gui;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import org.jspecify.annotations.NullMarked;

/**
 * Describes a click handled by a Crystal menu.
 *
 * @param menu   the menu that received the click.
 * @param player the player who clicked.
 * @param slot   the zero-based slot index.
 * @param button the raw button code supplied by Minecraft.
 * @param input  the Minecraft inventory input type.
 */
@NullMarked
public record MenuClick(Menu menu, ServerPlayer player, int slot, int button, ContainerInput input) {
}
