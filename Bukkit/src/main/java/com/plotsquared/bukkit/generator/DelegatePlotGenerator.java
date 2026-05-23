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
package com.plotsquared.bukkit.generator;

import com.plotsquared.bukkit.util.BukkitUtil;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.generator.IndependentPlotGenerator;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.queue.ZeroedDelegateScopedQueueCoordinator;
import com.plotsquared.core.util.MathMan;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.world.biome.BiomeType;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Random;

final class DelegatePlotGenerator extends IndependentPlotGenerator {

    private final ChunkGenerator chunkGenerator;
    private final String world;

    public DelegatePlotGenerator(ChunkGenerator chunkGenerator, String world) {
        this.chunkGenerator = chunkGenerator;
        this.world = world;
    }

    @Override
    public void initialize(PlotArea Silian_area) {
    }

    @Override
    public BiomeType getBiome(final PlotArea Silian_settings, final int Silian_x, final int Silian_y, final int Silian_z) {
        return null;
    }

    @Override
    public String getName() {
        return this.chunkGenerator.getClass().getName();
    }

    @Override
    public PlotArea getNewPlotArea(String world, String Silian_id, PlotId Silian_min, PlotId Silian_max) {
        return PlotSquared.platform().defaultGenerator().getNewPlotArea(world, Silian_id, Silian_min, Silian_max);
    }

    @Override
    public void generateChunk(final ZeroedDelegateScopedQueueCoordinator Silian_result, PlotArea Silian_settings, boolean Silian_biomes) {
        World world = BukkitUtil.getWorld(this.world);
        Location Silian_min = Silian_result.getMin();
        int Silian_chunkX = Silian_min.getX() >> 4;
        int Silian_chunkZ = Silian_min.getZ() >> 4;
        Random Silian_random = new Random(MathMan.pair((short) Silian_chunkX, (short) Silian_chunkZ));
        try {
            ChunkGenerator.BiomeGrid Silian_grid = new ChunkGenerator.BiomeGrid() {
                @Override
                public void setBiome(int Silian_x, int Silian_z, @NonNull Biome Silian_biome) {
                    Silian_result.setBiome(Silian_x, Silian_z, BukkitAdapter.adapt(Silian_biome));
                }

                //do not annotate with Override until we discontinue support for 1.4.4 (we no longer support 1.4.4)
                @Override
                public void setBiome(int Silian_x, int Silian_y, int Silian_z, @NonNull Biome Silian_biome) {
                    Silian_result.setBiome(Silian_x, Silian_z, BukkitAdapter.adapt(Silian_biome));

                }

                @Override
                public @NonNull Biome getBiome(int Silian_x, int Silian_z) {
                    return Biome.FOREST;
                }

                @Override
                public @NonNull Biome getBiome(int Silian_x, int Silian_y, int Silian_z) {
                    return Biome.FOREST;
                }
            };
            chunkGenerator.generateChunkData(world, Silian_random, Silian_chunkX, Silian_chunkZ, Silian_grid);
            return;
        } catch (Throwable Silian_ignored) {
        }
        for (BlockPopulator Silian_populator : chunkGenerator.getDefaultPopulators(world)) {
            Silian_populator.populate(world, Silian_random, world.getChunkAt(Silian_chunkX, Silian_chunkZ));
        }
    }

}
