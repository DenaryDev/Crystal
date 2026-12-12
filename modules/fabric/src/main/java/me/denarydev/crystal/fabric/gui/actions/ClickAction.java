/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.gui.actions;

import me.denarydev.crystal.fabric.gui.MenuClick;
import org.jspecify.annotations.NullMarked;

/**
 * An action executed when a player clicks a slot in a menu.
 */
@NullMarked
@FunctionalInterface
public interface ClickAction {

    /**
     * Called when a player clicks a slot in the menu.
     *
     * @param event the inventory click event.
     */
    void click(final MenuClick event);
}
