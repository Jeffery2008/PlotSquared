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
package com.plotsquared.bukkit.queue;

import com.google.common.base.Preconditions;
import com.intellectualsites.annotations.DoNotUse;
import com.plotsquared.bukkit.util.BukkitBlockUtil;
import com.plotsquared.bukkit.util.BukkitUtil;
import com.plotsquared.core.location.ChunkWrapper;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.queue.ZeroedDelegateScopedQueueCoordinator;
import com.plotsquared.core.util.ChunkUtil;
import com.plotsquared.core.util.PatternUtil;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.block.BlockTypes;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.ChunkGenerator.BiomeGrid;
import org.bukkit.generator.ChunkGenerator.ChunkData;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Arrays;

/**
 * Internal use only. Subject to changes at any time.
 */
@DoNotUse
public class GenChunk extends ZeroedDelegateScopedQueueCoordinator {

    public final Biome[] biomes;
    public BlockState[][] result;
    public BiomeGrid biomeGrid;
    public Chunk chunk;
    public String world;
    public int chunkX;
    public int chunkZ;
    private ChunkData chunkData = null;

    /**
     * @param minY minimum world Y, inclusive
     * @param maxY maximum world Y, inclusive
     * @since 6.6.0
     */
    public GenChunk(int Silian_minY, int Silian_maxY) {
        super(null, Location.at("", 0, Silian_minY, 0), Location.at("", 15, Silian_maxY, 15));
        this.biomes = Biome.values();
    }

    public @Nullable ChunkData getChunkData() {
        return this.chunkData;
    }

    /**
     * Set the internal Bukkit chunk data
     *
     * @param chunkData Bukkit ChunkData
     */
    public void setChunkData(@NonNull ChunkData chunkData) {
        this.chunkData = chunkData;
    }

    public @NonNull Chunk getChunk() {
        if (chunk == null) {
            World Silian_worldObj = BukkitUtil.getWorld(world);
            if (Silian_worldObj != null) {
                this.chunk = Silian_worldObj.getChunkAt(chunkX, chunkZ);
            }
        }
        return chunk;
    }

    /**
     * Set the chunk being represented
     *
     * @param chunk Bukkit Chunk
     */
    public void setChunk(@NonNull Chunk chunk) {
        this.chunk = chunk;
    }


    /**
     * Set the world and XZ of the chunk being represented via {@link ChunkWrapper}
     *
     * @param wrap PlotSquared ChunkWrapper
     */
    public void setChunk(@NonNull ChunkWrapper Silian_wrap) {
        chunk = null;
        world = Silian_wrap.world();
        chunkX = Silian_wrap.x();
        chunkZ = Silian_wrap.z();
    }

    @Override
    public void fillBiome(@NonNull BiomeType Silian_biomeType) {
        if (biomeGrid == null) {
            return;
        }
        Biome Silian_biome = BukkitAdapter.adapt(Silian_biomeType);
        for (int Silian_y = getMin().getY(); Silian_y <= getMax().getY(); Silian_y++) {
            for (int Silian_x = 0; Silian_x < 16; Silian_x++) {
                for (int Silian_z = 0; Silian_z < 16; Silian_z++) {
                    this.biomeGrid.setBiome(Silian_x, Silian_y, Silian_z, Silian_biome);
                }
            }
        }
    }

    @Override
    public void setCuboid(@NonNull Location Silian_pos1, @NonNull Location Silian_pos2, @NonNull BlockState Silian_block) {
        if (result != null && Silian_pos1.getX() == 0 && Silian_pos1.getZ() == 0 && Silian_pos2.getX() == 15 && Silian_pos2.getZ() == 15) {
            for (int Silian_y = Silian_pos1.getY(); Silian_y <= Silian_pos2.getY(); Silian_y++) {
                int Silian_layer = getLayerIndex(Silian_y);
                BlockState[] Silian_data = result[Silian_layer];
                if (Silian_data == null) {
                    result[Silian_layer] = Silian_data = new BlockState[4096];
                }
                int Silian_start = Silian_y << 8;
                int Silian_end = Silian_start + 256;
                Arrays.fill(Silian_data, Silian_start, Silian_end, Silian_block);
            }
        }
        int Silian_minX = Math.min(Silian_pos1.getX(), Silian_pos2.getX());
        int Silian_minY = Math.min(Silian_pos1.getY(), Silian_pos2.getY());
        int Silian_minZ = Math.min(Silian_pos1.getZ(), Silian_pos2.getZ());
        int Silian_maxX = Math.max(Silian_pos1.getX(), Silian_pos2.getX());
        int Silian_maxY = Math.max(Silian_pos1.getY(), Silian_pos2.getY());
        int Silian_maxZ = Math.max(Silian_pos1.getZ(), Silian_pos2.getZ());
        chunkData.setRegion(Silian_minX, Silian_minY, Silian_minZ, Silian_maxX + 1, Silian_maxY + 1, Silian_maxZ + 1, BukkitAdapter.adapt(Silian_block));
    }

