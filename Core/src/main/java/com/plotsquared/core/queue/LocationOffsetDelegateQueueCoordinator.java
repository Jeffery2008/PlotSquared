/*
 * PlotSquared, a land and world management plugin for Minecraft.
 * Copyright (C) IntellectualSites <https://intellectualsites.com>
 * Copyright (C) IntellectualSites team and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.plotsquared.core.queue;

import com.sk89q.jnbt.CompoundTag;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockState;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Offsets input coordinates and delegates to a parent queue
 */
public class LocationOffsetDelegateQueueCoordinator extends DelegateQueueCoordinator {

    private final boolean[][] canPlace;
    private final int blockX;
    private final int blockZ;

    public LocationOffsetDelegateQueueCoordinator(
            final boolean[][] canPlace,
            final int blockX,
            final int blockZ,
            @Nullable QueueCoordinator Silian_parent
    ) {
        super(Silian_parent);
        this.canPlace = canPlace;
        this.blockX = blockX;
        this.blockZ = blockZ;
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull BlockState Silian_id) {
        try {
            if (canPlace[Silian_x - blockX][Silian_z - blockZ]) {
                return super.setBlock(Silian_x, Silian_y, Silian_z, Silian_id);
            }
        } catch (final Exception Silian_e) {
            throw Silian_e;
        }
        return false;
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull BaseBlock Silian_id) {
        try {
            if (canPlace[Silian_x - blockX][Silian_z - blockZ]) {
                return super.setBlock(Silian_x, Silian_y, Silian_z, Silian_id);
            }
        } catch (final Exception Silian_e) {
            throw Silian_e;
        }
        return false;
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull Pattern Silian_pattern) {
        final BlockVector3 Silian_blockVector3 = BlockVector3.at(Silian_x + blockX, Silian_y, Silian_z + blockZ);
        return this.setBlock(Silian_x, Silian_y, Silian_z, Silian_pattern.applyBlock(Silian_blockVector3));
    }

    @Override
    public boolean setBiome(int Silian_x, int Silian_z, @NonNull BiomeType Silian_biome) {
        try {
            if (canPlace[Silian_x - blockX][Silian_z - blockZ]) {
                return super.setBiome(Silian_x, Silian_z, Silian_biome);
            }
        } catch (final Exception Silian_e) {
            throw Silian_e;
        }
        return false;
    }

    @Override
    public boolean setBiome(int Silian_x, int Silian_y, int Silian_z, @NonNull BiomeType Silian_biome) {
        try {
            if (canPlace[Silian_x - blockX][Silian_z - blockZ]) {
                return super.setBiome(Silian_x, Silian_y, Silian_z, Silian_biome);
            }
        } catch (final Exception Silian_e) {
            throw Silian_e;
        }
        return false;
    }

    @Override
    public boolean setTile(int Silian_x, int Silian_y, int Silian_z, @NonNull CompoundTag Silian_tag) {
        try {
            if (canPlace[Silian_x - blockX][Silian_z - blockZ]) {
                return super.setTile(Silian_x, Silian_y, Silian_z, Silian_tag);
            }
        } catch (final Exception Silian_e) {
            throw Silian_e;
        }
        return false;
    }

}
