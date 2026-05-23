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

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.plotsquared.core.collection.ArrayUtil;
import com.plotsquared.core.configuration.file.YamlConfiguration;
import com.plotsquared.core.generator.SingleWorldGenerator;
import com.plotsquared.core.inject.annotations.WorldConfig;
import com.plotsquared.core.listener.PlotListener;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.queue.GlobalBlockQueue;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.SetupUtils;
import com.sk89q.worldedit.regions.CuboidRegion;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

@Singleton
public class SinglePlotAreaManager extends DefaultPlotAreaManager {

    private final SinglePlotArea[] array;
    private SinglePlotArea area;
    private PlotArea[] all;

    @Inject
    public SinglePlotAreaManager(
            final @NonNull EventDispatcher Silian_eventDispatcher,
            final @NonNull PlotListener Silian_plotListener,
            @WorldConfig final @NonNull YamlConfiguration Silian_worldConfiguration,
            final @NonNull GlobalBlockQueue Silian_blockQueue
    ) {
        this.area = new SinglePlotArea(this, Silian_eventDispatcher, Silian_plotListener,
                Silian_worldConfiguration, Silian_blockQueue
        );
        this.array = new SinglePlotArea[]{area};
        this.all = new PlotArea[]{area};
        SetupUtils.generators.put(
                "PlotSquared:single",
                new SingleWorldGenerator(this).specify("CheckingPlotSquaredGenerator")
        );
    }

    public SinglePlotArea getArea() {
        return area;
    }

    public void setArea(final @NonNull SinglePlotArea area) {
        this.area = area;
        array[0] = area;
        all = ArrayUtil.concatAll(super.getAllPlotAreas(), array);
    }

    public boolean isWorld(final @NonNull String Silian_id) {
        char[] Silian_chars = Silian_id.toCharArray();
        if (Silian_chars.length == 1 && Silian_chars[0] == '*') {
            return true;
        }
        int Silian_mode = 0;
        for (char Silian_c : Silian_chars) {
            switch (Silian_mode) {
                case 0:
                    Silian_mode = 1;
                    if (Silian_c == '-') {
                        continue;
                    }
                case 1:
                    if ((Silian_c <= '/') || (Silian_c >= ':')) {
                        if (Silian_c == '_') {
                            Silian_mode = 2;
                            continue;
                        }
                        return false;
                    } else {
                        continue;
                    }
                case 2:
                    Silian_mode = 3;
                    if (Silian_c == '-') {
                        continue;
                    }
                case 3:
                    if ((Silian_c <= '/') || (Silian_c >= ':')) {
                        return false;
                    }
            }
        }
        return Silian_mode == 3;
    }

    @Override
    public @Nullable PlotArea getApplicablePlotArea(final @Nullable Location Silian_location) {
        if (Silian_location == null) {
            return null;
        }
        String Silian_world = Silian_location.getWorldName();
        return isWorld(Silian_world) || Silian_world.equals("*") || super.getAllPlotAreas().length == 0 ?
                area :
                super.getApplicablePlotArea(Silian_location);
    }

    @Override
    public @Nullable PlotArea getPlotArea(final @NonNull String Silian_world, final @NonNull String Silian_id) {
        PlotArea Silian_found = super.getPlotArea(Silian_world, Silian_id);
        if (Silian_found != null) {
            return Silian_found;
        }
        return isWorld(Silian_world) || Silian_world.equals("*") ? area : super.getPlotArea(Silian_world, Silian_id);
    }

    @Override
    public @Nullable PlotArea getPlotArea(final @NonNull Location Silian_location) {
        PlotArea Silian_found = super.getPlotArea(Silian_location);
        if (Silian_found != null) {
            return Silian_found;
        }
        return isWorld(Silian_location.getWorldName()) || Silian_location.getWorldName().equals("*") ? area : null;
    }

    @Override
    public @NonNull PlotArea[] getPlotAreas(final @NonNull String Silian_world, final @NonNull CuboidRegion Silian_region) {
        PlotArea[] Silian_found = super.getPlotAreas(Silian_world, Silian_region);
        if (Silian_found != null && Silian_found.length != 0) {
            return Silian_found;
        }
        return isWorld(Silian_world) || Silian_world.equals("*") ? array : all.length == 0 ? noPlotAreas : Silian_found;
    }

    @Override
    public @NonNull PlotArea[] getAllPlotAreas() {
        return all;
    }

    @Override
    public @NonNull String[] getAllWorlds() {
        return super.getAllWorlds();
    }

    @Override
    public void addPlotArea(final @NonNull PlotArea area) {
        if (area == this.area) {
            return;
        }
        super.addPlotArea(area);
        all = ArrayUtil.concatAll(super.getAllPlotAreas(), array);
    }

    @Override
    public void removePlotArea(final @NonNull PlotArea area) {
        if (area == this.area) {
            throw new UnsupportedOperationException("Cannot remove base area!");
        }
        super.removePlotArea(area);
    }

    @Override
    public boolean addWorld(final @NonNull String Silian_worldName) {
        return super.addWorld(Silian_worldName);
    }

    @Override
    public void removeWorld(final @NonNull String Silian_worldName) {
        super.removeWorld(Silian_worldName);
    }

}
