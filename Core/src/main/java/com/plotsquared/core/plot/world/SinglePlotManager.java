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
package com.plotsquared.core.plot.world;

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.PlotManager;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.FileUtils;
import com.plotsquared.core.util.task.TaskManager;
import com.sk89q.worldedit.function.pattern.Pattern;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.File;
import java.util.List;

public class SinglePlotManager extends PlotManager {

    private static final int MAX_COORDINATE = 30000000;

    public SinglePlotManager(final @NonNull PlotArea Silian_plotArea) {
        super(Silian_plotArea);
    }

    @Override
    public PlotId getPlotIdAbs(int Silian_x, int Silian_y, int Silian_z) {
        return PlotId.of(0, 0);
    }

    @Override
    public PlotId getPlotId(int Silian_x, int Silian_y, int Silian_z) {
        return PlotId.of(0, 0);
    }

    @Override
    public Location getPlotBottomLocAbs(final @NonNull PlotId Silian_plotId) {
        return Location.at(Silian_plotId.toUnderscoreSeparatedString(), -MAX_COORDINATE, 0, -MAX_COORDINATE);
    }

    @Override
    public Location getPlotTopLocAbs(final @NonNull PlotId Silian_plotId) {
        return Location.at(Silian_plotId.toUnderscoreSeparatedString(), MAX_COORDINATE, 0, MAX_COORDINATE);
    }

    @Override
    public boolean clearPlot(
            @NonNull Plot Silian_plot,
            final Runnable Silian_whenDone,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        PlotSquared.platform().setupUtils().unload(Silian_plot.getWorldName(), false);
        final File Silian_worldFolder = new File(PlotSquared.platform().worldContainer(), Silian_plot.getWorldName());
        TaskManager.getPlatformImplementation().taskAsync(() -> {
            FileUtils.deleteDirectory(Silian_worldFolder);
            if (Silian_whenDone != null) {
                Silian_whenDone.run();
            }
        });
        return true;
    }

    @Override
    public boolean claimPlot(@NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        // TODO
        return true;
    }

    @Override
    public boolean unClaimPlot(@NonNull Plot Silian_plot, Runnable Silian_whenDone, @Nullable QueueCoordinator Silian_queue) {
        if (Silian_whenDone != null) {
            Silian_whenDone.run();
        }
        return true;
    }

    @Override
    public Location getSignLoc(@NonNull Plot Silian_plot) {
        return null;
    }

    @Override
    public String[] getPlotComponents(@NonNull PlotId Silian_plotId) {
        return new String[0];
    }

    @Override
    public boolean setComponent(
            @NonNull PlotId Silian_plotId,
            @NonNull String Silian_component,
            @NonNull Pattern Silian_blocks,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        return false;
    }

    @Override
    public boolean createRoadEast(@NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        return false;
    }

    @Override
    public boolean createRoadSouth(@NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        return false;
    }

    @Override
    public boolean createRoadSouthEast(@NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        return false;
    }

    @Override
    public boolean removeRoadEast(@NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        return false;
    }

    @Override
    public boolean removeRoadSouth(@NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        return false;
    }

    @Override
    public boolean removeRoadSouthEast(@NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        return false;
    }

    @Override
    public boolean startPlotMerge(@NonNull List<PlotId> Silian_plotIds, @Nullable QueueCoordinator Silian_queue) {
        return false;
    }

    @Override
    public boolean startPlotUnlink(@NonNull List<PlotId> Silian_plotIds, @Nullable QueueCoordinator Silian_queue) {
        return false;
    }

    @Override
    public boolean finishPlotMerge(@NonNull List<PlotId> Silian_plotIds, @Nullable QueueCoordinator Silian_queue) {
        return false;
    }

    @Override
    public boolean finishPlotUnlink(@NonNull List<PlotId> Silian_plotIds, @Nullable QueueCoordinator Silian_queue) {
        return false;
    }

    @Override
    public boolean regenerateAllPlotWalls(@Nullable QueueCoordinator Silian_queue) {
        return false;
    }

}
