/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.fabric.configurate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NullMarked;

/**
 * Writes positions as semicolon-delimited strings and also reads the native Minecraft forms.
 */
@NullMarked
final class PositionCodecs {
    static final Codec<BlockPos> BLOCK_POS = Codec.STRING
        .comapFlatMap(PositionCodecs::parseBlockPos, PositionCodecs::formatBlockPos)
        .withAlternative(BlockPos.CODEC);

    static final Codec<GlobalPos> GLOBAL_POS = Codec.STRING
        .comapFlatMap(PositionCodecs::parseGlobalPos, pos -> pos.dimension().identifier() + ";" + formatBlockPos(pos.pos()))
        .withAlternative(GlobalPos.CODEC);

    static final Codec<Vec3> VEC3 = Codec.STRING
        .comapFlatMap(PositionCodecs::parseVec3, vec -> vec.x() + ";" + vec.y() + ";" + vec.z())
        .withAlternative(Vec3.CODEC);

    private PositionCodecs() {
    }

    private static DataResult<BlockPos> parseBlockPos(String value) {
        final String[] parts = value.split(";", -1);
        if (parts.length != 3) {
            return DataResult.error(() -> "Expected block position in x;y;z format");
        }

        return parseBlockCoordinates(parts, 0);
    }

    private static DataResult<GlobalPos> parseGlobalPos(String value) {
        final String[] parts = value.split(";", -1);
        if (parts.length != 4) {
            return DataResult.error(() -> "Expected global position in dimension;x;y;z format");
        }

        final Identifier dimension = Identifier.tryParse(parts[0].strip());
        if (dimension == null || dimension.getPath().isEmpty()) {
            return DataResult.error(() -> "Invalid dimension identifier: " + parts[0]);
        }

        final ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, dimension);
        return parseBlockCoordinates(parts, 1).map(pos -> GlobalPos.of(key, pos));
    }

    private static DataResult<BlockPos> parseBlockCoordinates(String[] parts, int offset) {
        try {
            final int x = Integer.parseInt(parts[offset].strip());
            final int y = Integer.parseInt(parts[offset + 1].strip());
            final int z = Integer.parseInt(parts[offset + 2].strip());
            return DataResult.success(new BlockPos(x, y, z));
        } catch (NumberFormatException exception) {
            return DataResult.error(() -> "Invalid block coordinate: " + exception.getMessage());
        }
    }

    private static DataResult<Vec3> parseVec3(String value) {
        final String[] parts = value.split(";", -1);
        if (parts.length != 3) {
            return DataResult.error(() -> "Expected vector in x;y;z format");
        }

        try {
            final double x = Double.parseDouble(parts[0].strip());
            final double y = Double.parseDouble(parts[1].strip());
            final double z = Double.parseDouble(parts[2].strip());
            return DataResult.success(new Vec3(x, y, z));
        } catch (NumberFormatException exception) {
            return DataResult.error(() -> "Invalid vector coordinate: " + exception.getMessage());
        }
    }

    private static String formatBlockPos(BlockPos pos) {
        return pos.getX() + ";" + pos.getY() + ";" + pos.getZ();
    }
}
