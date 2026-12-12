/**
 * Crystal services and utilities for dedicated Minecraft servers running Fabric.
 *
 * @author DenaryDev
 * @since 13:51 06.12.2026
 */
module crystal.fabric {
    requires authlib;
    requires com.google.common;
    requires com.google.gson;
    requires crystal.common;
    requires datafixerupper;
    requires fabric.api.base;
    requires fabric.lifecycle.events.v1;
    requires fabric.message.api.v1;
    requires fabric.networking.api.v1;
    requires io.sapphiremc.lib.configurate;
    requires minecraft.server.deobf;
    requires net.fabricmc.loader;
    requires net.kyori.adventure.api;
    requires net.kyori.adventure.platform.mod.shared;
    requires net.kyori.adventure.text.minimessage;
    requires org.jetbrains.annotations;
    requires org.jspecify;
    requires org.slf4j;

    exports me.denarydev.crystal.fabric;
    exports me.denarydev.crystal.fabric.configurate;
    exports me.denarydev.crystal.fabric.configurate.common;
    exports me.denarydev.crystal.fabric.configurate.serializers;
    exports me.denarydev.crystal.fabric.error;
    exports me.denarydev.crystal.fabric.gui;
    exports me.denarydev.crystal.fabric.gui.actions;
    exports me.denarydev.crystal.fabric.gui.template;
    exports me.denarydev.crystal.fabric.input;
    exports me.denarydev.crystal.fabric.input.actions;
    exports me.denarydev.crystal.fabric.item;
    exports me.denarydev.crystal.fabric.scheduler;
    exports me.denarydev.crystal.fabric.skin;
    exports me.denarydev.crystal.fabric.utils;
}
