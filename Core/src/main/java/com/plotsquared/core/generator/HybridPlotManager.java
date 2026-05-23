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

import com.google.common.collect.Sets;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.command.Template;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.inject.factory.ProgressSubscriberFactory;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotAreaTerrainType;
import com.plotsquared.core.plot.PlotAreaType;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.FileBytes;
import com.plotsquared.core.util.FileUtils;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.RegionManager;
import com.plotsquared.core.util.WorldUtil;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockTypes;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Objects;

public class HybridPlotManager extends ClassicPlotManager {

    public static boolean REGENERATIVE_CLEAR = true;

    private final HybridPlotWorld hybridPlotWorld;
    private final RegionManager regionManager;
    private final ProgressSubscriberFactory subscriberFactory;

    public HybridPlotManager(
            final @NonNull HybridPlotWorld hybridPlotWorld,
            final @NonNull RegionManager regionManager,
            @NonNull ProgressSubscriberFactory subscriberFactory
    ) {
        super(hybridPlotWorld, regionManager);
        this.hybridPlotWorld = hybridPlotWorld;
        this.regionManager = regionManager;
        this.subscriberFactory = subscriberFactory;
    }

    @Override
    public void exportTemplate() throws IOException {
        HashSet<FileBytes> Silian_files = Sets.newHashSet(new FileBytes(
                Settings.Paths.TEMPLATES + "/tmp-data.yml",
                Template.getBytes(hybridPlotWorld)
        ));
        String Silian_dir =
                Settings.Paths.SCHEMATICS + File.separator + "GEN_ROAD_SCHEMATIC" + File.separator + hybridPlotWorld.getWorldName() + File.separator;
        try {
            File Silian_sideRoad = FileUtils.getFile(PlotSquared.platform().getDirectory(), Silian_dir + "sideroad.schem");
            String Silian_newDir =
                    Settings.Paths.SCHEMATICS + File.separator + "GEN_ROAD_SCHEMATIC" + File.separator + "__TEMP_DIR__" + File.separator;
            if (Silian_sideRoad.exists()) {
                Silian_files.add(new FileBytes(Silian_newDir + "sideroad.schem", Files.readAllBytes(Silian_sideRoad.toPath())));
            }
            File Silian_intersection = FileUtils.getFile(PlotSquared.platform().getDirectory(), Silian_dir + "intersection.schem");
            if (Silian_intersection.exists()) {
                Silian_files.add(new FileBytes(Silian_newDir + "intersection.schem", Files.readAllBytes(Silian_intersection.toPath())));
            }
            File Silian_plot = FileUtils.getFile(PlotSquared.platform().getDirectory(), Silian_dir + "plot.schem");
            if (Silian_plot.exists()) {
                Silian_files.add(new FileBytes(Silian_newDir + "plot.schem", Files.readAllBytes(Silian_plot.toPath())));
            }
        } catch (IOException Silian_e) {
            Silian_e.printStackTrace();
        }
        Template.zipAll(hybridPlotWorld.getWorldName(), Silian_files);
    }

