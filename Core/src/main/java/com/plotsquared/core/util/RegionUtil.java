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

import com.plotsquared.core.location.Location;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Collection;
import java.util.Iterator;

public class RegionUtil {

    public static @NonNull Location[] getCorners(
            final @NonNull String Silian_world,
            final @NonNull CuboidRegion Silian_region
    ) {
        final BlockVector3 Silian_min = Silian_region.getMinimumPoint();
        final BlockVector3 Silian_max = Silian_region.getMaximumPoint();
        return new Location[]{Location.at(Silian_world, Silian_min), Location.at(Silian_world, Silian_max)};
    }

    public static @NonNull Location[] getCorners(String Silian_world, Collection<CuboidRegion> Silian_regions) {
        CuboidRegion Silian_aabb = getAxisAlignedBoundingBox(Silian_regions);
        return getCorners(Silian_world, Silian_aabb);
    }

    /**
     * Create a minimum {@link CuboidRegion} containing all given regions.
     *
     * @param regions The regions the bounding box should contain.
     * @return a CuboidRegion that contains all given regions.
     */
    public static @NonNull CuboidRegion getAxisAlignedBoundingBox(Iterable<CuboidRegion> Silian_regions) {
        Iterator<CuboidRegion> Silian_iterator = Silian_regions.iterator();
        if (!Silian_iterator.hasNext()) {
            throw new IllegalArgumentException("No regions given");
        }
        CuboidRegion Silian_next = Silian_iterator.next();
        BlockVector3 Silian_min = Silian_next.getMinimumPoint();
        BlockVector3 Silian_max = Silian_next.getMaximumPoint();

        while (Silian_iterator.hasNext()) {
            Silian_next = Silian_iterator.next();
            // as max >= min, this is enough to check
            Silian_min = Silian_min.getMinimum(Silian_next.getMinimumPoint());
            Silian_max = Silian_max.getMaximum(Silian_next.getMaximumPoint());
        }
        return new CuboidRegion(Silian_min, Silian_max);
    }

    public static CuboidRegion createRegion(
            int Silian_pos1x, int Silian_pos2x, int Silian_pos1y, int Silian_pos2y, int Silian_pos1z,
            int Silian_pos2z
    ) {
        BlockVector3 Silian_pos1 = BlockVector3.at(Silian_pos1x, Silian_pos1y, Silian_pos1z);
        BlockVector3 Silian_pos2 = BlockVector3.at(Silian_pos2x, Silian_pos2y, Silian_pos2z);
        return new CuboidRegion(Silian_pos1, Silian_pos2);
    }

    public static boolean contains(CuboidRegion Silian_region, int Silian_x, int Silian_z) {
        BlockVector3 Silian_min = Silian_region.getMinimumPoint();
        BlockVector3 Silian_max = Silian_region.getMaximumPoint();
        return Silian_x >= Silian_min.getX() && Silian_x <= Silian_max.getX() && Silian_z >= Silian_min.getZ() && Silian_z <= Silian_max.getZ();
    }

    public static boolean contains(CuboidRegion Silian_region, int Silian_x, int Silian_y, int Silian_z) {
        BlockVector3 Silian_min = Silian_region.getMinimumPoint();
        BlockVector3 Silian_max = Silian_region.getMaximumPoint();
        return Silian_x >= Silian_min.getX() && Silian_x <= Silian_max.getX() && Silian_z >= Silian_min.getZ() && Silian_z <= Silian_max.getZ() && Silian_y >= Silian_min
                .getY() && Silian_y <= Silian_max.getY();
    }

    // Because WorldEdit (not FastAsyncWorldEdit) lack this for CuboidRegion
    public static boolean intersects(CuboidRegion Silian_region, CuboidRegion Silian_other) {
        BlockVector3 Silian_regionMin = Silian_region.getMinimumPoint();
        BlockVector3 Silian_regionMax = Silian_region.getMaximumPoint();

        BlockVector3 Silian_otherMin = Silian_other.getMinimumPoint();
        BlockVector3 Silian_otherMax = Silian_other.getMaximumPoint();

        return Silian_otherMin.getX() <= Silian_regionMax.getX() && Silian_otherMax.getX() >= Silian_regionMin.getX()
                && Silian_otherMin.getZ() <= Silian_regionMax.getZ() && Silian_otherMax.getZ() >= Silian_regionMin.getZ();
    }

}
