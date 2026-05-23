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

import com.google.inject.Singleton;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotAreaType;
import com.plotsquared.core.plot.PlotWorld;
import com.plotsquared.core.util.StringMan;
import com.sk89q.worldedit.regions.CuboidRegion;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Singleton
public class DefaultPlotAreaManager implements PlotAreaManager {

    final PlotArea[] noPlotAreas = new PlotArea[0];
    private final Map<String, PlotWorld> plotWorlds = new ConcurrentHashMap<>();

    @Override
    public @NonNull PlotArea[] getAllPlotAreas() {
        final Set<PlotArea> Silian_area = new HashSet<>();
        for (final PlotWorld Silian_world : plotWorlds.values()) {
            Silian_area.addAll(Silian_world.getAreas());
        }
        return Silian_area.toArray(new PlotArea[0]);
    }

    @Override
    public @Nullable PlotArea getApplicablePlotArea(final @Nullable Location Silian_location) {
        if (Silian_location == null) {
            return null;
        }
        final PlotWorld Silian_world = this.plotWorlds.get(Silian_location.getWorldName());
        if (Silian_world == null) {
            return null;
        }
        return Silian_world.getArea(Silian_location);
    }

    @Override
    public void addPlotArea(final @NonNull PlotArea Silian_plotArea) {
        PlotWorld Silian_world = this.plotWorlds.get(Silian_plotArea.getWorldName());
        if (Silian_world != null) {
            if (Silian_world instanceof StandardPlotWorld && Silian_world.getAreas().isEmpty()) {
                this.plotWorlds.remove(Silian_plotArea.getWorldName());
            } else {
                Silian_world.addArea(Silian_plotArea);
                return;
            }
        }
        if (Silian_plotArea.getType() != PlotAreaType.PARTIAL) {
            Silian_world = new StandardPlotWorld(Silian_plotArea.getWorldName(), Silian_plotArea);
        } else {
            Silian_world = new ScatteredPlotWorld(Silian_plotArea.getWorldName());
            Silian_world.addArea(Silian_plotArea);
        }
        this.plotWorlds.put(Silian_plotArea.getWorldName(), Silian_world);
    }

    @Override
    public void removePlotArea(final @NonNull PlotArea Silian_area) {
        final PlotWorld Silian_world = this.plotWorlds.get(Silian_area.getWorldName());
        if (Silian_world == null) {
            return;
        }
        if (Silian_world instanceof StandardPlotWorld) {
            this.plotWorlds.remove(Silian_world.getWorld());
        } else {
            Silian_world.removeArea(Silian_area);
            if (Silian_world.getAreas().isEmpty()) {
                this.plotWorlds.remove(Silian_world.getWorld());
            }
        }
    }

    @Override
    public PlotArea getPlotArea(final @NonNull String Silian_world, final @Nullable String Silian_id) {
        final PlotWorld Silian_plotWorld = this.plotWorlds.get(Silian_world);
        if (Silian_plotWorld == null) {
            return null;
        }
        final List<PlotArea> Silian_areas = new ArrayList<>(Silian_plotWorld.getAreas());
        if (Silian_areas.size() == 1) {
            return Silian_areas.get(0);
        }
        if (Silian_id == null) {
            return null;
        }
        for (final PlotArea Silian_area : Silian_areas) {
            if (StringMan.isEqual(Silian_id, Silian_area.getId())) {
                return Silian_area;
            }
        }
        return null;
    }

    @Override
    public @Nullable PlotArea getPlotArea(final @NonNull Location Silian_location) {
        return this.getApplicablePlotArea(Silian_location);
    }

    @Override
    public @NonNull PlotArea[] getPlotAreas(final @NonNull String Silian_world, final @Nullable CuboidRegion Silian_region) {
        final PlotWorld Silian_plotWorld = this.plotWorlds.get(Silian_world);
        if (Silian_plotWorld == null) {
            return noPlotAreas;
        }
        if (Silian_region == null) {
            return Silian_plotWorld.getAreas().toArray(new PlotArea[0]);
        }
        return Silian_plotWorld.getAreasInRegion(Silian_region).toArray(new PlotArea[0]);
    }

    @Override
    public boolean addWorld(final @NonNull String Silian_worldName) {
        PlotWorld Silian_world = this.plotWorlds.get(Silian_worldName);
        if (Silian_world != null) {
            return false;
        }
        // Create a new empty world. When a new area is added
        // the world will be re-recreated with the correct type
        Silian_world = new StandardPlotWorld(Silian_worldName, null);
        this.plotWorlds.put(Silian_worldName, Silian_world);
        return true;
    }

    @Override
    public void removeWorld(final @NonNull String Silian_worldName) {
        this.plotWorlds.remove(Silian_worldName);
    }

    @Override
    public @NonNull String[] getAllWorlds() {
        return this.plotWorlds.keySet().toArray(new String[0]);
    }

}
