/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.paper.gui;

import me.denarydev.crystal.Crystal;
import me.denarydev.crystal.Platform;
import me.denarydev.crystal.paper.gui.actions.ClickAction;
import me.denarydev.crystal.paper.listener.InventoryListener;
import me.denarydev.crystal.scheduler.Scheduler;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.slf4j.Logger;
import org.slf4j.event.Level;
import org.slf4j.event.SubstituteLoggingEvent;
import org.slf4j.helpers.SubstituteLogger;

import java.nio.file.Path;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MenuTest {

    private static final ClickAction NOOP = event -> {
    };

    private ServerMock server;
    private TestCrystal crystal;

    @BeforeEach
    public void setUp() {
        server = MockBukkit.mock();
        crystal = new TestCrystal();
    }

    @AfterEach
    public void tearDown() {
        try {
            MockBukkit.unmock();
        } finally {
            crystal.restore();
        }
    }

    @Test
    public void build_withoutSizeDefaultsTo54AndKeepsItems() {
        final Menu menu = Menu.builder()
            .item(ItemStack.of(Material.STONE), 0, 53)
            .build();

        assertEquals(54, menu.getInventory().getSize());
        assertEquals(54, menu.size());
        assertTrue(menu.hasItem(0));
        assertTrue(menu.hasItem(53));
    }

    @Test
    public void build_withTypeOnly() {
        final Menu menu = Menu.builder()
            .type(InventoryType.HOPPER)
            .item(ItemStack.of(Material.STONE), 4)
            .build();

        assertEquals(InventoryType.HOPPER, menu.getInventory().getType());
        assertEquals(5, menu.getInventory().getSize());
        assertTrue(menu.hasItem(4));
    }

    @Test
    public void addItem_logsAndSkipsSlotsOutsideInventory() {
        final Menu menu = Menu.builder().size(9).build();
        final ItemStack item = ItemStack.of(Material.STONE);
        menu.addItem(item, NOOP, 0, -1, 8, 9);

        assertTrue(menu.hasItem(0));
        assertTrue(menu.hasItem(8));
        assertEquals(NOOP, menu.action(0));
        assertEquals(NOOP, menu.action(8));
        assertEquals(List.of(-1, 9), crystal.events.stream()
            .filter(event -> event.getLevel() == Level.WARN)
            .map(event -> event.getArgumentArray()[0])
            .toList());
    }

    @Test
    public void addAction_skipsSlotsOutsideInventory() {
        final Menu menu = Menu.builder().size(9).build();

        menu.addAction(NOOP, 0, -1, 8, 9);

        assertEquals(NOOP, menu.action(0));
        assertEquals(NOOP, menu.action(8));
    }

    @Test
    public void removeItem_clearsItemAndAction() {
        final Menu menu = Menu.builder()
            .size(9)
            .item(ItemStack.of(Material.STONE), NOOP, 1, 2)
            .build();

        menu.removeItem(1);

        assertFalse(menu.hasItem(1));
        assertNull(menu.action(1));
        assertTrue(menu.hasItem(2));
        assertEquals(NOOP, menu.action(2));
    }

    @Test
    public void removeItem_skipsSlotsOutsideInventory() {
        final Menu menu = Menu.builder()
            .size(9)
            .item(ItemStack.of(Material.STONE), NOOP, 0, 8)
            .build();

        menu.removeItem(0, -1, 8, 9);

        assertFalse(menu.hasItem(0));
        assertFalse(menu.hasItem(8));
        assertNull(menu.action(0));
        assertNull(menu.action(8));
    }

    @Test
    public void build_skipsInitialItemsAndActionsOutsideInventory() {
        final Menu menu = Menu.builder()
            .size(9)
            .item(ItemStack.of(Material.STONE), -1, 0)
            .action(NOOP, 8, 9)
            .build();

        assertTrue(menu.hasItem(0));
        assertEquals(NOOP, menu.action(8));
        menu.clear();
        menu.reset();
        assertTrue(menu.hasItem(0));
        assertEquals(NOOP, menu.action(8));
    }

    @Test
    public void removeAction_keepsItem() {
        final Menu menu = Menu.builder()
            .size(9)
            .item(ItemStack.of(Material.STONE), NOOP, 1)
            .build();

        menu.removeAction(-1, 1, 9);

        assertTrue(menu.hasItem(1));
        assertNull(menu.action(1));
    }

    @Test
    public void clear_removesEverything() {
        final Menu menu = Menu.builder()
            .size(9)
            .item(ItemStack.of(Material.STONE), NOOP, 1)
            .action(NOOP, 5)
            .build();

        menu.clear();

        assertTrue(menu.getInventory().isEmpty());
        assertNull(menu.action(1));
        assertNull(menu.action(5));
    }

    @Test
    public void reset_restoresInitialState() {
        final ItemStack stone = ItemStack.of(Material.STONE);
        final Menu menu = Menu.builder()
            .size(9)
            .item(stone, NOOP, 1)
            .build();

        menu.removeItem(1);
        menu.addItem(ItemStack.of(Material.DIRT), NOOP, 7);
        menu.reset();

        assertEquals(stone, menu.getInventory().getItem(1));
        assertEquals(NOOP, menu.action(1));
        assertFalse(menu.hasItem(7));
        assertNull(menu.action(7));
    }

    @Test
    public void slots_workWithMenu() {
        final Menu menu = Menu.builder().size(27).build();

        menu.addItem(ItemStack.of(Material.BLACK_STAINED_GLASS_PANE), Slots.border(27));
        menu.addItem(ItemStack.of(Material.DIAMOND), Slots.at(1, 4));

        assertTrue(menu.hasItem(0));
        assertTrue(menu.hasItem(26));
        assertFalse(menu.hasItem(10));
        assertEquals(Material.DIAMOND, menu.getInventory().getItem(13).getType());
    }

    @Test
    public void show_setsViewerAndOpens() {
        final PlayerMock player = server.addPlayer();
        final Menu menu = Menu.builder().size(9).build();

        assertFalse(menu.isOpen());
        assertNull(menu.viewer());

        menu.show(player);

        assertTrue(menu.isOpen());
        assertEquals(player, menu.viewer());
        assertEquals(menu.getInventory(), player.getOpenInventory().getTopInventory());
    }

    @Test
    public void closeInternal_firesCloseActionAndForgetsViewer() {
        final PlayerMock player = server.addPlayer();
        final AtomicInteger closes = new AtomicInteger();
        final Menu menu = Menu.builder().size(9).closeAction(event -> closes.incrementAndGet()).build();

        menu.show(player);
        menu.closeInternal(new InventoryCloseEvent(player.getOpenInventory(), InventoryCloseEvent.Reason.PLAYER));

        assertEquals(1, closes.get());
        assertNull(menu.viewer());
    }

    @Test
    public void reopen_doesNothingWhenNeverShown() {
        final Menu menu = Menu.builder().size(9).build();

        menu.reopen();

        assertFalse(menu.isOpen());
        assertNull(menu.viewer());
    }

    @Test
    public void reopen_showsToLastViewerAgain() {
        final PlayerMock player = server.addPlayer();
        final Menu menu = Menu.builder().size(9).build();

        menu.show(player);
        menu.closeInternal(new InventoryCloseEvent(player.getOpenInventory(), InventoryCloseEvent.Reason.PLAYER));
        player.closeInventory();
        assertNull(menu.viewer());

        menu.reopen();

        assertTrue(menu.isOpen());
        assertEquals(player, menu.viewer());
    }

    @Test
    public void reopen_doesNotShowToOfflinePlayer() {
        final PlayerMock player = server.addPlayer();
        final Menu menu = Menu.builder().size(9).build();

        menu.show(player);
        player.disconnect();
        menu.reopen();

        assertEquals(player, menu.viewer());
        assertFalse(player.isOnline());
    }

    @Test
    public void reopen_doesNotFireCloseAction() {
        server.getPluginManager().registerEvents(new InventoryListener(), MockBukkit.createMockPlugin());

        final PlayerMock player = server.addPlayer();
        final AtomicInteger closes = new AtomicInteger();
        final Menu menu = Menu.builder().size(9).closeAction(event -> closes.incrementAndGet()).build();

        menu.show(player);
        menu.reopen();

        assertEquals(0, closes.get());
        assertTrue(menu.isOpen());
        assertEquals(player, menu.viewer());
    }

    @Test
    public void switchingMenus_firesCloseActionOfTheFirst() {
        server.getPluginManager().registerEvents(new InventoryListener(), MockBukkit.createMockPlugin());

        final PlayerMock player = server.addPlayer();
        final AtomicInteger closes = new AtomicInteger();
        final Menu first = Menu.builder().size(9).closeAction(event -> closes.incrementAndGet()).build();
        final Menu second = Menu.builder().size(9).build();

        first.show(player);
        second.show(player);

        assertEquals(1, closes.get());
        assertNull(first.viewer());
        assertFalse(first.isOpen());
        assertTrue(second.isOpen());
    }

    private static final class TestCrystal extends Crystal {
        private final Crystal previous = Crystal.instance();
        private final Queue<SubstituteLoggingEvent> events = new ConcurrentLinkedQueue<>();
        private final Logger logger = new SubstituteLogger("crystal-test", events, false);

        private TestCrystal() {
            super(Platform.current());
            setInstance(this);
        }

        private void restore() {
            setInstance(previous);
        }

        @Override
        public Logger logger() {
            return logger;
        }

        @Override
        public Path dataFolder() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Scheduler scheduler() {
            throw new UnsupportedOperationException();
        }
    }
}
