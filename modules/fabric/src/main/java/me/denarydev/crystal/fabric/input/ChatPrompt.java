/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.input;

import com.google.common.base.Preconditions;
import me.denarydev.crystal.Crystal;
import me.denarydev.crystal.fabric.input.actions.CloseAction;
import me.denarydev.crystal.fabric.input.actions.MessageAction;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Consumes one chat reply from a player. Configure prompts on the server thread.
 */
@NullMarked
public final class ChatPrompt {
    private static final Map<UUID, ChatPrompt> ACTIVE = new HashMap<>();

    private final ServerPlayer player;
    private final MessageAction messageAction;

    private @Nullable CloseAction closeAction;
    private @Nullable String cancelWord;
    private long remainingTicks = -1;

    private boolean closed;

    /**
     * Starts listening for the player's next chat reply and cancels any active prompt for that player.
     *
     * @param player the player whose reply to capture.
     * @param action the action to execute for a reply.
     */
    public static ChatPrompt show(ServerPlayer player, MessageAction action) {
        final ChatPrompt prompt = new ChatPrompt(player, action);
        final ChatPrompt previous = ACTIVE.put(player.getUUID(), prompt);
        if (previous != null) {
            previous.close(CloseReason.CANCELLED);
        }

        return prompt;
    }

    private ChatPrompt(ServerPlayer player, MessageAction action) {
        this.player = player;
        this.messageAction = action;
    }

    /**
     * Registers the server events that route chat replies and manage prompt lifetimes.
     */
    @ApiStatus.Internal
    public static void registerEvents() {
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, player, _) -> {
            final ChatPrompt prompt = ACTIVE.get(player.getUUID());
            if (prompt == null) {
                return true;
            }

            prompt.answer(message.signedContent());
            return false;
        });

        ServerTickEvents.END_SERVER_TICK.register(_ -> {
            for (ChatPrompt prompt : List.copyOf(ACTIVE.values())) {
                if (prompt.remainingTicks > 0 && --prompt.remainingTicks == 0) {
                    prompt.close(CloseReason.TIMEOUT);
                }
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, _) -> {
            final ChatPrompt prompt = ACTIVE.get(handler.player.getUUID());
            if (prompt != null) {
                prompt.close(CloseReason.CANCELLED);
            }
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(_ -> ACTIVE.clear());
    }

    /**
     * Sets the action to run when the prompt closes.
     *
     * @param action the close action, or {@code null} to clear it.
     */
    public ChatPrompt closeAction(@Nullable CloseAction action) {
        this.closeAction = action;
        return this;
    }

    /**
     * Sets a case-insensitive reply that cancels the prompt.
     *
     * @param word the cancellation word, or {@code null} to disable it.
     */
    public ChatPrompt cancelWord(@Nullable String word) {
        this.cancelWord = word;
        return this;
    }

    /**
     * Sets how long to wait for the player's response, in ticks (20 ticks = 1 second).
     * <p>
     * When the timeout expires, the prompt closes with {@link CloseReason#TIMEOUT}.
     *
     * @param timeout the timeout duration in ticks.
     * @throws IllegalArgumentException if the timeout is less than one tick.
     */
    public ChatPrompt timeout(long timeout) {
        Preconditions.checkArgument(timeout > 0, "ticks must be positive");

        this.remainingTicks = timeout;

        return this;
    }

    /**
     * Returns whether the prompt has finished.
     *
     * @return {@code true} if the prompt is closed.
     */
    public boolean closed() {
        return closed;
    }

    private void answer(String message) {
        if (!detach()) {
            return;
        }

        player.sendSystemMessage(Component.literal("» " + message));
        if (message.equalsIgnoreCase(cancelWord)) {
            notifyClosed(CloseReason.CANCELLED);
            return;
        }

        try {
            messageAction.onMessage(message);
        } catch (RuntimeException exception) {
            Crystal.instance().logger().error("Failed to process chat prompt answer from {}", player.getGameProfile().name(), exception);
            notifyClosed(CloseReason.ERROR);
            return;
        }

        notifyClosed(CloseReason.SUCCESS);
    }

    private void close(CloseReason reason) {
        if (detach()) {
            notifyClosed(reason);
        }
    }

    private boolean detach() {
        if (closed) {
            return false;
        }

        closed = true;
        ACTIVE.remove(player.getUUID(), this);
        return true;
    }

    private void notifyClosed(CloseReason reason) {
        if (closeAction == null) {
            return;
        }

        try {
            closeAction.onClose(reason);
        } catch (RuntimeException exception) {
            Crystal.instance().logger().error("Failed to close chat prompt for {}", player.getGameProfile().name(), exception);
        }
    }
}
