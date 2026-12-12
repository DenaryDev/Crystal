/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.input.actions;

import me.denarydev.crystal.fabric.input.CloseReason;
import org.jspecify.annotations.NullMarked;

/**
 * An action executed when a {@link me.denarydev.crystal.fabric.input.ChatPrompt} closes.
 */
@NullMarked
@FunctionalInterface
public interface CloseAction {
    /**
     * Handles the end of a chat prompt.
     *
     * @param reason the reason the prompt closed.
     */
    void onClose(CloseReason reason);
}
