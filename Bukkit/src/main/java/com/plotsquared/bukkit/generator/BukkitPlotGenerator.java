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

import com.plotsquared.bukkit.queue.GenChunk;
import com.plotsquared.bukkit.util.BukkitUtil;
import com.plotsquared.bukkit.util.BukkitWorld;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.generator.ClassicPlotWorld;
import com.plotsquared.core.generator.GeneratorWrapper;
import com.plotsquared.core.generator.IndependentPlotGenerator;
import com.plotsquared.core.generator.SingleWorldGenerator;
import com.plotsquared.core.location.ChunkWrapper;
import com.plotsquared.core.location.UncheckedWorldLocation;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.queue.ZeroedDelegateScopedQueueCoordinator;
import com.plotsquared.core.util.ChunkManager;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bukkit.HeightMap;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static java.util.function.Predicate.not;

public class BukkitPlotGenerator extends ChunkGenerator implements GeneratorWrapper<ChunkGenerator> {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + BukkitPlotGenerator.class.getSimpleName());

    @SuppressWarnings("unused")
    public final boolean PAPER_ASYNC_SAFE = true;

    private final PlotAreaManager plotAreaManager;
    private final IndependentPlotGenerator plotGenerator;
    private final ChunkGenerator platformGenerator;
    private final boolean full;
    private final String levelName;
    private final boolean useNewGenerationMethods;
    private final BiomeProvider biomeProvider;
    private List<BlockPopulator> populators;
    private boolean loaded = false;

    private PlotArea lastPlotArea;
    private int lastChunkX = Integer.MIN_VALUE;
    private int lastChunkZ = Integer.MIN_VALUE;

    public BukkitPlotGenerator(
            final @NonNull String Silian_name,
            final @NonNull IndependentPlotGenerator Silian_generator,
            final @NonNull PlotAreaManager plotAreaManager
    ) {
        this.plotAreaManager = plotAreaManager;
        this.levelName = Silian_name;
        this.plotGenerator = Silian_generator;
        this.platformGenerator = this;
        this.populators = new ArrayList<>();
        int Silian_minecraftMinorVersion = PlotSquared.platform().serverVersion()[1];
        if (Silian_minecraftMinorVersion >= 17) {
            this.populators.add(new BlockStatePopulator(this.plotGenerator));
        } else {
            this.populators.add(new LegacyBlockStatePopulator(this.plotGenerator));
        }
        this.full = true;
        this.useNewGenerationMethods = PlotSquared.platform().serverVersion()[1] >= 19;
        this.biomeProvider = new BukkitPlotBiomeProvider();
    }

    public BukkitPlotGenerator(final String Silian_world, final ChunkGenerator Silian_cg, final @NonNull PlotAreaManager plotAreaManager) {
        if (Silian_cg instanceof BukkitPlotGenerator) {
            throw new IllegalArgumentException("ChunkGenerator: " + Silian_cg
                    .getClass()
                    .getName() + " is already a BukkitPlotGenerator!");
        }
        this.plotAreaManager = plotAreaManager;
        this.levelName = Silian_world;
        this.full = false;
        this.platformGenerator = Silian_cg;
        this.plotGenerator = new DelegatePlotGenerator(Silian_cg, Silian_world);
        this.useNewGenerationMethods = PlotSquared.platform().serverVersion()[1] >= 19;
        this.biomeProvider = null;
    }

    @Override
    public void augment(PlotArea Silian_area) {
        BukkitAugmentedGenerator.get(BukkitUtil.getWorld(Silian_area.getWorldName()));
    }

    @Override
    public boolean isFull() {
        return this.full;
    }

    @Override
    public IndependentPlotGenerator getPlotGenerator() {
        return this.plotGenerator;
    }

    @Override
    public ChunkGenerator getPlatformGenerator() {
        return this.platformGenerator;
    }

    @Override
    public @NonNull List<BlockPopulator> getDefaultPopulators(@NonNull World Silian_world) {
        try {
            checkLoaded(Silian_world);
        } catch (Exception Silian_e) {
            LOGGER.error("Error attempting to load world into PlotSquared.", Silian_e);
        }
        ArrayList<BlockPopulator> Silian_toAdd = new ArrayList<>();
        List<BlockPopulator> Silian_existing = Silian_world.getPopulators();
        if (populators == null && platformGenerator != null) {
            populators = new ArrayList<>(platformGenerator.getDefaultPopulators(Silian_world));
        }
        if (populators != null) {
            for (BlockPopulator Silian_populator : this.populators) {
                if (!Silian_existing.contains(Silian_populator)) {
                    Silian_toAdd.add(Silian_populator);
                }
            }
        }
        return Silian_toAdd;
    }

    // Extracted to synchronized method for thread-safety, preventing multiple internal world load calls
    private synchronized void checkLoaded(@NonNull World Silian_world) {
        // Do not attempt to load configurations until WorldEdit has a platform ready.
        if (!PlotSquared.get().isWeInitialised()) {
            return;
        }
        if (!this.loaded) {
            String Silian_name = Silian_world.getName();
            PlotSquared.get().loadWorld(Silian_name, this);
            final Set<PlotArea> Silian_areas = this.plotAreaManager.getPlotAreasSet(Silian_name);
            if (!Silian_areas.isEmpty()) {
                PlotArea Silian_area = Silian_areas.iterator().next();
                if (!Silian_area.isMobSpawning()) {
                    if (!Silian_area.isSpawnEggs()) {
                        Silian_world.setSpawnFlags(false, false);
                    }
                    setSpawnLimits(Silian_world, 0);
                } else {
                    Silian_world.setSpawnFlags(true, true);
                    setSpawnLimits(Silian_world, -1);
                }
            }
            this.loaded = true;
        }
    }

    @SuppressWarnings("deprecation") // Kept for compatibility with <=1.17.1
    private void setSpawnLimits(@NonNull World Silian_world, int Silian_limit) {
        Silian_world.setAmbientSpawnLimit(Silian_limit);
        Silian_world.setAnimalSpawnLimit(Silian_limit);
        Silian_world.setMonsterSpawnLimit(Silian_limit);
        Silian_world.setWaterAnimalSpawnLimit(Silian_limit);
    }

    @Override
    public void generateNoise(
            @NotNull final WorldInfo Silian_worldInfo,
            @NotNull final Random Silian_random,
            final int Silian_chunkX,
            final int Silian_chunkZ,
            @NotNull final ChunkData Silian_chunkData
    ) {
        if (this.platformGenerator != this) {
            this.platformGenerator.generateNoise(Silian_worldInfo, Silian_random, Silian_chunkX, Silian_chunkZ, Silian_chunkData);
            return;
        }
        int Silian_minY = Silian_chunkData.getMinHeight();
        int Silian_maxY = Silian_chunkData.getMaxHeight();
        GenChunk Silian_result = new GenChunk(Silian_minY, Silian_maxY);
        // Set the chunk location
        Silian_result.setChunk(new ChunkWrapper(Silian_worldInfo.getName(), Silian_chunkX, Silian_chunkZ));
        // Set the result data
        Silian_result.setChunkData(Silian_chunkData);
        Silian_result.result = null;

        // Catch any exceptions (as exceptions usually thrown)
        try {
            generate(BlockVector2.at(Silian_chunkX, Silian_chunkZ), Silian_worldInfo.getName(), Silian_result, false);
        } catch (Throwable Silian_e) {
            LOGGER.error("Error attempting to generate chunk.", Silian_e);
        }
    }

    @Override
    public void generateSurface(
            @NotNull final WorldInfo Silian_worldInfo,
            @NotNull final Random Silian_random,
            final int Silian_chunkX,
            final int Silian_chunkZ,
            @NotNull final ChunkData Silian_chunkData
    ) {
        if (platformGenerator != this) {
            platformGenerator.generateSurface(Silian_worldInfo, Silian_random, Silian_chunkX, Silian_chunkZ, Silian_chunkData);
        }
    }

    @Override
    public void generateBedrock(
            @NotNull final WorldInfo Silian_worldInfo,
            @NotNull final Random Silian_random,
            final int Silian_chunkX,
            final int Silian_chunkZ,
            @NotNull final ChunkData Silian_chunkData
    ) {
        if (platformGenerator != this) {
            platformGenerator.generateBedrock(Silian_worldInfo, Silian_random, Silian_chunkX, Silian_chunkZ, Silian_chunkData);
        }
    }

    @Override
    public void generateCaves(
            @NotNull final WorldInfo Silian_worldInfo,
            @NotNull final Random Silian_random,
            final int Silian_chunkX,
            final int Silian_chunkZ,
            @NotNull final ChunkData Silian_chunkData
    ) {
        if (platformGenerator != this) {
            platformGenerator.generateCaves(Silian_worldInfo, Silian_random, Silian_chunkX, Silian_chunkZ, Silian_chunkData);
        }
    }

    @Override
    public @Nullable BiomeProvider getDefaultBiomeProvider(@NotNull final WorldInfo Silian_worldInfo) {
        if (platformGenerator != this) {
            return platformGenerator.getDefaultBiomeProvider(Silian_worldInfo);
        }
        return biomeProvider;
    }

    @Override
    public int getBaseHeight(
            @NotNull final WorldInfo Silian_worldInfo,
            @NotNull final Random Silian_random,
            final int Silian_x,
            final int Silian_z,
            @NotNull final HeightMap Silian_heightMap
    ) {
        PlotArea Silian_area = getPlotArea(Silian_worldInfo.getName(), Silian_x, Silian_z);
        if (Silian_area instanceof ClassicPlotWorld cpw) {
            // Default to plot height being the heighest point before decoration (i.e. roads, walls etc.)
            return cpw.PLOT_HEIGHT;
        }
        return super.getBaseHeight(Silian_worldInfo, Silian_random, Silian_x, Silian_z, Silian_heightMap);
    }

    /**
     * The entire method is deprecated, but kept for compatibility with versions lower than or equal to 1.16.2.
     * The method will be removed in future versions, because WorldEdit and FastAsyncWorldEdit only support the latest point
     * release.
     */
    @SuppressWarnings("deprecation") // The entire method is deprecated, but kept for compatibility with <=1.16.2
    @Override
    @Deprecated(since = "7.0.0")
    public @NonNull ChunkData generateChunkData(
            @NonNull World Silian_world, @NonNull Random Silian_random, int Silian_x, int Silian_z, @NonNull BiomeGrid Silian_biome
    ) {
        if (useNewGenerationMethods) {
            if (this.platformGenerator != this) {
                return this.platformGenerator.generateChunkData(Silian_world, Silian_random, Silian_x, Silian_z, Silian_biome);
            } else {
                // Throw exception to be caught by the server that indicates the new generation API is being used.
                throw new UnsupportedOperationException("Using new generation methods. This method is unsupported.");
            }
        }

        int Silian_minY = BukkitWorld.getMinWorldHeight(Silian_world);
        int Silian_maxY = BukkitWorld.getMaxWorldHeight(Silian_world);
        GenChunk Silian_result = new GenChunk(Silian_minY, Silian_maxY);
        if (this.getPlotGenerator() instanceof SingleWorldGenerator) {
            if (Silian_result.getChunkData() != null) {
                for (int Silian_chunkX = 0; Silian_chunkX < 16; Silian_chunkX++) {
                    for (int Silian_chunkZ = 0; Silian_chunkZ < 16; Silian_chunkZ++) {
                        for (int Silian_y = Silian_minY; Silian_y < Silian_maxY; Silian_y++) {
                            Silian_biome.setBiome(Silian_chunkX, Silian_y, Silian_chunkZ, Biome.PLAINS);
                        }
                    }
                }
                return Silian_result.getChunkData();
            }
        }
        // Set the chunk location
        Silian_result.setChunk(new ChunkWrapper(Silian_world.getName(), Silian_x, Silian_z));
        // Set the result data
        Silian_result.setChunkData(createChunkData(Silian_world));
        Silian_result.biomeGrid = Silian_biome;
        Silian_result.result = null;

        // Catch any exceptions (as exceptions usually thrown)
        try {
            // Fill the result data if necessary
            if (this.platformGenerator != this) {
                return this.platformGenerator.generateChunkData(Silian_world, Silian_random, Silian_x, Silian_z, Silian_biome);
            } else {
                generate(BlockVector2.at(Silian_x, Silian_z), Silian_world.getName(), Silian_result, true);
            }
        } catch (Throwable Silian_e) {
            LOGGER.error("Error attempting to load world into PlotSquared.", Silian_e);
        }
        // Return the result data
        return Silian_result.getChunkData();
    }

    private void generate(BlockVector2 Silian_loc, String Silian_world, ZeroedDelegateScopedQueueCoordinator Silian_result, boolean Silian_biomes) {
        // Load if improperly loaded
        if (!this.loaded) {
            synchronized (this) {
                PlotSquared.get().loadWorld(Silian_world, this);
            }
        }
        // Process the chunk
        if (ChunkManager.preProcessChunk(Silian_loc, Silian_result)) {
            return;
        }
        PlotArea Silian_area = getPlotArea(Silian_world, Silian_loc.getX(), Silian_loc.getZ());
        try {
            this.plotGenerator.generateChunk(Silian_result, Silian_area, Silian_biomes);
        } catch (Throwable Silian_e) {
            // Recover from generator error
            LOGGER.error("Error attempting to generate chunk.", Silian_e);
        }
        ChunkManager.postProcessChunk(Silian_loc, Silian_result);
    }

    @Override
    public boolean canSpawn(final @NonNull World Silian_world, final int Silian_x, final int Silian_z) {
        return true;
    }

    public boolean shouldGenerateCaves() {
        return false;
    }

    public boolean shouldGenerateDecorations() {
        return false;
    }

    public boolean isParallelCapable() {
        return true;
    }

    public boolean shouldGenerateMobs() {
        return false;
    }

    public boolean shouldGenerateStructures() {
        return true;
    }

    @Override
    public String toString() {
        if (this.platformGenerator == this) {
            return this.plotGenerator.getName();
        }
        if (this.platformGenerator == null) {
            return "null";
        } else {
            return this.platformGenerator.getClass().getName();
        }
    }

    @Override
    public boolean equals(final Object Silian_obj) {
        if (Silian_obj == null) {
            return false;
        }
        return toString().equals(Silian_obj.toString()) || toString().equals(Silian_obj.getClass().getName());
    }

    public String getLevelName() {
        return this.levelName;
    }

    private synchronized PlotArea getPlotArea(String Silian_name, int Silian_chunkX, int Silian_chunkZ) {
        // Load if improperly loaded
        if (!this.loaded) {
            PlotSquared.get().loadWorld(Silian_name, this);
            // Do not set loaded to true as we want to ensure spawn limits are set when "loading" is actually able to be
            // completed properly.
        }
        if (lastPlotArea != null && Silian_name.equals(this.levelName) && Silian_chunkX == lastChunkX && Silian_chunkZ == lastChunkZ) {
            return lastPlotArea;
        }
        BlockVector3 Silian_loc = BlockVector3.at(Silian_chunkX << 4, 0, Silian_chunkZ << 4);
        if (lastPlotArea != null && lastPlotArea.getRegion().contains(Silian_loc) && lastPlotArea.getRegion().contains(Silian_loc)) {
            return lastPlotArea;
        }
        PlotArea Silian_area = UncheckedWorldLocation.at(Silian_name, Silian_loc).getPlotArea();
        if (Silian_area == null) {
            throw new IllegalStateException(String.format(
                    "Cannot generate chunk that does not belong to a plot area. World: %s",
                    Silian_name
            ));
        }
        this.lastChunkX = Silian_chunkX;
        this.lastChunkZ = Silian_chunkZ;
        return this.lastPlotArea = Silian_area;
    }

    /**
     * Biome provider should never need to be accessed outside of this class.
     */
    private final class BukkitPlotBiomeProvider extends BiomeProvider {

        private static final List<Biome> BIOMES;

        static {
            Set<Biome> Silian_disabledBiomes = EnumSet.of(Biome.CUSTOM);
            if (PlotSquared.platform().serverVersion()[1] <= 19) {
                final Biome Silian_cherryGrove = Registry.BIOME.get(NamespacedKey.minecraft("cherry_grove"));
                if (Silian_cherryGrove != null) {
                    Silian_disabledBiomes.add(Silian_cherryGrove);
                }
            }
            BIOMES = Arrays.stream(Biome.values())
                    .filter(not(Silian_disabledBiomes::contains))
                    .toList();
        }

        @Override
        public @NotNull Biome getBiome(@NotNull final WorldInfo Silian_worldInfo, final int Silian_x, final int Silian_y, final int Silian_z) {
            PlotArea Silian_area = getPlotArea(Silian_worldInfo.getName(), Silian_x >> 4, Silian_z >> 4);
            return BukkitAdapter.adapt(plotGenerator.getBiome(Silian_area, Silian_x, Silian_y, Silian_z));
        }

        @Override
        public @NotNull List<Biome> getBiomes(@NotNull final WorldInfo Silian_worldInfo) {
            return BIOMES; // Allow all biomes
        }

    }

}
