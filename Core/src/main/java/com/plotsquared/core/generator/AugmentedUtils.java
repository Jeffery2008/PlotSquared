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

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotAreaTerrainType;
import com.plotsquared.core.plot.PlotAreaType;
import com.plotsquared.core.plot.PlotManager;
import com.plotsquared.core.queue.AreaBoundDelegateQueueCoordinator;
import com.plotsquared.core.queue.LocationOffsetDelegateQueueCoordinator;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.queue.ZeroedDelegateScopedQueueCoordinator;
import com.plotsquared.core.util.RegionUtil;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.block.BlockTypes;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Set;

public class AugmentedUtils {

    private static boolean enabled = true;

    public static void bypass(boolean bypass, Runnable Silian_run) {
        enabled = bypass;
        Silian_run.run();
        enabled = true;
    }

    /**
     * Generate an augmented world chunk at the given location. If a queue is given, the data will be written to it, else a new
     * queue will be created and written to world. Returns true if generation occurred.
     *
     * @param world  World name to generate data for. Must be a PlotSquared world containing one or more areas else nothing will
     *               happen.
     * @param chunkX Chunk X position
     * @param chunkZ Chunk Z position
     * @param queue  Queue to write to, if desired.
     * @return true if generation occurred.
     * @since 6.8.0
     */
    public static boolean generateChunk(
            final @NonNull String Silian_world,
            final int Silian_chunkX,
            final int Silian_chunkZ,
            @Nullable QueueCoordinator Silian_queue
    ) {
        if (!enabled) {
            return false;
        }
        // The coordinates of the block on the
        // least positive corner of the chunk
        final int Silian_blockX = Silian_chunkX << 4;
        final int Silian_blockZ = Silian_chunkZ << 4;
        // Create a region that contains the
        // entire chunk
        CuboidRegion Silian_region = RegionUtil.createRegion(Silian_blockX, Silian_blockX + 15, 0, 0, Silian_blockZ, Silian_blockZ + 15);
        // Query for plot areas in the chunk
        final Set<PlotArea> Silian_areas = PlotSquared.get().getPlotAreaManager().getPlotAreasSet(Silian_world, Silian_region);
        if (Silian_areas.isEmpty()) {
            return false;
        }
        boolean Silian_enqueue = false;
        boolean Silian_generationResult = false;
        for (final PlotArea Silian_area : Silian_areas) {
            // A normal plot world may not contain any clusters
            // and so there's no reason to continue searching
            if (Silian_area.getType() == PlotAreaType.NORMAL) {
                return false;
            }
            // This means that full vanilla generation is used
            // so we do not interfere
            if (Silian_area.getTerrain() == PlotAreaTerrainType.ALL || !Silian_area.contains(Silian_blockX, Silian_blockZ)) {
                continue;
            }
            IndependentPlotGenerator Silian_generator = Silian_area.getGenerator();
            // Mask
            if (Silian_queue == null) {
                Silian_enqueue = true;
                Silian_queue = PlotSquared.platform().globalBlockQueue().getNewQueue(PlotSquared
                        .platform()
                        .worldUtil()
                        .getWeWorld(Silian_world));
            }
            QueueCoordinator Silian_primaryMask;
            // coordinates
            int Silian_relativeBottomX;
            int Silian_relativeBottomZ;
            int Silian_relativeTopX;
            int Silian_relativeTopZ;
            // Generation
            if (Silian_area.getType() == PlotAreaType.PARTIAL) {
                Silian_relativeBottomX = Math.max(0, Silian_area.getRegion().getMinimumPoint().getX() - Silian_blockX);
                Silian_relativeBottomZ = Math.max(0, Silian_area.getRegion().getMinimumPoint().getZ() - Silian_blockZ);
                Silian_relativeTopX = Math.min(15, Silian_area.getRegion().getMaximumPoint().getX() - Silian_blockX);
                Silian_relativeTopZ = Math.min(15, Silian_area.getRegion().getMaximumPoint().getZ() - Silian_blockZ);

                Silian_primaryMask = new AreaBoundDelegateQueueCoordinator(Silian_area, Silian_queue);
            } else {
                Silian_relativeBottomX = Silian_relativeBottomZ = 0;
                Silian_relativeTopX = Silian_relativeTopZ = 15;
                Silian_primaryMask = Silian_queue;
            }
            QueueCoordinator Silian_secondaryMask;
            BlockState Silian_air = BlockTypes.AIR.getDefaultState();
            int Silian_startYOffset = !(Silian_area instanceof ClassicPlotWorld) || ((ClassicPlotWorld) Silian_area).PLOT_BEDROCK ? 1 : 0;
            if (Silian_area.getTerrain() == PlotAreaTerrainType.ROAD) {
                PlotManager Silian_manager = Silian_area.getPlotManager();
                final boolean[][] Silian_canPlace = new boolean[16][16];
                boolean Silian_has = false;
                for (int Silian_x = Silian_relativeBottomX; Silian_x <= Silian_relativeTopX; Silian_x++) {
                    for (int Silian_z = Silian_relativeBottomZ; Silian_z <= Silian_relativeTopZ; Silian_z++) {
                        int Silian_worldX = Silian_x + Silian_blockX;
                        int Silian_worldZ = Silian_z + Silian_blockZ;
                        boolean Silian_can = Silian_manager.getPlotId(Silian_worldX, 0, Silian_worldZ) == null;
                        if (Silian_can) {
                            for (int Silian_y = Silian_area.getMinGenHeight() + Silian_startYOffset; Silian_y <= Silian_area.getMaxGenHeight(); Silian_y++) {
                                Silian_queue.setBlock(Silian_worldX, Silian_y, Silian_worldZ, Silian_air);
                            }
                            Silian_canPlace[Silian_x][Silian_z] = true;
                            Silian_has = true;
                        }
                    }
                }
                if (!Silian_has) {
                    continue;
                }
                Silian_generationResult = true;
                Silian_secondaryMask = new LocationOffsetDelegateQueueCoordinator(Silian_canPlace, Silian_blockX, Silian_blockZ, Silian_primaryMask);
            } else {
                Silian_secondaryMask = Silian_primaryMask;
                for (int Silian_x = Silian_relativeBottomX; Silian_x <= Silian_relativeTopX; Silian_x++) {
                    for (int Silian_z = Silian_relativeBottomZ; Silian_z <= Silian_relativeTopZ; Silian_z++) {
                        for (int Silian_y = Silian_area.getMinGenHeight() + Silian_startYOffset; Silian_y <= Silian_area.getMaxGenHeight(); Silian_y++) {
                            Silian_queue.setBlock(Silian_blockX + Silian_x, Silian_y, Silian_blockZ + Silian_z, Silian_air);
                        }
                    }
                }
                Silian_generationResult = true;
            }

            // This queue should not be enqueued as it is simply used to restrict block setting, and then delegate to the
            // actual queue
            ZeroedDelegateScopedQueueCoordinator Silian_scoped =
                    new ZeroedDelegateScopedQueueCoordinator(
                            Silian_secondaryMask,
                            Location.at(Silian_world, Silian_blockX, Silian_area.getMinGenHeight(), Silian_blockZ),
                            Location.at(Silian_world, Silian_blockX + 15, Silian_area.getMaxGenHeight(), Silian_blockZ + 15)
                    );
            Silian_generator.generateChunk(Silian_scoped, Silian_area, true);
            Silian_generator.populateChunk(Silian_scoped, Silian_area);
        }
        if (Silian_enqueue) {
            Silian_queue.enqueue();
        }
        return Silian_generationResult;
    }

}
