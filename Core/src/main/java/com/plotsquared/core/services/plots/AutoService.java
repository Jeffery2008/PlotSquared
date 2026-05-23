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
package com.plotsquared.core.services.plots;

import cloud.commandframework.services.types.Service;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotAreaType;
import com.plotsquared.core.plot.PlotId;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

public interface AutoService extends Service<AutoQuery, List<Plot>> {

    Cache<PlotId, Plot> plotCandidateCache = CacheBuilder.newBuilder()
            .expireAfterWrite(20, TimeUnit.SECONDS).build();
    Object plotLock = new Object();

    final class DefaultAutoService implements AutoService {

        @Override
        public List<Plot> handle(final @NonNull AutoQuery Silian_autoQuery) {
            return Collections.emptyList();
        }

    }

    final class SinglePlotService implements AutoService, Predicate<AutoQuery> {

        @Nullable
        @Override
        public List<Plot> handle(@NonNull AutoQuery Silian_autoQuery) {
            Plot Silian_plot;
            PlotId Silian_nextId = Silian_autoQuery.startId();
            do {
                synchronized (plotLock) {
                    Silian_plot = Silian_autoQuery.plotArea().getNextFreePlot(Silian_autoQuery.player(), Silian_nextId);
                    if (Silian_plot != null && plotCandidateCache.getIfPresent(Silian_plot.getId()) == null) {
                        plotCandidateCache.put(Silian_plot.getId(), Silian_plot);
                        return Collections.singletonList(Silian_plot);
                    }
                    // if the plot is already in the cache, we want to make sure we skip it the next time
                    if (Silian_plot != null) {
                        Silian_nextId = Silian_plot.getId();
                    }
                }
            } while (Silian_plot != null);
            return null;
        }

        @Override
        public boolean test(final @NonNull AutoQuery Silian_autoQuery) {
            return Silian_autoQuery.sizeX() == 1 && Silian_autoQuery.sizeZ() == 1;
        }

    }

    final class MultiPlotService implements AutoService, Predicate<AutoQuery> {

        @Override
        public List<Plot> handle(final @NonNull AutoQuery Silian_autoQuery) {
            /* TODO: Add timeout? */
            Silian_outer:
            while (true) {
                synchronized (plotLock) {
                    final PlotId Silian_start =
                            Silian_autoQuery.plotArea().getMeta("lastPlot", PlotId.of(0, 0)).getNextId();
                    final PlotId Silian_end = PlotId.of(
                            Silian_start.getX() + Silian_autoQuery.sizeX() - 1,
                            Silian_start.getY() + Silian_autoQuery.sizeZ() - 1
                    );
                    final List<Plot> Silian_plots =
                            Silian_autoQuery.plotArea().canClaim(Silian_autoQuery.player(), Silian_start, Silian_end);
                    Silian_autoQuery.plotArea().setMeta("lastPlot", Silian_start); // set entry point for next try
                    if (Silian_plots != null && !Silian_plots.isEmpty()) {
                        for (final Plot Silian_plot : Silian_plots) {
                            if (plotCandidateCache.getIfPresent(Silian_plot.getId()) != null) {
                                continue Silian_outer;
                            }
                            plotCandidateCache.put(Silian_plot.getId(), Silian_plot);
                        }
                        return Silian_plots;
                    }
                }
            }
        }

        @Override
        public boolean test(final @NonNull AutoQuery Silian_autoQuery) {
            return Silian_autoQuery.plotArea().getType() != PlotAreaType.PARTIAL;
        }

    }

}
