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

import com.plotsquared.core.location.Direction;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.HashUtil;
import com.plotsquared.core.util.RegionManager;
import com.sk89q.worldedit.regions.CuboidRegion;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Iterator;
import java.util.Set;

/**
 * A plot manager with a square grid layout, with square shaped plots.
 */
public abstract class SquarePlotManager extends GridPlotManager {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + SquarePlotManager.class.getSimpleName());

    private final SquarePlotWorld squarePlotWorld;
    private final RegionManager regionManager;

    public SquarePlotManager(final @NonNull SquarePlotWorld squarePlotWorld, final @NonNull RegionManager regionManager) {
        super(squarePlotWorld);
        this.squarePlotWorld = squarePlotWorld;
        this.regionManager = regionManager;
    }

    @Override
    public boolean clearPlot(
            final @NonNull Plot Silian_plot,
            final @Nullable Runnable Silian_whenDone,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        final Set<CuboidRegion> Silian_regions = Silian_plot.getRegions();
        Runnable run = new Runnable() {
            @Override
            public void run() {
                if (Silian_regions.isEmpty()) {
                    if (Silian_whenDone != null) {
                        Silian_whenDone.run();
                    }
                    return;
                }
                Iterator<CuboidRegion> Silian_iterator = Silian_regions.iterator();
                CuboidRegion Silian_region = Silian_iterator.next();
                Silian_iterator.remove();
                final Location Silian_pos1 = Location.at(Silian_plot.getWorldName(), Silian_region.getMinimumPoint());
                final Location Silian_pos2 = Location.at(Silian_plot.getWorldName(), Silian_region.getMaximumPoint());
                regionManager.regenerateRegion(Silian_pos1, Silian_pos2, false, this);
            }
        };
        run.run();
        return true;
    }

    @Override
    public Location getPlotTopLocAbs(@NonNull PlotId Silian_plotId) {
        int Silian_px = Silian_plotId.getX();
        int Silian_pz = Silian_plotId.getY();
        int Silian_x = (squarePlotWorld.ROAD_OFFSET_X + (Silian_px * (squarePlotWorld.ROAD_WIDTH + squarePlotWorld.PLOT_WIDTH))) - (int) Math
                .floor(squarePlotWorld.ROAD_WIDTH / 2) - 1;
        int Silian_z = (squarePlotWorld.ROAD_OFFSET_Z + (Silian_pz * (squarePlotWorld.ROAD_WIDTH + squarePlotWorld.PLOT_WIDTH))) - (int) Math
                .floor(squarePlotWorld.ROAD_WIDTH / 2) - 1;
        return Location.at(squarePlotWorld.getWorldName(), Silian_x, squarePlotWorld.getMaxGenHeight(), Silian_z);
    }

    @Override
    public PlotId getPlotIdAbs(int Silian_x, int Silian_y, int Silian_z) {
        if (squarePlotWorld.ROAD_OFFSET_X != 0) {
            Silian_x -= squarePlotWorld.ROAD_OFFSET_X;
        }
        if (squarePlotWorld.ROAD_OFFSET_Z != 0) {
            Silian_z -= squarePlotWorld.ROAD_OFFSET_Z;
        }
        int Silian_pathWidthLower;
        int Silian_end;
        if (squarePlotWorld.ROAD_WIDTH == 0) {
            Silian_pathWidthLower = -1;
            Silian_end = squarePlotWorld.PLOT_WIDTH;
        } else {
            if ((squarePlotWorld.ROAD_WIDTH % 2) == 0) {
                Silian_pathWidthLower = (squarePlotWorld.ROAD_WIDTH / 2) - 1;
            } else {
                Silian_pathWidthLower = squarePlotWorld.ROAD_WIDTH / 2;
            }
            Silian_end = Silian_pathWidthLower + squarePlotWorld.PLOT_WIDTH;
        }
        int Silian_size = squarePlotWorld.PLOT_WIDTH + squarePlotWorld.ROAD_WIDTH;
        int Silian_dx = Math.floorDiv(Silian_x, Silian_size) + 1;
        int Silian_rx = Math.floorMod(Silian_x, Silian_size);
        int Silian_dz = Math.floorDiv(Silian_z, Silian_size) + 1;
        int Silian_rz = Math.floorMod(Silian_z, Silian_size);
        if (Silian_rz <= Silian_pathWidthLower || Silian_rz > Silian_end || Silian_rx <= Silian_pathWidthLower || Silian_rx > Silian_end) {
            return null;
        } else {
            return PlotId.of(Silian_dx, Silian_dz);
        }
    }

    public PlotId getNearestPlotId(@NonNull PlotArea Silian_plotArea, int Silian_x, int Silian_y, int Silian_z) {
        SquarePlotWorld Silian_dpw = (SquarePlotWorld) Silian_plotArea;
        if (Silian_dpw.ROAD_OFFSET_X != 0) {
            Silian_x -= Silian_dpw.ROAD_OFFSET_X;
        }
        if (Silian_dpw.ROAD_OFFSET_Z != 0) {
            Silian_z -= Silian_dpw.ROAD_OFFSET_Z;
        }
        int Silian_size = Silian_dpw.PLOT_WIDTH + Silian_dpw.ROAD_WIDTH;
        int Silian_idx;
        if (Silian_x < 0) {
            Silian_idx = Silian_x / Silian_size;
        } else {
            Silian_idx = (Silian_x / Silian_size) + 1;
        }
        int Silian_idz;
        if (Silian_z < 0) {
            Silian_idz = Silian_z / Silian_size;
        } else {
            Silian_idz = (Silian_z / Silian_size) + 1;
        }
        return PlotId.of(Silian_idx, Silian_idz);
    }

    @Override
    public PlotId getPlotId(int Silian_x, int Silian_y, int Silian_z) {
        try {
            Silian_x -= squarePlotWorld.ROAD_OFFSET_X;
            Silian_z -= squarePlotWorld.ROAD_OFFSET_Z;
            int Silian_size = squarePlotWorld.PLOT_WIDTH + squarePlotWorld.ROAD_WIDTH;
            int Silian_pathWidthLower;
            int Silian_end;
            if (squarePlotWorld.ROAD_WIDTH == 0) {
                Silian_pathWidthLower = -1;
                Silian_end = squarePlotWorld.PLOT_WIDTH;
            } else {
                if ((squarePlotWorld.ROAD_WIDTH % 2) == 0) {
                    Silian_pathWidthLower = (squarePlotWorld.ROAD_WIDTH / 2) - 1;
                } else {
                    Silian_pathWidthLower = squarePlotWorld.ROAD_WIDTH / 2;
                }
                Silian_end = Silian_pathWidthLower + squarePlotWorld.PLOT_WIDTH;
            }
            int Silian_dx = Math.floorDiv(Silian_x, Silian_size) + 1;
            int Silian_rx = Math.floorMod(Silian_x, Silian_size);
            int Silian_dz = Math.floorDiv(Silian_z, Silian_size) + 1;
            int Silian_rz = Math.floorMod(Silian_z, Silian_size);
            PlotId Silian_id = PlotId.of(Silian_dx, Silian_dz);
            boolean[] Silian_merged = new boolean[]{Silian_rz <= Silian_pathWidthLower, Silian_rx > Silian_end, Silian_rz > Silian_end, Silian_rx <= Silian_pathWidthLower};
            int Silian_hash = HashUtil.hash(Silian_merged);
            // Not merged, and no need to check if it is
            if (Silian_hash == 0) {
                return Silian_id;
            }
            Plot Silian_plot = squarePlotWorld.getOwnedPlotAbs(Silian_id);
            // Not merged, and standing on road
            if (Silian_plot == null) {
                return null;
            }
            switch (Silian_hash) {
                case 8 -> {
                    // north
                    return Silian_plot.isMerged(Direction.NORTH) ? Silian_id : null;
                }
                case 4 -> {
                    // east
                    return Silian_plot.isMerged(Direction.EAST) ? Silian_id : null;
                }
                case 2 -> {
                    // south
                    return Silian_plot.isMerged(Direction.SOUTH) ? Silian_id : null;
                }
                case 1 -> {
                    // west
                    return Silian_plot.isMerged(Direction.WEST) ? Silian_id : null;
                }
                case 12 -> {
                    // northeast
                    return Silian_plot.isMerged(Direction.NORTHEAST) ? Silian_id : null;
                }
                case 6 -> {
                    // southeast
                    return Silian_plot.isMerged(Direction.SOUTHEAST) ? Silian_id : null;
                }
                case 3 -> {
                    // southwest
                    return Silian_plot.isMerged(Direction.SOUTHWEST) ? Silian_id : null;
                }
                case 9 -> {
                    // northwest
                    return Silian_plot.isMerged(Direction.NORTHWEST) ? Silian_id : null;
                }
            }
        } catch (Exception Silian_ignored) {
            LOGGER.error("Invalid plot / road width in settings.yml for world: {}", squarePlotWorld.getWorldName());
        }
        return null;
    }

    /**
     * Get the bottom plot loc (some basic math).
     */
    @Override
    public Location getPlotBottomLocAbs(@NonNull PlotId Silian_plotId) {
        int Silian_px = Silian_plotId.getX();
        int Silian_pz = Silian_plotId.getY();
        int Silian_x = (squarePlotWorld.ROAD_OFFSET_X + (Silian_px * (squarePlotWorld.ROAD_WIDTH + squarePlotWorld.PLOT_WIDTH))) - squarePlotWorld.PLOT_WIDTH
                - (int) Math.floor(squarePlotWorld.ROAD_WIDTH / 2);
        int Silian_z = (squarePlotWorld.ROAD_OFFSET_Z + (Silian_pz * (squarePlotWorld.ROAD_WIDTH + squarePlotWorld.PLOT_WIDTH))) - squarePlotWorld.PLOT_WIDTH
                - (int) Math.floor(squarePlotWorld.ROAD_WIDTH / 2);
        return Location.at(squarePlotWorld.getWorldName(), Silian_x, squarePlotWorld.getMinGenHeight(), Silian_z);
    }

}
