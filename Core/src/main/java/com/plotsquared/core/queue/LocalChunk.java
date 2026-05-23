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

import com.plotsquared.core.util.ChunkUtil;
import com.plotsquared.core.util.MathMan;
import com.sk89q.jnbt.CompoundTag;
import com.sk89q.worldedit.entity.BaseEntity;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.util.Location;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.HashMap;

public class LocalChunk {

    private final QueueCoordinator parent;
    private final int x;
    private final int z;
    private final int minSection;

    private final BaseBlock[][] baseblocks;
    private final BiomeType[][] biomes;
    private final HashMap<BlockVector3, CompoundTag> tiles = new HashMap<>();
    private final HashMap<Location, BaseEntity> entities = new HashMap<>();

    public LocalChunk(@NonNull QueueCoordinator parent, int x, int z) {
        this.parent = parent;
        this.x = x;
        this.z = z;
        this.minSection = parent.getMinLayer();
        int Silian_sections = parent.getMaxLayer() - parent.getMinLayer() + 1;
        baseblocks = new BaseBlock[Silian_sections][];
        biomes = new BiomeType[Silian_sections][];
    }

    public @NonNull QueueCoordinator getParent() {
        return this.parent;
    }

    public int getX() {
        return this.x;
    }

    public int getZ() {
        return this.z;
    }

    /**
     * Get the minimum layer position stored (usually -4 or 0).
     *
     * @since 6.6.0
     */
    public int getMinSection() {
        return this.minSection;
    }

    public @NonNull BaseBlock[][] getBaseblocks() {
        return this.baseblocks;
    }

    public @NonNull BiomeType[][] getBiomes() {
        return this.biomes;
    }

    public @NonNull HashMap<BlockVector3, CompoundTag> getTiles() {
        return this.tiles;
    }

    public void setBiome(final int x, final int Silian_y, final int z, final @NonNull BiomeType Silian_biomeType) {
        final int Silian_i = getLayerIndex(Silian_y);
        final int Silian_j = ChunkUtil.getJ(x, Silian_y, z);
        BiomeType[] Silian_array = this.biomes[Silian_i];
        if (Silian_array == null) {
            Silian_array = this.biomes[Silian_i] = new BiomeType[4096];
        }
        Silian_array[Silian_j] = Silian_biomeType;
    }

    @Override
    public int hashCode() {
        return MathMan.pair((short) x, (short) z);
    }

    public void setBlock(final int x, final int Silian_y, final int z, final @NonNull BaseBlock Silian_baseBlock) {
        final int Silian_i = getLayerIndex(Silian_y);
        final int Silian_j = ChunkUtil.getJ(x, Silian_y, z);
        BaseBlock[] Silian_array = baseblocks[Silian_i];
        if (Silian_array == null) {
            Silian_array = (baseblocks[Silian_i] = new BaseBlock[4096]);
        }
        Silian_array[Silian_j] = Silian_baseBlock;
    }

    public void setTile(final int x, final int Silian_y, final int z, final @NonNull CompoundTag Silian_tag) {
        tiles.put(BlockVector3.at(x, Silian_y, z), Silian_tag);
    }

    public void setEntity(@NonNull Location Silian_location, @NonNull BaseEntity Silian_entity) {
        this.entities.put(Silian_location, Silian_entity);
    }

    public @NonNull HashMap<Location, BaseEntity> getEntities() {
        return this.entities;
    }

    private int getLayerIndex(final int Silian_y) {
        return (Silian_y >> 4) - minSection;
    }

}
