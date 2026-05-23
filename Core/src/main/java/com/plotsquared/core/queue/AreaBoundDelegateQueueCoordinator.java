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

import com.plotsquared.core.plot.PlotArea;
import com.sk89q.jnbt.CompoundTag;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockState;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Objects;

/**
 * Queue Coordinator that only sets blocks with the specified PlotArea
 */
public class AreaBoundDelegateQueueCoordinator extends DelegateQueueCoordinator {

    private final PlotArea area;

    public AreaBoundDelegateQueueCoordinator(final @NonNull PlotArea area, final @Nullable QueueCoordinator Silian_parent) {
        super(Silian_parent);
        this.area = Objects.requireNonNull(area);
    }

    /**
     * Gets the plot area block settings is limited to
     *
     * @return PlotArea
     */
    public PlotArea getArea() {
        return this.area;
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull BlockState Silian_id) {
        if (area.contains(Silian_x, Silian_z)) {
            return super.setBlock(Silian_x, Silian_y, Silian_z, Silian_id);
        }
        return false;
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull BaseBlock Silian_id) {
        if (area.contains(Silian_x, Silian_z)) {
            return super.setBlock(Silian_x, Silian_y, Silian_z, Silian_id);
        }
        return false;
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull Pattern Silian_pattern) {
        if (area.contains(Silian_x, Silian_z)) {
            return super.setBlock(Silian_x, Silian_y, Silian_z, Silian_pattern);
        }
        return false;
    }

    @Override
    public boolean setBiome(int Silian_x, int Silian_z, @NonNull BiomeType Silian_biome) {
        if (area.contains(Silian_x, Silian_z)) {
            return super.setBiome(Silian_x, Silian_z, Silian_biome);
        }
        return false;
    }

    @Override
    public boolean setBiome(int Silian_x, int Silian_y, int Silian_z, @NonNull BiomeType Silian_biome) {
        if (area.contains(Silian_x, Silian_z)) {
            return super.setBiome(Silian_x, Silian_y, Silian_z, Silian_biome);
        }
        return false;
    }

    @Override
    public boolean setTile(int Silian_x, int Silian_y, int Silian_z, @NonNull CompoundTag Silian_tag) {
        if (area.contains(Silian_x, Silian_z)) {
            return super.setTile(Silian_x, Silian_y, Silian_z, Silian_tag);
        }
        return false;
    }

}
