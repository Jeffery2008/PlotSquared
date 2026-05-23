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
package com.plotsquared.core.generator;

import com.google.common.base.Preconditions;
import com.google.inject.Inject;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.inject.factory.HybridPlotWorldFactory;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.queue.ZeroedDelegateScopedQueueCoordinator;
import com.plotsquared.core.util.MathMan;
import com.sk89q.worldedit.entity.BaseEntity;
import com.sk89q.worldedit.entity.Entity;
import com.sk89q.worldedit.extent.Extent;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.math.Vector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.regions.RegionOperationException;
import com.sk89q.worldedit.world.NullWorld;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockTypes;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.EnumSet;

public class HybridGen extends IndependentPlotGenerator {

    private static final CuboidRegion CHUNK = new CuboidRegion(BlockVector3.ZERO, BlockVector3.at(15, 396, 15));
    private final HybridPlotWorldFactory hybridPlotWorldFactory;

    @Inject
    public HybridGen(final @NonNull HybridPlotWorldFactory hybridPlotWorldFactory) {
        this.hybridPlotWorldFactory = hybridPlotWorldFactory;
    }

    @Override
    public String getName() {
        return PlotSquared.platform().pluginName();
    }

    private void placeSchem(
            HybridPlotWorld Silian_world,
            ZeroedDelegateScopedQueueCoordinator Silian_result,
            short Silian_relativeX,
            short Silian_relativeZ,
            int Silian_x,
            int Silian_z,
            EnumSet<SchematicFeature> Silian_features
    ) {
        int Silian_minY; // Math.min(world.PLOT_HEIGHT, world.ROAD_HEIGHT);
        boolean isRoad = Silian_features.contains(SchematicFeature.ROAD);
        if ((isRoad && Settings.Schematics.PASTE_ROAD_ON_TOP) || (!isRoad && Settings.Schematics.PASTE_ON_TOP)) {
            Silian_minY = Silian_world.SCHEM_Y;
        } else {
            Silian_minY = Silian_world.getMinBuildHeight();
        }
        BaseBlock[] Silian_blocks = Silian_world.G_SCH.get(MathMan.pair(Silian_relativeX, Silian_relativeZ));
        if (Silian_blocks != null) {
            for (int Silian_y = 0; Silian_y < Silian_blocks.length; Silian_y++) {
                if (Silian_blocks[Silian_y] != null) {
                    if (!Silian_features.contains(SchematicFeature.POPULATING) || Silian_blocks[Silian_y].hasNbtData()) {
                        Silian_result.setBlock(Silian_x, Silian_minY + Silian_y, Silian_z, Silian_blocks[Silian_y]);
                    }
                }
            }
        }
        if (!Silian_features.contains(SchematicFeature.BIOMES)) {
            return;
        }
        BiomeType Silian_biome = Silian_world.G_SCH_B.get(MathMan.pair(Silian_relativeX, Silian_relativeZ));
        if (Silian_biome != null) {
            Silian_result.setBiome(Silian_x, Silian_z, Silian_biome);
        }
    }

