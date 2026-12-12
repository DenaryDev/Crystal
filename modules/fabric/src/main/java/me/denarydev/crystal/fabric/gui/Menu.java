/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.gui;

import com.google.common.base.Preconditions;
import me.denarydev.crystal.Crystal;
import me.denarydev.crystal.fabric.gui.actions.ClickAction;
import me.denarydev.crystal.fabric.gui.actions.CloseAction;
import me.denarydev.crystal.fabric.gui.template.SimpleTemplate;
import me.denarydev.crystal.fabric.utils.ComponentUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * Server-side, read-only chest menu with a single viewer. Use on the server thread.
 * Menu updates skip out-of-range slots and log a warning for each skipped slot.
 */
@NullMarked
public final class Menu {
    private final Template template;
    private final SimpleContainer inventory;

    private final Map<Integer, ClickAction> clickActions = new HashMap<>();
    private final Map<Integer, ClickAction> initialActions;
    private final @Nullable CloseAction closeAction;

    private @Nullable ServerPlayer viewer;
    private @Nullable ReadOnlyChestMenu screen;

    @ApiStatus.Internal
    private Menu(Template template, Map<Integer, ClickAction> actions, @Nullable CloseAction closeAction) {
        this.template = template;
        this.inventory = new SimpleContainer(template.size());

        final Map<Integer, ClickAction> validActions = new HashMap<>(actions);
        validActions.keySet().removeIf(slot -> !checkMutationSlot(slot, "setting an initial action"));
        this.initialActions = Map.copyOf(validActions);
        this.closeAction = closeAction;

        reset();
    }

    /**
     * Creates a menu builder with no pre-set template.
     *
     * @return a blank {@link Builder}.
     */
    public static Builder builder() {
        return new Builder(null);
    }

    /**
     * Creates a menu builder pre-populated from the given template.
     *
     * @param template the template to base the builder on.
     * @return a {@link Builder} seeded from the template.
     */
    public static Builder builder(Template template) {
        return new Builder(template);
    }

    /**
     * Returns the template associated with this menu.
     * <p>
     * If the menu was created without a template, returns the template
     * that was generated from the builder's parameters.
     *
     * @return the menu's template.
     */
    public Template template() {
        return template;
    }

    /**
     * Returns the player associated with the current screen.
     *
     * @return the viewer, or {@code null} if there is no viewer.
     */
    @Nullable
    public ServerPlayer viewer() {
        return viewer;
    }

    /**
     * Checks whether a slot contains an item.
     *
     * @param slot the zero-based slot index.
     * @return {@code true} if the slot contains a nonempty stack.
     */
    public boolean hasItem(int slot) {
        return !inventory.getItem(checkSlot(slot)).isEmpty();
    }

    /**
     * Returns the click action for a slot.
     *
     * @param slot the zero-based slot index.
     * @return the action, or {@code null} if no action is registered.
     */
    @Nullable
    public ClickAction action(int slot) {
        return clickActions.get(checkSlot(slot));
    }

    /**
     * Copies an item into each given slot and clears the existing click actions there.
     *
     * @param item  the item to display.
     * @param slots the zero-based slot indices.
     */
    public void addItem(ItemStack item, int... slots) {
        addItem(item, null, slots);
    }

    /**
     * Copies an item into each given slot and replaces its click action.
     *
     * @param item   the item to display.
     * @param action the click action, or {@code null} to clear it.
     * @param slots  the zero-based slot indices.
     */
    public void addItem(ItemStack item, @Nullable ClickAction action, int... slots) {
        final boolean empty = item.isEmpty();
        final String operation = empty ? "clearing an item" : "setting an item";
        final ClickAction itemAction = empty ? null : action;
        for (int slot : slots) {
            if (checkMutationSlot(slot, operation)) {
                inventory.setItem(slot, item.copy());
                setAction(slot, itemAction);
            }
        }
    }

    /**
     * Replaces the click action for each given slot.
     *
     * @param action the click action, or {@code null} to clear it.
     * @param slots  the zero-based slot indices.
     */
    public void addAction(@Nullable ClickAction action, int... slots) {
        final String operation = action == null ? "clearing an action" : "setting an action";
        for (int slot : slots) {
            if (checkMutationSlot(slot, operation)) {
                setAction(slot, action);
            }
        }
    }

    /**
     * Clears the given slots and their click actions.
     *
     * @param slots the zero-based slot indices.
     */
    public void removeItem(int... slots) {
        addItem(ItemStack.EMPTY, slots);
    }

    /**
     * Clears the click actions for the given slots.
     *
     * @param slots the zero-based slot indices.
     */
    public void removeAction(int... slots) {
        addAction(null, slots);
    }

