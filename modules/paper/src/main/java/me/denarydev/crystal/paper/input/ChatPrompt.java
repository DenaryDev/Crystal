/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.paper.input;

import com.google.common.base.Preconditions;
import io.papermc.paper.event.player.AsyncChatEvent;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.denarydev.crystal.Crystal;
import me.denarydev.crystal.paper.input.actions.CloseAction;
import me.denarydev.crystal.paper.input.actions.MessageAction;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Prompts a player to type a response in chat.
 */
@NullMarked
public final class ChatPrompt {
    private static final Map<UUID, ChatPrompt> ACTIVE = new HashMap<>();

    private final Plugin plugin;
    private final Player player;
    private final MessageAction messageAction;
    private final ChatPromptListener listener;

    @Nullable
    private CloseAction closeAction;
    @Nullable
    private String cancelWord;
    @Nullable
    private ScheduledTask timeoutTask;

    private boolean closed = false;

    /**
     * Starts listening for the player's next chat reply and cancels any active prompt for that player.
     *
     * @param plugin the owning plugin.
     * @param player the player whose reply to capture.
     * @param action the action to execute for a reply.
     */
    public static ChatPrompt show(Plugin plugin, Player player, MessageAction action) {
        final ChatPrompt prompt = new ChatPrompt(plugin, player, action);
        final ChatPrompt previous = ACTIVE.put(player.getUniqueId(), prompt);
        if (previous != null) {
            previous.close(CloseReason.CANCELLED);
        }

        return prompt;
    }

    @ApiStatus.Internal
    private ChatPrompt(Plugin plugin, Player player, MessageAction action) {
        this.plugin = plugin;
        this.player = player;
        this.messageAction = action;

        this.listener = new ChatPromptListener(this);
        Bukkit.getPluginManager().registerEvents(listener, plugin);
    }

    /**
     * Sets the action to run when this prompt closes.
     *
     * @param action the close action.
     */
    public ChatPrompt closeAction(CloseAction action) {
        this.closeAction = action;

        return this;
    }

    /**
     * Sets the word that, when typed, cancels the prompt.
     *
     * @param word the cancel word.
     */
    public ChatPrompt cancelWord(String word) {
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
        Preconditions.checkArgument(timeout > 0, "Timeout must be positive");

        this.timeoutTask = Bukkit.getGlobalRegionScheduler().runDelayed(plugin, _ -> close(CloseReason.TIMEOUT), timeout);

        return this;
    }

    /**
     * Returns whether this prompt has been closed.
     *
     * @return {@code true} if the prompt is closed; {@code false} otherwise.
     */
    public boolean closed() {
        return closed;
    }

    private void answer(String message) {
        if (!detach()) {
            return;
        }

        if (timeoutTask != null) {
            timeoutTask.cancel();
        }

        player.sendPlainMessage("» " + message);
        if (message.equalsIgnoreCase(cancelWord)) {
            notifyClosed(CloseReason.CANCELLED);
            return;
        }

        try {
            messageAction.onMessage(message);
        } catch (RuntimeException exception) {
            Crystal.instance().logger().error("Failed to process chat prompt answer from {}", player.getName(), exception);
            notifyClosed(CloseReason.ERROR);
            return;
        }

        notifyClosed(CloseReason.SUCCESS);
    }

    @ApiStatus.Internal
    private void close(CloseReason reason) {
        if (detach()) {
            notifyClosed(reason);
        }
    }

    @ApiStatus.Internal
    private boolean detach() {
        if (closed) {
            return false;
        }

        closed = true;
        ACTIVE.remove(player.getUniqueId(), this);
        HandlerList.unregisterAll(listener);

        return true;
    }

    @ApiStatus.Internal
    private void notifyClosed(CloseReason reason) {
        if (closeAction == null) {
            return;
        }

        try {
            Bukkit.getGlobalRegionScheduler().run(plugin, _ -> closeAction.onClose(reason));
        } catch (RuntimeException exception) {
            Crystal.instance().logger().error("Failed to close chat prompt for {}", player.getName(), exception);
        }
    }

    @ApiStatus.Internal
    private record ChatPromptListener(ChatPrompt prompt) implements Listener {
        @EventHandler(priority = EventPriority.LOWEST)
        private void onChat(AsyncChatEvent event) {
            final Player player = event.getPlayer();

            if (!player.getUniqueId().equals(prompt.player.getUniqueId())) {
                return;
            }

            if (!prompt.detach()) {
                return;
            }

            event.setCancelled(true);

            final String message = PlainTextComponentSerializer.plainText().serialize(event.originalMessage());
            player.sendPlainMessage("» " + message);
        }

        @EventHandler
        private void onQuit(PlayerQuitEvent event) {
            final Player player = event.getPlayer();

            if (!player.getUniqueId().equals(prompt.player.getUniqueId())) {
                return;
            }

            prompt.close(CloseReason.CANCELLED);
        }
    }
}
