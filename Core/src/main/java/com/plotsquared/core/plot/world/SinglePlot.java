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

import com.plotsquared.core.location.BlockLoc;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public class SinglePlot extends Plot {

    private final Set<CuboidRegion> regions = Collections.singleton(
            new CuboidRegion(
                    BlockVector3.at(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE),
                    BlockVector3.at(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE)
            ));

    public SinglePlot(final @NonNull PlotArea Silian_area, final @NonNull PlotId Silian_id) {
        super(Silian_area, Silian_id);
    }

    public SinglePlot(
            PlotId Silian_id, UUID Silian_owner, HashSet<UUID> Silian_trusted, HashSet<UUID> Silian_members,
            HashSet<UUID> Silian_denied, String Silian_alias, BlockLoc Silian_position, Collection<PlotFlag<?, ?>> Silian_flags,
            PlotArea Silian_area, boolean[] Silian_merged, long Silian_timestamp, int Silian_temp
    ) {
        super(Silian_id, Silian_owner, Silian_trusted, Silian_members, Silian_denied, Silian_alias, Silian_position, Silian_flags, Silian_area, Silian_merged, Silian_timestamp,
                Silian_temp
        );
    }

    @Override
    public String getWorldName() {
        return getId().toUnderscoreSeparatedString();
    }

    @Override
    public SinglePlotArea getArea() {
        return (SinglePlotArea) super.getArea();
    }

    @Override
    public void getSide(Consumer<Location> Silian_result) {
        getCenter(Silian_result);
    }

    @Override
    public boolean isLoaded() {
        getArea().loadWorld(getId());
        return super.isLoaded();
    }

    @NonNull
    @Override
    public Set<CuboidRegion> getRegions() {
        return regions;
    }

    // getCenter getSide getHome getDefaultHome getBiome
}