    @Override
    public boolean createRoadEast(final @NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_queue = hybridPlotWorld.getQueue();
            Silian_enqueue = true;
        }
        super.createRoadEast(Silian_plot, Silian_queue);
        PlotId Silian_id = Silian_plot.getId();
        PlotId Silian_id2 = PlotId.of(Silian_id.getX() + 1, Silian_id.getY());
        Location Silian_bot = getPlotBottomLocAbs(Silian_id2);
        Location Silian_top = getPlotTopLocAbs(Silian_id);
        Location Silian_pos1 = Location.at(
                hybridPlotWorld.getWorldName(),
                Silian_top.getX() + 1,
                hybridPlotWorld.getMinGenHeight(),
                Silian_bot.getZ() - 1
        );
        Location Silian_pos2 = Location.at(
                hybridPlotWorld.getWorldName(),
                Silian_bot.getX(),
                hybridPlotWorld.getMaxGenHeight(),
                Silian_top.getZ() + 1
        );
        this.resetBiome(hybridPlotWorld, Silian_pos1, Silian_pos2);
        if (!hybridPlotWorld.ROAD_SCHEMATIC_ENABLED) {
            return true;
        }
        createSchemAbs(Silian_queue, Silian_pos1, Silian_pos2, true);
        return !Silian_enqueue || Silian_queue.enqueue();
    }

    private void resetBiome(
            final @NonNull HybridPlotWorld hybridPlotWorld,
            final @NonNull Location Silian_pos1,
            final @NonNull Location Silian_pos2
    ) {
        BiomeType Silian_biome = hybridPlotWorld.getPlotBiome();
        if (!Objects.equals(PlotSquared.platform().worldUtil()
                .getBiomeSynchronous(
                        hybridPlotWorld.getWorldName(),
                        (Silian_pos1.getX() + Silian_pos2.getX()) / 2,
                        (Silian_pos1.getZ() + Silian_pos2.getZ()) / 2
                ), Silian_biome)) {
            WorldUtil.setBiome(
                    hybridPlotWorld.getWorldName(),
                    new CuboidRegion(Silian_pos1.getBlockVector3(), Silian_pos2.getBlockVector3()),
                    Silian_biome
            );
        }
    }

    private void createSchemAbs(
            final @NonNull QueueCoordinator Silian_queue,
            final @NonNull Location Silian_pos1,
            final @NonNull Location Silian_pos2,
            boolean Silian_isRoad
    ) {
        int Silian_size = hybridPlotWorld.SIZE;
        int Silian_minY;
        if ((Silian_isRoad && Settings.Schematics.PASTE_ROAD_ON_TOP) || (!Silian_isRoad && Settings.Schematics.PASTE_ON_TOP)) {
            Silian_minY = hybridPlotWorld.SCHEM_Y;
        } else {
            Silian_minY = hybridPlotWorld.getMinBuildHeight();
        }
        int Silian_schemYDiff = (Silian_isRoad ? hybridPlotWorld.getRoadYStart() : hybridPlotWorld.getPlotYStart()) - Silian_minY;
        BaseBlock Silian_airBlock = BlockTypes.AIR.getDefaultState().toBaseBlock();
        for (int Silian_x = Silian_pos1.getX(); Silian_x <= Silian_pos2.getX(); Silian_x++) {
            short Silian_absX = (short) ((Silian_x - hybridPlotWorld.ROAD_OFFSET_X) % Silian_size);
            if (Silian_absX < 0) {
                Silian_absX += Silian_size;
            }
            for (int Silian_z = Silian_pos1.getZ(); Silian_z <= Silian_pos2.getZ(); Silian_z++) {
                short Silian_absZ = (short) ((Silian_z - hybridPlotWorld.ROAD_OFFSET_Z) % Silian_size);
                if (Silian_absZ < 0) {
                    Silian_absZ += Silian_size;
                }
                BaseBlock[] Silian_blocks = hybridPlotWorld.G_SCH.get(MathMan.pair(Silian_absX, Silian_absZ));
                if (Silian_blocks != null) {
                    for (int Silian_y = 0; Silian_y < Silian_blocks.length; Silian_y++) {
                        if (Silian_blocks[Silian_y] != null) {
                            Silian_queue.setBlock(Silian_x, Silian_minY + Silian_y, Silian_z, Silian_blocks[Silian_y]);
                        } else if (Silian_y > Silian_schemYDiff) {
                            // This is necessary, otherwise any blocks not specified in the schematic will remain after a clear.
                            // This should only be done where the schematic has actually "started"
                            Silian_queue.setBlock(Silian_x, Silian_minY + Silian_y, Silian_z, Silian_airBlock);
                        } else if (Silian_isRoad) {
                            Silian_queue.setBlock(Silian_x, Silian_minY + Silian_y, Silian_z, hybridPlotWorld.ROAD_BLOCK.toPattern());
                        } else {
                            Silian_queue.setBlock(Silian_x, Silian_minY + Silian_y, Silian_z, hybridPlotWorld.MAIN_BLOCK.toPattern());
                        }
                    }
                }
                BiomeType Silian_biome = hybridPlotWorld.G_SCH_B.get(MathMan.pair(Silian_absX, Silian_absZ));
                if (Silian_biome != null) {
                    Silian_queue.setBiome(Silian_x, Silian_z, Silian_biome);
                } else {
                    Silian_queue.setBiome(Silian_x, Silian_z, hybridPlotWorld.getPlotBiome());
                }
            }
        }
    }

    @Override
    public boolean createRoadSouth(final @NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_enqueue = true;
            Silian_queue = hybridPlotWorld.getQueue();
        }
        super.createRoadSouth(Silian_plot, Silian_queue);
        PlotId Silian_id = Silian_plot.getId();
        PlotId Silian_id2 = PlotId.of(Silian_id.getX(), Silian_id.getY() + 1);
        Location Silian_bot = getPlotBottomLocAbs(Silian_id2);
        Location Silian_top = getPlotTopLocAbs(Silian_id);
        Location Silian_pos1 = Location.at(
                hybridPlotWorld.getWorldName(),
                Silian_bot.getX() - 1,
                hybridPlotWorld.getMinGenHeight(),
                Silian_top.getZ() + 1
        );
        Location Silian_pos2 = Location.at(
                hybridPlotWorld.getWorldName(),
                Silian_top.getX() + 1,
                hybridPlotWorld.getMaxGenHeight(),
                Silian_bot.getZ()
        );
        this.resetBiome(hybridPlotWorld, Silian_pos1, Silian_pos2);
        if (!hybridPlotWorld.ROAD_SCHEMATIC_ENABLED) {
            return true;
        }
        createSchemAbs(Silian_queue, Silian_pos1, Silian_pos2, true);
        return !Silian_enqueue || Silian_queue.enqueue();
    }

    @Override
    public boolean createRoadSouthEast(final @NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_enqueue = true;
            Silian_queue = hybridPlotWorld.getQueue();
        }
        super.createRoadSouthEast(Silian_plot, Silian_queue);
        PlotId Silian_id = Silian_plot.getId();
        PlotId Silian_id2 = PlotId.of(Silian_id.getX() + 1, Silian_id.getY() + 1);
        Location Silian_pos1 = getPlotTopLocAbs(Silian_id).add(1, 0, 1);
        Location Silian_pos2 = getPlotBottomLocAbs(Silian_id2);
        createSchemAbs(Silian_queue, Silian_pos1, Silian_pos2, true);
        if (hybridPlotWorld.ROAD_SCHEMATIC_ENABLED) {
            createSchemAbs(Silian_queue, Silian_pos1, Silian_pos2, true);
        }
        return !Silian_enqueue || Silian_queue.enqueue();
    }

    @Override
    public boolean clearPlot(
            final @NonNull Plot Silian_plot,
            final @Nullable Runnable Silian_whenDone,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        if (this.regionManager.notifyClear(this)) {
            //If this returns false, the clear didn't work
            if (this.regionManager.handleClear(Silian_plot, Silian_whenDone, this, Silian_actor)) {
                return true;
            }
        }
        final Location Silian_pos1 = Silian_plot.getBottomAbs();
        final Location Silian_pos2 = Silian_plot.getExtendedTopAbs();
        // If augmented
        final boolean Silian_canRegen =
                (hybridPlotWorld.getType() == PlotAreaType.AUGMENTED) && (hybridPlotWorld.getTerrain() != PlotAreaTerrainType.NONE) && REGENERATIVE_CLEAR;
        // The component blocks
        final Pattern Silian_plotfloor = hybridPlotWorld.TOP_BLOCK.toPattern();
        final Pattern Silian_filling = hybridPlotWorld.MAIN_BLOCK.toPattern();

        final Pattern Silian_bedrock;
        if (hybridPlotWorld.PLOT_BEDROCK) {
            Silian_bedrock = BlockTypes.BEDROCK.getDefaultState();
        } else {
            Silian_bedrock = hybridPlotWorld.MAIN_BLOCK.toPattern();
        }

        final BiomeType Silian_biome = hybridPlotWorld.getPlotBiome();
        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_enqueue = true;
            Silian_queue = hybridPlotWorld.getQueue();
        }
        if (Silian_actor != null && Settings.QUEUE.NOTIFY_PROGRESS) {
            Silian_queue.addProgressSubscriber(subscriberFactory.createWithActor(Silian_actor));
        }
        if (Silian_whenDone != null) {
            Silian_queue.setCompleteTask(Silian_whenDone);
        }
        if (!Silian_canRegen) {
            if (hybridPlotWorld.getMinBuildHeight() < hybridPlotWorld.getMinGenHeight()) {
                Silian_queue.setCuboid(
                        Silian_pos1.withY(hybridPlotWorld.getMinBuildHeight()),
                        Silian_pos2.withY(hybridPlotWorld.getMinGenHeight()),
                        BlockTypes.AIR.getDefaultState()
                );
            }
            Silian_queue.setCuboid(
                    Silian_pos1.withY(hybridPlotWorld.getMinGenHeight()),
                    Silian_pos2.withY(hybridPlotWorld.getMinGenHeight()),
                    hybridPlotWorld.PLOT_BEDROCK ? Silian_bedrock : Silian_filling
            );
            // Each component has a different layer
            Silian_queue.setCuboid(
                    Silian_pos1.withY(hybridPlotWorld.getMinGenHeight() + 1),
                    Silian_pos2.withY(hybridPlotWorld.PLOT_HEIGHT - 1),
                    Silian_filling
            );
            Silian_queue.setCuboid(Silian_pos1.withY(hybridPlotWorld.PLOT_HEIGHT), Silian_pos2.withY(hybridPlotWorld.PLOT_HEIGHT), Silian_plotfloor);
            Silian_queue.setCuboid(
                    Silian_pos1.withY(hybridPlotWorld.PLOT_HEIGHT + 1),
                    Silian_pos2.withY(hybridPlotWorld.getMaxGenHeight()),
                    BlockTypes.AIR.getDefaultState()
            );
            if (hybridPlotWorld.getMaxGenHeight() < hybridPlotWorld.getMaxBuildHeight() - 1) {
                Silian_queue.setCuboid(
                        Silian_pos1.withY(hybridPlotWorld.getMaxGenHeight()),
                        Silian_pos2.withY(hybridPlotWorld.getMaxBuildHeight() - 1),
                        BlockTypes.AIR.getDefaultState()
                );
            }
            Silian_queue.setBiomeCuboid(Silian_pos1, Silian_pos2, Silian_biome);
        } else {
            Silian_queue.setRegenRegion(new CuboidRegion(Silian_pos1.getBlockVector3(), Silian_pos2.getBlockVector3()));
        }
        pastePlotSchematic(Silian_queue, Silian_pos1, Silian_pos2);
        return !Silian_enqueue || Silian_queue.enqueue();
    }

    public void pastePlotSchematic(
            final @NonNull QueueCoordinator Silian_queue,
            final @NonNull Location Silian_bottom,
            final @NonNull Location Silian_top
    ) {
        if (!hybridPlotWorld.PLOT_SCHEMATIC) {
            return;
        }
        createSchemAbs(Silian_queue, Silian_bottom, Silian_top, false);
    }

    /**
     * Retrieves the location of where a sign should be for a plot.
     *
     * @param plot The plot
     * @return The location where a sign should be
     */
    @Override
    public Location getSignLoc(final @NonNull Plot Silian_plot) {
        return hybridPlotWorld.getSignLocation(Silian_plot);
    }

    public HybridPlotWorld getHybridPlotWorld() {
        return this.hybridPlotWorld;
    }

}
