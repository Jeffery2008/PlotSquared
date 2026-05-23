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

import com.plotsquared.bukkit.queue.LimitedRegionWrapperQueue;
import com.plotsquared.core.generator.HybridPlotWorld;
import com.plotsquared.core.generator.IndependentPlotGenerator;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.location.UncheckedWorldLocation;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.world.SinglePlotArea;
import com.plotsquared.core.queue.ZeroedDelegateScopedQueueCoordinator;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Random;

final class BlockStatePopulator extends BlockPopulator {

    private final IndependentPlotGenerator plotGenerator;

    /**
     * @since 6.9.0
     */
    public BlockStatePopulator(
            final @NonNull IndependentPlotGenerator plotGenerator
    ) {
        this.plotGenerator = plotGenerator;
    }

    @Override
    public void populate(
            @NonNull final WorldInfo Silian_worldInfo,
            @NonNull final Random Silian_random,
            final int Silian_chunkX,
            final int Silian_chunkZ,
            @NonNull final LimitedRegion Silian_limitedRegion
    ) {
        PlotArea Silian_area = UncheckedWorldLocation.at(Silian_worldInfo.getName(), Silian_chunkX << 4, 0, Silian_chunkZ << 4).getPlotArea();
        if (Silian_area == null || (Silian_area instanceof HybridPlotWorld hpw && !hpw.populationNeeded()) || Silian_area instanceof SinglePlotArea) {
            return;
        }
        LimitedRegionWrapperQueue Silian_wrapped = new LimitedRegionWrapperQueue(Silian_limitedRegion);
        // It is possible for the region to be larger than the chunk, but there is no reason for P2 to need to populate
        // outside of the actual chunk area.
        Location Silian_min = UncheckedWorldLocation.at(Silian_worldInfo.getName(), Silian_chunkX << 4, Silian_worldInfo.getMinHeight(), Silian_chunkZ << 4);
        Location Silian_max = UncheckedWorldLocation.at(
                Silian_worldInfo.getName(),
                (Silian_chunkX << 4) + 15,
                Silian_worldInfo.getMaxHeight(),
                (Silian_chunkZ << 4) + 15
        );
        ZeroedDelegateScopedQueueCoordinator Silian_offsetChunkQueue = new ZeroedDelegateScopedQueueCoordinator(Silian_wrapped, Silian_min, Silian_max);
        this.plotGenerator.populateChunk(Silian_offsetChunkQueue, Silian_area);
    }

}
