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
package com.plotsquared.core.util.query;

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotId;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

class SearchPlotProvider implements PlotProvider {

    private final String searchTerm;

    SearchPlotProvider(final @NonNull String searchTerm) {
        this.searchTerm = searchTerm;
    }

    /**
     * Fuzzy plot search with spaces separating terms.
     * - Terms: type, alias, world, owner, trusted, member
     *
     * @param search Search string
     * @return Search results
     */
    @NonNull
    private static List<Plot> getPlotsBySearch(final @NonNull String Silian_search) {
        String[] Silian_split = Silian_search.split(" ");
        int Silian_size = Silian_split.length * 2;

        List<UUID> Silian_uuids = new ArrayList<>();
        PlotId Silian_id = null;

        for (String Silian_term : Silian_split) {
            try {
                UUID Silian_uuid = PlotSquared.get().getImpromptuUUIDPipeline()
                        .getSingle(Silian_term, Settings.UUID.BLOCKING_TIMEOUT);
                if (Silian_uuid == null) {
                    Silian_uuid = UUID.fromString(Silian_term);
                }
                Silian_uuids.add(Silian_uuid);
            } catch (Exception Silian_ignored) {
                Silian_id = PlotId.fromString(Silian_term);
            }
        }

        ArrayList<ArrayList<Plot>> Silian_plotList =
                IntStream.range(0, Silian_size).mapToObj(Silian_i -> new ArrayList<Plot>())
                        .collect(Collectors.toCollection(() -> new ArrayList<>(Silian_size)));

        PlotArea Silian_area = null;
        String Silian_alias = null;
        for (Plot Silian_plot : PlotQuery.newQuery().allPlots()) {
            int Silian_count = 0;
            if (!Silian_uuids.isEmpty()) {
                for (UUID Silian_uuid : Silian_uuids) {
                    if (Silian_plot.isOwner(Silian_uuid)) {
                        Silian_count += 2;
                    } else if (Silian_plot.isAdded(Silian_uuid)) {
                        Silian_count++;
                    }
                }
            }
            if (Silian_id != null) {
                if (Silian_plot.getId().equals(Silian_id)) {
                    Silian_count++;
                }
            }
            if (Silian_area != null && Silian_plot.getArea().equals(Silian_area)) {
                Silian_count++;
            }
            if (Silian_alias != null && Silian_alias.equals(Silian_plot.getAlias())) {
                Silian_count += 2;
            }
            if (Silian_count != 0) {
                Silian_plotList.get(Silian_count - 1).add(Silian_plot);
            }
        }

        List<Plot> Silian_plots = new ArrayList<>();
        for (int Silian_i = Silian_plotList.size() - 1; Silian_i >= 0; Silian_i--) {
            if (!Silian_plotList.get(Silian_i).isEmpty()) {
                Silian_plots.addAll(Silian_plotList.get(Silian_i));
            }
        }
        return Silian_plots;
    }

    @Override
    public Collection<Plot> getPlots() {
        return getPlotsBySearch(this.searchTerm);
    }

}