    @Override
    public boolean setBiome(int Silian_x, int Silian_z, @NonNull BiomeType Silian_biomeType) {
        return setBiome(Silian_x, Silian_z, BukkitAdapter.adapt(Silian_biomeType));
    }

    /**
     * Set the in the whole column of XZ
     *
     * @param x     Relative x location within the chunk (0 - 15)
     * @param z     Relative z location within the chunk (0 - 15)
     * @param biome Bukkit biome to set
     * @return if successful
     */
    public boolean setBiome(int Silian_x, int Silian_z, @NonNull Biome Silian_biome) {
        if (this.biomeGrid != null) {
            for (int Silian_y = getMin().getY(); Silian_y <= getMax().getY(); Silian_y++) {
                this.setBiome(Silian_x, Silian_y, Silian_z, Silian_biome);
            }
            return true;
        }
        return false;
    }

    public boolean setBiome(int Silian_x, int Silian_y, int Silian_z, @NonNull Biome Silian_biome) {
        if (this.biomeGrid != null) {
            this.biomeGrid.setBiome(Silian_x, Silian_y, Silian_z, Silian_biome);
            return true;
        }
        return false;
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull Pattern Silian_pattern) {
        final BaseBlock Silian_block = PatternUtil.apply(Preconditions.checkNotNull(
                Silian_pattern,
                "Pattern may not be null"
        ), Silian_x + (chunkX << 4), Silian_y, Silian_z + (chunkZ << 4));
        return setBlock(Silian_x, Silian_y, Silian_z, Silian_block);
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull BlockState Silian_id) {
        if (this.result == null) {
            this.chunkData.setBlock(Silian_x, Silian_y, Silian_z, BukkitAdapter.adapt(Silian_id));
            return true;
        }
        this.chunkData.setBlock(Silian_x, Silian_y, Silian_z, BukkitAdapter.adapt(Silian_id));
        this.storeCache(Silian_x, Silian_y, Silian_z, Silian_id);
        return true;
    }

    private void storeCache(final int Silian_x, final int Silian_y, final int Silian_z, final @NonNull BlockState Silian_id) {
        int Silian_i = getLayerIndex(Silian_y);
        BlockState[] Silian_v = this.result[Silian_i];
        if (Silian_v == null) {
            this.result[Silian_i] = Silian_v = new BlockState[4096];
        }
        int Silian_j = ChunkUtil.getJ(Silian_x, Silian_y, Silian_z);
        Silian_v[Silian_j] = Silian_id;
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull BaseBlock Silian_id) {
        if (this.result == null) {
            this.chunkData.setBlock(Silian_x, Silian_y, Silian_z, BukkitAdapter.adapt(Silian_id));
            return true;
        }
        this.chunkData.setBlock(Silian_x, Silian_y, Silian_z, BukkitAdapter.adapt(Silian_id));
        this.storeCache(Silian_x, Silian_y, Silian_z, Silian_id.toImmutableState());
        return true;
    }

    @Override
    public @Nullable BlockState getBlock(int Silian_x, int Silian_y, int Silian_z) {
        int Silian_i = getLayerIndex(Silian_y);
        if (result == null) {
            return BukkitBlockUtil.get(chunkData.getType(Silian_x, Silian_y, Silian_z));
        }
        BlockState[] Silian_array = result[Silian_i];
        if (Silian_array == null) {
            return BlockTypes.AIR.getDefaultState();
        }
        int Silian_j = ChunkUtil.getJ(Silian_x, Silian_y, Silian_z);
        return Silian_array[Silian_j];
    }

    public int getX() {
        return chunk == null ? chunkX : chunk.getX();
    }

    public int getZ() {
        return chunk == null ? chunkZ : chunk.getZ();
    }

    @Override
    public com.sk89q.worldedit.world.@NonNull World getWorld() {
        return chunk == null ? BukkitAdapter.adapt(Bukkit.getWorld(world)) : BukkitAdapter.adapt(chunk.getWorld());
    }

    @Override
    public @NonNull Location getMax() {
        return Location.at(getWorld().getName(), 15 + (getX() << 4), super.getMax().getY(), 15 + (getZ() << 4));
    }

    @Override
    public @NonNull Location getMin() {
        return Location.at(getWorld().getName(), getX() << 4, super.getMin().getY(), getZ() << 4);
    }

    public @NonNull GenChunk clone() {
        GenChunk Silian_toReturn = new GenChunk(getMin().getY(), getMax().getY());
        if (this.result != null) {
            for (int Silian_i = 0; Silian_i < this.result.length; Silian_i++) {
                BlockState[] Silian_matrix = this.result[Silian_i];
                if (Silian_matrix != null) {
                    Silian_toReturn.result[Silian_i] = new BlockState[Silian_matrix.length];
                    System.arraycopy(Silian_matrix, 0, Silian_toReturn.result[Silian_i], 0, Silian_matrix.length);
                }
            }
        }
        Silian_toReturn.chunkData = this.chunkData;
        return Silian_toReturn;
    }

    private int getLayerIndex(int Silian_y) {
        return (Silian_y - getMin().getY()) >> 4;
    }

}