    /**
     * Clears all items and click actions.
     * <p>
     * Use {@link #reset()} to restore the items and actions the menu was created with.
     */
    public void clear() {
        inventory.clearContent();
        clickActions.clear();
    }

    /**
     * Restores the items from the template and the initial click actions from the builder.
     */
    public void reset() {
        clear();

        template.items().forEach((slot, item) -> addItem(item, slot));
        clickActions.putAll(initialActions);
    }

    /**
     * Checks whether the player is currently viewing this menu.
     *
     * @return {@code true} if the menu screen is open.
     */
    public boolean isOpen() {
        return openScreen() != null;
    }

    /**
     * Opens this menu for a player, closing any currently open screen for this menu first.
     *
     * @param player the player who should view the menu.
     */
    public void show(ServerPlayer player) {
        if (isOpen()) {
            close();
        }

        final Component title = Objects.requireNonNullElseGet(template.title(), Component::empty);
        player.openMenu(new SimpleMenuProvider((id, playerInventory, ignored) -> {
            final ReadOnlyChestMenu openedScreen = new ReadOnlyChestMenu(id, playerInventory);
            screen = openedScreen;
            viewer = player;
            return openedScreen;
        }, title));
    }

    /**
     * Reopens the screen for the current viewer if one is present.
     */
    public void reopen() {
        final ServerPlayer player = viewer;
        if (player != null) {
            show(player);
        }
    }

    /**
     * Broadcasts pending inventory changes to the viewer of the open screen.
     */
    public void update() {
        final ReadOnlyChestMenu openScreen = openScreen();
        if (openScreen != null) {
            openScreen.broadcastChanges();
        }
    }

    /**
     * Closes the menu if its screen is open.
     */
    public void close() {
        final ServerPlayer player = viewer;
        if (player != null && isOpen()) {
            player.closeContainer();
        }
    }

    private @Nullable ReadOnlyChestMenu openScreen() {
        return viewer != null && viewer.containerMenu == screen ? screen : null;
    }

    private int checkSlot(int slot) {
        Preconditions.checkElementIndex(slot, template.size(), "The item slot index must be in the range [0, %s]".formatted(template.size));
        return slot;
    }

    private boolean checkMutationSlot(int slot, String operation) {
        final int size = inventory.getContainerSize();
        if (slot >= 0 && slot < size) {
            return true;
        }

        Crystal.instance().logger().warn("Skipping invalid slot {} while {} in a menu with {} slots", slot, operation, size);
        return false;
    }

    private void setAction(int slot, @Nullable ClickAction action) {
        if (action == null) {
            clickActions.remove(slot);
        } else {
            clickActions.put(slot, action);
        }
    }

