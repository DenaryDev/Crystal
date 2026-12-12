/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.input.actions;

import org.jspecify.annotations.NullMarked;
/**
 * An action executed when the player responds to a {@link me.denarydev.crystal.fabric.input.ChatPrompt}.
 */
@NullMarked
@FunctionalInterface
public interface MessageAction {
    /**
     * Handles the reply captured by a chat prompt.
     *
     * @param message the reply text.
     */
    void onMessage(String message);
}
