/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.error;

import me.denarydev.crystal.Crystal;
import me.denarydev.crystal.config.internal.MessagesConfig;
import me.denarydev.crystal.error.ErrorReporter;
import me.denarydev.crystal.fabric.utils.ComponentUtils;
import me.denarydev.crystal.random.StringGenerator;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Logs errors and sends the affected player a copyable error code.
 */
@NullMarked
public final class FabricErrorReporter implements ErrorReporter<ServerPlayer> {
    private final Logger logger;

    /**
     * Creates an error reporter for a Fabric server.
     *
     * @param logger the logger used to record errors.
     * @return the error reporter.
     */
    public static FabricErrorReporter create(Logger logger) {
        return new FabricErrorReporter(logger);
    }

    private FabricErrorReporter(Logger logger) {
        this.logger = logger;
    }

    /**
     * Reports an error and sends a notification to the given recipient.
     *
     * @param target the recipient to notify.
     * @param error  the exception that occurred.
     */
    @Override
    public void report(ServerPlayer target, Throwable error) {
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
    public void report(ServerPlayer target, Throwable error, @Nullable String logMessage, Object... params) {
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

            final Component hover = ComponentUtils.deserialize(messages.errorCodeHover());
            final Component notification = ComponentUtils.deserialize(
                messages.errorWithCode(), Placeholder.unparsed("code", errorCode)
            ).copy().withStyle(style -> style
                .withHoverEvent(new HoverEvent.ShowText(hover))
                .withClickEvent(new ClickEvent.CopyToClipboard(errorCode))
            );

            crystal.scheduler().sync().execute(() -> target.sendSystemMessage(notification));
        }
    }
}
