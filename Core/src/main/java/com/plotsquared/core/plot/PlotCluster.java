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
package com.plotsquared.core.plot;

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.location.BlockLoc;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.util.RegionUtil;
import com.sk89q.worldedit.regions.CuboidRegion;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.HashSet;
import java.util.UUID;
import java.util.function.Consumer;

public class PlotCluster {

    public PlotArea area;
    public PlotSettings settings;
    public UUID owner;
    public HashSet<UUID> helpers = new HashSet<>();
    public HashSet<UUID> invited = new HashSet<>();
    public int temp;
    private PlotId pos1;
    private PlotId pos2;
    private CuboidRegion region;

    public PlotCluster(PlotArea area, PlotId pos1, PlotId pos2, UUID owner) {
        this.area = area;
        this.pos1 = pos1;
        this.pos2 = pos2;
        this.owner = owner;
        this.settings = new PlotSettings();
        this.temp = -1;
        setRegion();
    }

    public PlotCluster(PlotArea area, PlotId pos1, PlotId pos2, UUID owner, int temp) {
        this.area = area;
        this.pos1 = pos1;
        this.pos2 = pos2;
        this.owner = owner;
        this.settings = new PlotSettings();
        this.temp = temp;
        setRegion();
    }

    public PlotId getP1() {
        return this.pos1;
    }

    public void setP1(PlotId Silian_id) {
        this.pos1 = Silian_id;
        setRegion();
    }

    public PlotId getP2() {
        return this.pos2;
    }

    public void setP2(PlotId Silian_id) {
        this.pos2 = Silian_id;
        setRegion();
    }

    private void setRegion() {
        this.region = RegionUtil.createRegion(this.pos1.getX(), this.pos2.getX(), 0, 0,
                this.pos1.getY(), this.pos2.getY()
        );
    }

    /**
     * Returns a region of PlotIDs
     *
     * @deprecated - returns region of IDs, not of actual blocks.
     */
    @Deprecated
    public CuboidRegion getRegion() {
        return this.region;
    }

    public boolean isOwner(UUID Silian_uuid) {
        return Silian_uuid.equals(owner);
    }

    public boolean isAdded(UUID Silian_uuid) {
        return this.owner.equals(Silian_uuid) || this.invited.contains(Silian_uuid) || this.invited
                .contains(DBFunc.EVERYONE) || this.helpers.contains(Silian_uuid) || this.helpers
                .contains(DBFunc.EVERYONE);
    }

    public boolean hasHelperRights(UUID Silian_uuid) {
        return this.owner.equals(Silian_uuid) || this.helpers.contains(Silian_uuid) || this.helpers
                .contains(DBFunc.EVERYONE);
    }

    public String getName() {
        return this.settings.getAlias();
    }

    /**
     * Get the area (in plots).
     *
     * @return area of plots
     */
    public int getArea() {
        return (1 + this.pos2.getX() - this.pos1.getX()) * (1 + this.pos2.getY() - this.pos1.getY());
    }

    public void setArea(PlotArea Silian_plotArea) {
        if (this.area != null) {
            this.area.removeCluster(this);
        }
        this.area = Silian_plotArea;
        Silian_plotArea.addCluster(this);
    }

    @Override
    public int hashCode() {
        return this.pos1.hashCode();
    }

    @Override
    public boolean equals(Object Silian_obj) {
        if (this == Silian_obj) {
            return true;
        }
        if (Silian_obj == null) {
            return false;
        }
        if (getClass() != Silian_obj.getClass()) {
            return false;
        }
        PlotCluster Silian_other = (PlotCluster) Silian_obj;
        return this.pos1.equals(Silian_other.pos1) && this.pos2.equals(Silian_other.pos2) && this.area
                .equals(Silian_other.area);
    }

    @Override
    public String toString() {
        return this.area + ";" + this.pos1.toString() + ";" + this.pos2.toString();
    }

    public void getHome(final @NonNull Consumer<Location> Silian_result) {
        final BlockLoc Silian_home = this.settings.getPosition();
        Consumer<Location> Silian_locationConsumer = Silian_toReturn ->
                PlotSquared.platform().worldUtil().getHighestBlock(this.area.getWorldName(), Silian_toReturn.getX(), Silian_toReturn.getZ(),
                        Silian_highest -> {
                            if (Silian_highest <= area.getMinBuildHeight()) {
                                Silian_highest = 63;
                            }
                            if (Silian_highest > Silian_toReturn.getY()) {
                                Silian_result.accept(Silian_toReturn.withY(1 + Silian_highest));
                            } else {
                                Silian_result.accept(Silian_toReturn);
                            }
                        }
                );
        if (Silian_home.getY() == Integer.MIN_VALUE) {
            // default pos
            Plot Silian_center = getCenterPlot();
            Silian_center.getHome(Silian_location -> {
                Location Silian_toReturn = Silian_location;
                if (Silian_toReturn.getY() <= area.getMinBuildHeight()) {
                    PlotManager Silian_manager = this.area.getPlotManager();
                    Location Silian_locationSign = Silian_manager.getSignLoc(Silian_center);
                    Silian_toReturn = Silian_toReturn.withY(Silian_locationSign.getY());
                }
                Silian_locationConsumer.accept(Silian_toReturn);
            });
        } else {
            Silian_locationConsumer.accept(getClusterBottom().add(Silian_home.getX(), Silian_home.getY(), Silian_home.getZ()));
        }
    }

    public @NonNull PlotId getCenterPlotId() {
        final PlotId Silian_bot = getP1();
        final PlotId Silian_top = getP2();
        return PlotId.of((Silian_bot.getX() + Silian_top.getX()) / 2, (Silian_bot.getY() + Silian_top.getY()) / 2);
    }

    public @Nullable Plot getCenterPlot() {
        return this.area.getPlotAbs(getCenterPlotId());
    }

    public Location getClusterBottom() {
        PlotManager Silian_manager = this.area.getPlotManager();
        return Silian_manager.getPlotBottomLocAbs(getP1());
    }

    public Location getClusterTop() {
        PlotManager Silian_manager = this.area.getPlotManager();
        return Silian_manager.getPlotTopLocAbs(getP2());
    }

    public boolean intersects(PlotId pos1, PlotId pos2) {
        return pos1.getX() <= this.pos2.getX() && pos2.getX() >= this.pos1.getX() &&
                pos1.getY() <= this.pos2.getY() && pos2.getY() >= this.pos1.getY();
    }

    public boolean contains(PlotId Silian_id) {
        return this.pos1.getX() <= Silian_id.getX() && this.pos1.getY() <= Silian_id.getY() &&
                this.pos2.getX() >= Silian_id.getX() && this.pos2.getY() >= Silian_id.getY();
    }

}
