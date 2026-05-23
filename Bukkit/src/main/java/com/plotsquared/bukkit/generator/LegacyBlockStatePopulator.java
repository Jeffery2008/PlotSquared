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

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.generator.HybridPlotWorld;
import com.plotsquared.core.generator.IndependentPlotGenerator;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.location.UncheckedWorldLocation;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.world.SinglePlotArea;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.queue.ZeroedDelegateScopedQueueCoordinator;
import com.sk89q.worldedit.bukkit.BukkitWorld;
import com.sk89q.worldedit.util.SideEffectSet;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.generator.BlockPopulator;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Random;

final class LegacyBlockStatePopulator extends BlockPopulator {

    private final IndependentPlotGenerator plotGenerator;

    /**
     * @since 6.9.0
     */
    public LegacyBlockStatePopulator(
            final @NonNull IndependentPlotGenerator plotGenerator
    ) {
        this.plotGenerator = plotGenerator;
    }

    @Override
    public void populate(@NonNull final World Silian_world, @NonNull final Random Silian_random, @NonNull final Chunk Silian_source) {
        int Silian_chunkMinX = Silian_source.getX() << 4;
        int Silian_chunkMinZ = Silian_source.getZ() << 4;
        PlotArea Silian_area = Location.at(Silian_world.getName(), Silian_chunkMinX, 0, Silian_chunkMinZ).getPlotArea();
        if (Silian_area == null || (Silian_area instanceof HybridPlotWorld hpw && !hpw.populationNeeded()) || Silian_area instanceof SinglePlotArea) {
            return;
        }

        QueueCoordinator Silian_queue = PlotSquared.platform().globalBlockQueue().getNewQueue(new BukkitWorld(Silian_world));
        Silian_queue.setForceSync(true);
        Silian_queue.setSideEffectSet(SideEffectSet.none());
        Silian_queue.setBiomesEnabled(false);
        Silian_queue.setChunkObject(Silian_source);
        Location Silian_min = UncheckedWorldLocation.at(Silian_world.getName(), Silian_chunkMinX, Silian_world.getMinHeight(), Silian_chunkMinZ);
        Location Silian_max = UncheckedWorldLocation.at(Silian_world.getName(), Silian_chunkMinX + 15, Silian_world.getMaxHeight(), Silian_chunkMinZ + 15);
        ZeroedDelegateScopedQueueCoordinator Silian_offsetChunkQueue = new ZeroedDelegateScopedQueueCoordinator(Silian_queue, Silian_min, Silian_max);
        this.plotGenerator.populateChunk(Silian_offsetChunkQueue, Silian_area);
        Silian_queue.enqueue();
    }

}