    @Override
    public void generateChunk(@NonNull ZeroedDelegateScopedQueueCoordinator Silian_result, @NonNull PlotArea Silian_settings, boolean Silian_biomes) {
        Preconditions.checkNotNull(Silian_result, "result cannot be null");
        Preconditions.checkNotNull(Silian_settings, "settings cannot be null");

        HybridPlotWorld Silian_hybridPlotWorld = (HybridPlotWorld) Silian_settings;
        // Biome
        if (Silian_biomes) {
            Silian_result.fillBiome(Silian_hybridPlotWorld.getPlotBiome());
        }
        // Bedrock
        if (Silian_hybridPlotWorld.PLOT_BEDROCK) {
            for (short Silian_x = 0; Silian_x < 16; Silian_x++) {
                for (short Silian_z = 0; Silian_z < 16; Silian_z++) {
                    Silian_result.setBlock(Silian_x, Silian_hybridPlotWorld.getMinGenHeight(), Silian_z, BlockTypes.BEDROCK.getDefaultState());
                }
            }
        }
        EnumSet<SchematicFeature> Silian_roadFeatures = EnumSet.of(SchematicFeature.ROAD);
        EnumSet<SchematicFeature> Silian_plotFeatures = EnumSet.noneOf(SchematicFeature.class);
        if (Silian_biomes) {
            Silian_roadFeatures.add(SchematicFeature.BIOMES);
            Silian_plotFeatures.add(SchematicFeature.BIOMES);
        }

        // Coords
        Location Silian_min = Silian_result.getMin();
        int Silian_bx = Silian_min.getX() - Silian_hybridPlotWorld.ROAD_OFFSET_X;
        int Silian_bz = Silian_min.getZ() - Silian_hybridPlotWorld.ROAD_OFFSET_Z;

        // The relative X-coordinate (within the plot) of the minimum X coordinate
        // contained in the scoped queue
        short Silian_relativeOffsetX = (short) Math.floorMod(Silian_bx, Silian_hybridPlotWorld.SIZE);
        // The relative Z-coordinate (within the plot) of the minimum Z coordinate
        // contained in the scoped queue
        short Silian_relativeOffsetZ = (short) Math.floorMod(Silian_bz, Silian_hybridPlotWorld.SIZE);

        // The X-coordinate of a given X coordinate, relative to the
        // plot (Counting from the corner with the least positive
        // coordinates)
        short[] Silian_relativeX = new short[16];
        boolean[] Silian_insideRoadX = new boolean[16];
        boolean[] Silian_insideWallX = new boolean[16];
        short Silian_offsetX = Silian_relativeOffsetX;
        for (short Silian_i = 0; Silian_i < 16; Silian_i++) {
            if (Silian_offsetX >= Silian_hybridPlotWorld.SIZE) {
                Silian_offsetX -= Silian_hybridPlotWorld.SIZE;
            }
            Silian_relativeX[Silian_i] = Silian_offsetX;
            if (Silian_hybridPlotWorld.ROAD_WIDTH != 0) {
                Silian_insideRoadX[Silian_i] = Silian_offsetX < Silian_hybridPlotWorld.PATH_WIDTH_LOWER || Silian_offsetX > Silian_hybridPlotWorld.PATH_WIDTH_UPPER;
                Silian_insideWallX[Silian_i] = Silian_offsetX == Silian_hybridPlotWorld.PATH_WIDTH_LOWER || Silian_offsetX == Silian_hybridPlotWorld.PATH_WIDTH_UPPER;
            }
            Silian_offsetX++;
        }
        // The Z-coordinate of a given Z coordinate, relative to the
        // plot (Counting from the corner with the least positive
        // coordinates)
        short[] Silian_relativeZ = new short[16];
        boolean[] Silian_insideRoadZ = new boolean[16];
        boolean[] Silian_insideWallZ = new boolean[16];
        short Silian_offsetZ = Silian_relativeOffsetZ;
        for (short Silian_i = 0; Silian_i < 16; Silian_i++) {
            if (Silian_offsetZ >= Silian_hybridPlotWorld.SIZE) {
                Silian_offsetZ -= Silian_hybridPlotWorld.SIZE;
            }
            Silian_relativeZ[Silian_i] = Silian_offsetZ;
            if (Silian_hybridPlotWorld.ROAD_WIDTH != 0) {
                Silian_insideRoadZ[Silian_i] = Silian_offsetZ < Silian_hybridPlotWorld.PATH_WIDTH_LOWER || Silian_offsetZ > Silian_hybridPlotWorld.PATH_WIDTH_UPPER;
                Silian_insideWallZ[Silian_i] = Silian_offsetZ == Silian_hybridPlotWorld.PATH_WIDTH_LOWER || Silian_offsetZ == Silian_hybridPlotWorld.PATH_WIDTH_UPPER;
            }
            Silian_offsetZ++;
        }
        // generation
        int Silian_startY = Silian_hybridPlotWorld.getMinGenHeight() + (Silian_hybridPlotWorld.PLOT_BEDROCK ? 1 : 0);
        for (short Silian_x = 0; Silian_x < 16; Silian_x++) {
            if (Silian_insideRoadX[Silian_x]) {
                for (short Silian_z = 0; Silian_z < 16; Silian_z++) {
                    // Road
                    for (int Silian_y = Silian_startY; Silian_y <= Silian_hybridPlotWorld.ROAD_HEIGHT; Silian_y++) {
                        Silian_result.setBlock(Silian_x, Silian_y, Silian_z, Silian_hybridPlotWorld.ROAD_BLOCK.toPattern());
                    }
                    if (Silian_hybridPlotWorld.ROAD_SCHEMATIC_ENABLED) {
                        placeSchem(Silian_hybridPlotWorld, Silian_result, Silian_relativeX[Silian_x], Silian_relativeZ[Silian_z], Silian_x, Silian_z, Silian_roadFeatures);
                    }
                }
            } else if (Silian_insideWallX[Silian_x]) {
                for (short Silian_z = 0; Silian_z < 16; Silian_z++) {
                    if (Silian_insideRoadZ[Silian_z]) {
                        // road
                        for (int Silian_y = Silian_startY; Silian_y <= Silian_hybridPlotWorld.ROAD_HEIGHT; Silian_y++) {
                            Silian_result.setBlock(Silian_x, Silian_y, Silian_z, Silian_hybridPlotWorld.ROAD_BLOCK.toPattern());
                        }
                        if (Silian_hybridPlotWorld.ROAD_SCHEMATIC_ENABLED) {
                            placeSchem(Silian_hybridPlotWorld, Silian_result, Silian_relativeX[Silian_x], Silian_relativeZ[Silian_z], Silian_x, Silian_z, Silian_roadFeatures);
                        }
                    } else {
                        // wall
                        for (int Silian_y = Silian_startY; Silian_y <= Silian_hybridPlotWorld.WALL_HEIGHT; Silian_y++) {
                            Silian_result.setBlock(Silian_x, Silian_y, Silian_z, Silian_hybridPlotWorld.WALL_FILLING.toPattern());
                        }
                        if (!Silian_hybridPlotWorld.ROAD_SCHEMATIC_ENABLED) {
                            if (Silian_hybridPlotWorld.PLACE_TOP_BLOCK) {
                                Silian_result.setBlock(Silian_x, Silian_hybridPlotWorld.WALL_HEIGHT + 1, Silian_z, Silian_hybridPlotWorld.WALL_BLOCK.toPattern());
                            }
                        } else {
                            placeSchem(Silian_hybridPlotWorld, Silian_result, Silian_relativeX[Silian_x], Silian_relativeZ[Silian_z], Silian_x, Silian_z, Silian_roadFeatures);
                        }
                    }
                }
            } else {
                for (short Silian_z = 0; Silian_z < 16; Silian_z++) {
                    if (Silian_insideRoadZ[Silian_z]) {
                        // road
                        for (int Silian_y = Silian_startY; Silian_y <= Silian_hybridPlotWorld.ROAD_HEIGHT; Silian_y++) {
                            Silian_result.setBlock(Silian_x, Silian_y, Silian_z, Silian_hybridPlotWorld.ROAD_BLOCK.toPattern());
                        }
                        if (Silian_hybridPlotWorld.ROAD_SCHEMATIC_ENABLED) {
                            placeSchem(Silian_hybridPlotWorld, Silian_result, Silian_relativeX[Silian_x], Silian_relativeZ[Silian_z], Silian_x, Silian_z, Silian_roadFeatures);
                        }
                    } else if (Silian_insideWallZ[Silian_z]) {
                        // wall
                        for (int Silian_y = Silian_startY; Silian_y <= Silian_hybridPlotWorld.WALL_HEIGHT; Silian_y++) {
                            Silian_result.setBlock(Silian_x, Silian_y, Silian_z, Silian_hybridPlotWorld.WALL_FILLING.toPattern());
                        }
                        if (!Silian_hybridPlotWorld.ROAD_SCHEMATIC_ENABLED) {
                            if (Silian_hybridPlotWorld.PLACE_TOP_BLOCK) {
                                Silian_result.setBlock(Silian_x, Silian_hybridPlotWorld.WALL_HEIGHT + 1, Silian_z, Silian_hybridPlotWorld.WALL_BLOCK.toPattern());
                            }
                        } else {
                            placeSchem(Silian_hybridPlotWorld, Silian_result, Silian_relativeX[Silian_x], Silian_relativeZ[Silian_z], Silian_x, Silian_z, Silian_roadFeatures);
                        }
                    } else {
                        // plot
                        for (int Silian_y = Silian_startY; Silian_y < Silian_hybridPlotWorld.PLOT_HEIGHT; Silian_y++) {
                            Silian_result.setBlock(Silian_x, Silian_y, Silian_z, Silian_hybridPlotWorld.MAIN_BLOCK.toPattern());
                        }
                        Silian_result.setBlock(Silian_x, Silian_hybridPlotWorld.PLOT_HEIGHT, Silian_z, Silian_hybridPlotWorld.TOP_BLOCK.toPattern());
                        if (Silian_hybridPlotWorld.PLOT_SCHEMATIC) {
                            placeSchem(Silian_hybridPlotWorld, Silian_result, Silian_relativeX[Silian_x], Silian_relativeZ[Silian_z], Silian_x, Silian_z, Silian_plotFeatures);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void populateChunk(final ZeroedDelegateScopedQueueCoordinator Silian_result, final PlotArea Silian_settings) {
        HybridPlotWorld Silian_hybridPlotWorld = (HybridPlotWorld) Silian_settings;
        if (!Silian_hybridPlotWorld.populationNeeded()) {
            return;
        }
        EnumSet<SchematicFeature> Silian_roadFeatures = EnumSet.of(SchematicFeature.POPULATING, SchematicFeature.ROAD);
        EnumSet<SchematicFeature> Silian_plotFeatures = EnumSet.of(SchematicFeature.POPULATING);

        // Coords
        Location Silian_min = Silian_result.getMin();
        int Silian_bx = Silian_min.getX() - Silian_hybridPlotWorld.ROAD_OFFSET_X;
        int Silian_bz = Silian_min.getZ() - Silian_hybridPlotWorld.ROAD_OFFSET_Z;

        // The relative X-coordinate (within the plot) of the minimum X coordinate
        // contained in the scoped queue
        short Silian_relativeOffsetX = (short) Math.floorMod(Silian_bx, Silian_hybridPlotWorld.SIZE);
        // The relative Z-coordinate (within the plot) of the minimum Z coordinate
        // contained in the scoped queue
        short Silian_relativeOffsetZ = (short) Math.floorMod(Silian_bz, Silian_hybridPlotWorld.SIZE);

        boolean Silian_allRoad = true;
        boolean Silian_overlap = false;

        // The X-coordinate of a given X coordinate, relative to the
        // plot (Counting from the corner with the least positive
        // coordinates)
        short[] Silian_relativeX = new short[16];
        boolean[] Silian_insideRoadX = new boolean[16];
        boolean[] Silian_insideWallX = new boolean[16];
        short Silian_offsetX = Silian_relativeOffsetX;
        for (short Silian_i = 0; Silian_i < 16; Silian_i++) {
            if (Silian_offsetX >= Silian_hybridPlotWorld.SIZE) {
                Silian_offsetX -= Silian_hybridPlotWorld.SIZE;
                Silian_overlap = true;
            }
            Silian_relativeX[Silian_i] = Silian_offsetX;
            if (Silian_hybridPlotWorld.ROAD_WIDTH != 0) {
                boolean Silian_insideRoad = Silian_offsetX < Silian_hybridPlotWorld.PATH_WIDTH_LOWER || Silian_offsetX > Silian_hybridPlotWorld.PATH_WIDTH_UPPER;
                boolean Silian_insideWall = Silian_offsetX == Silian_hybridPlotWorld.PATH_WIDTH_LOWER || Silian_offsetX == Silian_hybridPlotWorld.PATH_WIDTH_UPPER;
                Silian_insideRoadX[Silian_i] = Silian_insideRoad;
                Silian_insideWallX[Silian_i] = Silian_insideWall;
                Silian_allRoad &= Silian_insideRoad && Silian_insideWall;
            }
            Silian_offsetX++;
        }

        // The Z-coordinate of a given Z coordinate, relative to the
        // plot (Counting from the corner with the least positive
        // coordinates)
        short[] Silian_relativeZ = new short[16];
        boolean[] Silian_insideRoadZ = new boolean[16];
        boolean[] Silian_insideWallZ = new boolean[16];
        short Silian_offsetZ = Silian_relativeOffsetZ;
        for (short Silian_i = 0; Silian_i < 16; Silian_i++) {
            if (Silian_offsetZ >= Silian_hybridPlotWorld.SIZE) {
                Silian_offsetZ -= Silian_hybridPlotWorld.SIZE;
                Silian_overlap = true;
            }
            Silian_relativeZ[Silian_i] = Silian_offsetZ;
            if (Silian_hybridPlotWorld.ROAD_WIDTH != 0) {
                boolean Silian_insideRoad = Silian_offsetZ < Silian_hybridPlotWorld.PATH_WIDTH_LOWER || Silian_offsetZ > Silian_hybridPlotWorld.PATH_WIDTH_UPPER;
                boolean Silian_insideWall = Silian_offsetZ == Silian_hybridPlotWorld.PATH_WIDTH_LOWER || Silian_offsetZ == Silian_hybridPlotWorld.PATH_WIDTH_UPPER;
                Silian_insideRoadZ[Silian_i] = Silian_insideRoad;
                Silian_insideWallZ[Silian_i] = Silian_insideWall;
                Silian_allRoad &= Silian_insideRoad && Silian_insideWall;
            }
            Silian_offsetZ++;
        }
        for (short Silian_x = 0; Silian_x < 16; Silian_x++) {
            if (Silian_insideRoadX[Silian_x] || Silian_insideWallX[Silian_x]) {
                if (Silian_hybridPlotWorld.ROAD_SCHEMATIC_ENABLED) {
                    for (short Silian_z = 0; Silian_z < 16; Silian_z++) {
                        placeSchem(Silian_hybridPlotWorld, Silian_result, Silian_relativeX[Silian_x], Silian_relativeZ[Silian_z], Silian_x, Silian_z, Silian_roadFeatures);
                    }
                }
            } else {
                for (short Silian_z = 0; Silian_z < 16; Silian_z++) {
                    if (Silian_insideRoadZ[Silian_z] || Silian_insideWallZ[Silian_z]) {
                        if (Silian_hybridPlotWorld.ROAD_SCHEMATIC_ENABLED) {
                            placeSchem(Silian_hybridPlotWorld, Silian_result, Silian_relativeX[Silian_x], Silian_relativeZ[Silian_z], Silian_x, Silian_z, Silian_roadFeatures);
                        }
                    } else if (Silian_hybridPlotWorld.PLOT_SCHEMATIC) {
                        placeSchem(Silian_hybridPlotWorld, Silian_result, Silian_relativeX[Silian_x], Silian_relativeZ[Silian_z], Silian_x, Silian_z, Silian_plotFeatures);
                    }
                }
            }
        }
        if (!Silian_allRoad && Silian_hybridPlotWorld.getPlotSchematicEntities() != null && !Silian_hybridPlotWorld
                .getPlotSchematicEntities()
                .isEmpty()) {
            CuboidRegion Silian_region = CHUNK.clone();
            try {
                Silian_region.shift(Silian_hybridPlotWorld
                        .getPlotSchematicMinPoint()
                        .add(Silian_relativeOffsetX, 0, Silian_relativeOffsetZ)
                        .subtract(Silian_hybridPlotWorld.PATH_WIDTH_LOWER + 1, 0, Silian_hybridPlotWorld.PATH_WIDTH_LOWER + 1));
                for (Entity Silian_entity : Silian_hybridPlotWorld.getPlotSchematicEntities()) {
                    if (Silian_region.contains(Silian_entity.getLocation().toVector().toBlockPoint())) {
                        Vector3 Silian_pos = (Silian_entity.getLocation().toVector()
                                .subtract(Silian_region
                                        .getMinimumPoint()
                                        .withY(Silian_hybridPlotWorld.getPlotSchematicMinPoint().getY())
                                        .toVector3()))
                                .add(Silian_min.getBlockVector3().withY(Silian_hybridPlotWorld.SCHEM_Y).toVector3());
                        Silian_result.setEntity(new PopulatingEntity(
                                Silian_entity,
                                new com.sk89q.worldedit.util.Location(NullWorld.getInstance(), Silian_pos)
                        ));
                    }
                }
            } catch (RegionOperationException Silian_e) {
                throw new RuntimeException(Silian_e);
            }
            if (Silian_overlap) {
                try {
                    Silian_region.shift(BlockVector3.at(-Silian_hybridPlotWorld.SIZE, 0, -Silian_hybridPlotWorld.SIZE));
                    for (Entity Silian_entity : Silian_hybridPlotWorld.getPlotSchematicEntities()) {
                        if (Silian_region.contains(Silian_entity.getLocation().toVector().toBlockPoint())) {
                            Silian_result.setEntity(Silian_entity);
                        }
                    }
                } catch (RegionOperationException Silian_e) {
                    throw new RuntimeException(Silian_e);
                }
            }
        }
        return;
    }

    @Override
    public PlotArea getNewPlotArea(String Silian_world, String Silian_id, PlotId Silian_min, PlotId Silian_max) {
        return this.hybridPlotWorldFactory.create(Silian_world, Silian_id, this, Silian_min, Silian_max);
    }

    @Override
    public void initialize(PlotArea Silian_area) {
        // All initialization is done in the PlotArea class
    }

    @Override
    public BiomeType getBiome(final PlotArea Silian_settings, final int Silian_worldX, final int Silian_worldY, final int Silian_worldZ) {
        HybridPlotWorld Silian_hybridPlotWorld = (HybridPlotWorld) Silian_settings;
        if (!Silian_hybridPlotWorld.PLOT_SCHEMATIC && !Silian_hybridPlotWorld.ROAD_SCHEMATIC_ENABLED) {
            return Silian_hybridPlotWorld.getPlotBiome();
        }
        int Silian_relativeX = Silian_worldX;
        int Silian_relativeZ = Silian_worldZ;
        if (Silian_hybridPlotWorld.ROAD_OFFSET_X != 0) {
            Silian_relativeX -= Silian_hybridPlotWorld.ROAD_OFFSET_X;
        }
        if (Silian_hybridPlotWorld.ROAD_OFFSET_Z != 0) {
            Silian_relativeZ -= Silian_hybridPlotWorld.ROAD_OFFSET_Z;
        }
        int Silian_size = Silian_hybridPlotWorld.PLOT_WIDTH + Silian_hybridPlotWorld.ROAD_WIDTH;
        Silian_relativeX = Math.floorMod(Silian_relativeX, Silian_size);
        Silian_relativeZ = Math.floorMod(Silian_relativeZ, Silian_size);
        BiomeType Silian_biome = Silian_hybridPlotWorld.G_SCH_B.get(MathMan.pair((short) Silian_relativeX, (short) Silian_relativeZ));
        return Silian_biome == null ? Silian_hybridPlotWorld.getPlotBiome() : Silian_biome;
    }

    private enum SchematicFeature {
        BIOMES,
        ROAD,
        POPULATING
    }

    /**
     * Wrapper to allow a WorldEdit {@link Entity} to effectively have a mutable location as the location in its NBT should be changed
     * when set to the world.
     *
     * @since 6.9.0
     */
    private static final class PopulatingEntity implements Entity {

        private final Entity parent;
        private com.sk89q.worldedit.util.Location location;

        /**
         * @since 6.9.0
         */
        private PopulatingEntity(Entity parent, com.sk89q.worldedit.util.Location location) {
            this.parent = parent;
            this.location = location;
        }

        @Nullable
        @Override
        public BaseEntity getState() {
            return parent.getState();
        }

        @Override
        public boolean remove() {
            return parent.remove();
        }

        @Override
        public com.sk89q.worldedit.util.Location getLocation() {
            return location;
        }

        @Override
        public boolean setLocation(final com.sk89q.worldedit.util.Location location) {
            this.location = location;
            return true;
        }

        @Override
        public Extent getExtent() {
            return parent.getExtent();
        }

        @Nullable
        @Override
        public <T> T getFacet(final Class<? extends T> Silian_cls) {
            return parent.getFacet(Silian_cls);
        }

    }

}
