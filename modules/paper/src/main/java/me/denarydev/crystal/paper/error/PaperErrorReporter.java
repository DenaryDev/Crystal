/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.paper.error;

import me.denarydev.crystal.Crystal;
import me.denarydev.crystal.config.internal.MessagesConfig;
import me.denarydev.crystal.error.ErrorReporter;
import me.denarydev.crystal.random.StringGenerator;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Error reporter for the Paper platform.
 * Logs the incident and sends the player a message containing a unique error code.
 */
public final class PaperErrorReporter implements ErrorReporter<Player> {
    private final Logger logger;

    /**
     * Creates a new reporter backed by the given logger.
     *
     * @param logger the logger to write errors to.
     * @return a new {@link PaperErrorReporter} instance.
     */
    public static PaperErrorReporter create(@NonNull Logger logger) {
        return new PaperErrorReporter(logger);
    }

    /**
     * @deprecated Renamed to {@link #create(Logger)}
     */
    @Deprecated(forRemoval = true)
    public static PaperErrorReporter of(@NonNull Logger logger) {
        return new PaperErrorReporter(logger);
    }

    private PaperErrorReporter(Logger logger) {
        this.logger = logger;
    }

    /**
     * Reports an error and sends a notification to the given recipient.
     *
     * @param target the recipient to notify.
     * @param error  the exception that occurred.
     */
    @Override
    public void report(@NonNull Player target, @NonNull Throwable error) {
        report(target, error, null);
    }

    /**
     * Reports an error with additional context and sends a notification to the given recipient.
     *
     * @param target     the recipient to notify.
     * @param error      the exception that occurred.
     * @param logMessage the message to log (supports <code>{}</code> placeholders).
     * @param params     the arguments used to format the log message.
     */
    @Override
    public void report(@NonNull Player target, @NonNull Throwable error, @Nullable String logMessage, Object... params) {
        final String errorCode = StringGenerator.generateRandomString(8);

        {
            final String messageWithCode = Objects.requireNonNullElse(logMessage, "An exception was thrown") +
                " (error code: " + errorCode + " )";

            final List<Object> allParams = new ArrayList<>(List.of(params));
            allParams.add(error);
            this.logger.error(messageWithCode, allParams.toArray(new Object[0]));
        }

        {
            final Crystal crystal = Crystal.instance();
            final MessagesConfig.Errors messages = crystal.messages().errors();

            final Component hover = MiniMessage.miniMessage().deserialize(messages.errorCodeHover());
            final Component playerMessage = MiniMessage.miniMessage().deserialize(
                messages.errorWithCode(), Placeholder.unparsed("code", errorCode)
            ).hoverEvent(HoverEvent.showText(hover)
            ).clickEvent(ClickEvent.copyToClipboard(errorCode));

            target.sendMessage(playerMessage);
        }
    }
}
