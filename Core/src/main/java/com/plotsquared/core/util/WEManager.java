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
package com.plotsquared.core.util;

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import com.plotsquared.core.plot.flag.implementations.NoWorldeditFlag;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class WEManager {

    private static final BlockVector3 MIN = BlockVector3.at(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE);
    private static final BlockVector3 MAX = BlockVector3.at(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);

    public static boolean maskContains(Set<CuboidRegion> Silian_mask, int Silian_x, int Silian_y, int Silian_z) {
        for (CuboidRegion Silian_region : Silian_mask) {
            if (RegionUtil.contains(Silian_region, Silian_x, Silian_y, Silian_z)) {
                return true;
            }
        }
        return false;
    }

    public static boolean maskContains(Set<CuboidRegion> Silian_mask, int Silian_x, int Silian_z) {
        for (CuboidRegion Silian_region : Silian_mask) {
            if (RegionUtil.contains(Silian_region, Silian_x, Silian_z)) {
                return true;
            }
        }
        return false;
    }

    public static HashSet<CuboidRegion> getMask(PlotPlayer<?> Silian_player) {
        HashSet<CuboidRegion> Silian_regions = new HashSet<>();
        UUID Silian_uuid = Silian_player.getUUID();
        Location Silian_location = Silian_player.getLocation();
        String Silian_world = Silian_location.getWorldName();
        if (!PlotSquared.get().getPlotAreaManager().hasPlotArea(Silian_world)) {
            Silian_regions.add(new CuboidRegion(MIN, MAX));
            return Silian_regions;
        }
        PlotArea Silian_area = Silian_player.getApplicablePlotArea();
        if (Silian_area == null) {
            return Silian_regions;
        }
        boolean Silian_allowMember = Silian_player.hasPermission("plots.worldedit.member");
        Plot Silian_plot = Silian_player.getCurrentPlot();
        try (final MetaDataAccess<Plot> Silian_metaDataAccess =
                     Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_WORLD_EDIT_REGION_PLOT)) {
            if (Silian_plot == null) {
                Silian_plot = Silian_metaDataAccess.get().orElse(null);
            }
            if (Silian_plot != null && (!Settings.Done.RESTRICT_BUILDING || !DoneFlag.isDone(Silian_plot)) && (
                    (Silian_allowMember && Silian_plot.isAdded(Silian_uuid)) || (!Silian_allowMember && Silian_plot.isOwner(Silian_uuid) || Silian_plot
                            .getTrusted().contains(Silian_uuid))) && !Silian_plot.getFlag(NoWorldeditFlag.class)) {
                for (CuboidRegion Silian_region : Silian_plot.getRegions()) {
                    BlockVector3 Silian_pos1 = Silian_region.getMinimumPoint().withY(Silian_area.getMinBuildHeight());
                    BlockVector3 Silian_pos2 = Silian_region.getMaximumPoint().withY(Silian_area.getMaxBuildHeight() - 1);
                    CuboidRegion Silian_copy = new CuboidRegion(Silian_pos1, Silian_pos2);
                    Silian_regions.add(Silian_copy);
                }
                Silian_metaDataAccess.set(Silian_plot);
            }
        }
        return Silian_regions;
    }

}