    private static MenuType<ChestMenu> type(int rows) {
        return switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            case 6 -> MenuType.GENERIC_9x6;
            default -> throw new IllegalArgumentException("Unsupported menu height: " + rows);
        };
    }

    private final class ReadOnlyChestMenu extends ChestMenu {
        private long lastClick;
        private boolean clickedBefore;

        private ReadOnlyChestMenu(int id, Inventory playerInventory) {
            super(type(Menu.this.template.size() / 9), id, playerInventory, Menu.this.inventory, Menu.this.template.size() / 9);
        }

        @Override
        public void clicked(int slot, int button, ContainerInput input, Player player) {
            final ClickAction action = clickActions.get(slot);
            if (action == null || player != viewer || player.containerMenu != this
                || (input != ContainerInput.PICKUP && input != ContainerInput.QUICK_MOVE)) {
                return;
            }

            final long now = System.nanoTime();
            if (clickedBefore && now - lastClick < TimeUnit.MILLISECONDS.toNanos(template.cooldown())) {
                return;
            }

            clickedBefore = true;
            lastClick = now;

            action.click(new MenuClick(Menu.this, (ServerPlayer) player, slot, button, input));
        }

        @Override
        public void removed(Player player) {
            super.removed(player);

            if (screen == this) {
                screen = null;
                final ServerPlayer closedViewer = viewer;
                viewer = null;

                if (closedViewer != null && closeAction != null) {
                    // The player still points at this screen until vanilla finishes closing it.
                    final MinecraftServer server = closedViewer.level().getServer();
                    server.schedule(server.wrapRunnable(() -> closeAction.close(Menu.this, closedViewer)));
                }
            }
        }
    }

    /**
     * Configures the template and initial actions for a menu.
     */
    public static final class Builder {
        @Nullable
        private Component title;
        private int size;
        private final Map<Integer, ItemStack> items = new HashMap<>();
        private final Map<Integer, ClickAction> actions = new HashMap<>();
        private long cooldown;
        @Nullable
        private CloseAction closeAction;

        private Builder(@Nullable Template template) {
            if (template != null) {
                this.title = template.title();
                this.size = template.size();

                this.items.putAll(template.items());
            }
        }

        /**
         * Returns the menu title, or {@code null} if not set.
         *
         * @return the title, or {@code null}.
         */
        @Nullable
        public Component title() {
            return title;
        }

        /**
         * Sets the menu title from an Adventure {@link Component}.
         * <p>
         * Pass {@code null} to clear the title.
         *
         * @param title the title, or {@code null} to clear.
         */
        public Builder title(@Nullable Component title) {
            this.title = title;

            return this;
        }

        /**
         * Sets the menu title from a MiniMessage-formatted string.
         *
         * @param title     the title string.
         * @param resolvers the tag resolvers to apply.
         */
        public Builder titleRich(String title, TagResolver... resolvers) {
            this.title = ComponentUtils.deserialize(title, resolvers);

            return this;
        }

        /**
         * Sets the menu title from a plain (unformatted) string.
         *
         * @param title the title string.
         */
        public Builder titlePlain(String title) {
            this.title = Component.literal(title);

            return this;
        }

        /**
         * Returns the menu size in slots.
         *
         * @return the slot count, or {@code 0} if not set.
         */
        public int size() {
            return size;
        }

        /**
         * Sets the menu size in slots.
         * <p>
         * The value must be a multiple of 9 and between 9 and 54 inclusive.
         *
         * @param size the number of slots.
         */
        public Builder size(int size) {
            Preconditions.checkArgument(size % 9 == 0, "Size must be multiple of 9!");
            Preconditions.checkArgument(size >= 9 && size <= 54, "Size must be between 9 and 54!");

            this.size = size;

            return this;
        }

        /**
         * Returns all items currently configured in this builder, keyed by slot.
         *
         * @return a map of slot indices to items.
         */
        public Map<Integer, ItemStack> items() {
            return items;
        }

        /**
         * Places an item in the given slot(s).
         * <p>
         * Overwrites any item already set in the specified slots.
         *
         * @param item  the item to place.
         * @param slots the slot or slots to place it in.
         */
        public Builder item(ItemStack item, int... slots) {
            Preconditions.checkArgument(slots.length > 0, "You must specify at least one slot!");

            for (int slot : slots) {
                items.put(slot, item);
            }

            return this;
        }

        /**
         * Places an item with a click action in the given slot(s).
         * <p>
         * Overwrites any item or action already set in the specified slots.
         *
         * @param item   the item to place.
         * @param action the click action for the item.
         * @param slots  the slot or slots to place it in.
         */
        public Builder item(ItemStack item, ClickAction action, int... slots) {
            Preconditions.checkArgument(slots.length > 0, "You must specify at least one slot!");

            for (int slot : slots) {
                items.put(slot, item);
                actions.put(slot, action);
            }

            return this;
        }

        /**
         * Returns all click actions currently configured in this builder, keyed by slot.
         *
         * @return a map of slot indices to click actions.
         */
        public Map<Integer, ClickAction> actions() {
            return actions;
        }

        /**
         * Registers a click action for the given slot(s).
         * <p>
         * Overwrites any action already set in the specified slots.
         * <p>
         * <b>Actions are fired even for empty slots!</b>
         *
         * @param action the click action.
         * @param slots  the slot or slots to register the action for.
         */
        public Builder action(ClickAction action, int... slots) {
            Preconditions.checkArgument(slots.length > 0, "You must specify at least one slot!");

            for (int slot : slots) {
                actions.put(slot, action);
            }

            return this;
        }

        /**
         * Returns the click cooldown for this menu.
         *
         * @return the cooldown in milliseconds.
         */
        public long cooldown() {
            return cooldown;
        }

        /**
         * Sets the minimum time between click events.
         *
         * @param cooldown the cooldown in milliseconds.
         */
        public Builder cooldown(long cooldown) {
            this.cooldown = cooldown;

            return this;
        }

        /**
         * Returns the action executed when the menu is closed, or {@code null} if not set.
         *
         * @return the close action, or {@code null}.
         */
        @Nullable
        public CloseAction closeAction() {
            return closeAction;
        }

        /**
         * Sets the action to execute when the menu is closed.
         *
         * @param action the close action, or {@code null} to remove.
         */
        public Builder closeAction(@Nullable CloseAction action) {
            this.closeAction = action;

            return this;
        }

        /**
         * Builds and returns a {@link Menu} from the configured parameters.
         *
         * @return the created menu instance.
         */
        public Menu build() {
            final SimpleTemplate.Builder template = SimpleTemplate.builder()
                .title(title)
                .items(items)
                .cooldown(cooldown);

            if (size > 0) {
                template.size(size);
            }

            return new Menu(template.build(), actions, closeAction);
        }
    }
}
