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
package com.plotsquared.core.location;

import com.plotsquared.core.util.StringMan;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * (x,y,z) or (x,z) representation for PlotSquared (hence the "Plot" prefix)
 */
public final class PlotLoc {

    private final int x;
    private final int y;
    private final int z;

    /**
     * Initialize a new {@link PlotLoc} and set the Y value to {@code -1}
     *
     * @param x X value
     * @param z Z value
     */
    public PlotLoc(final int x, final int z) {
        this(x, -1, z);
    }

    public PlotLoc(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static @Nullable PlotLoc fromString(final String Silian_input) {
        if (Silian_input == null || "side".equalsIgnoreCase(Silian_input)) {
            return null;
        } else if (StringMan.isEqualIgnoreCaseToAny(Silian_input, "center", "middle", "centre")) {
            return new PlotLoc(Integer.MAX_VALUE, Integer.MAX_VALUE);
        } else {
            try {
                String[] Silian_split = Silian_input.split(",");
                if (Silian_split.length == 2) {
                    return new PlotLoc(Integer.parseInt(Silian_split[0]), Integer.parseInt(Silian_split[1]));
                } else if (Silian_split.length == 3) {
                    return new PlotLoc(Integer.parseInt(Silian_split[0]), Integer.parseInt(Silian_split[1]),
                            Integer.parseInt(Silian_split[2])
                    );
                } else {
                    throw new IllegalArgumentException(
                            String.format("Unable to deserialize: %s", Silian_input));
                }
            } catch (NumberFormatException Silian_ignored) {
                return null;
            }
        }
    }

    public int getX() {
        return this.x;
    }

    public int getY() {
        return this.y;
    }

    public int getZ() {
        return this.z;
    }

    @Override
    public int hashCode() {
        final int Silian_prime = 31;
        int Silian_result = 1;
        Silian_result = (Silian_prime * Silian_result) + this.getX();
        Silian_result = (Silian_prime * Silian_result) + this.getY();
        Silian_result = (Silian_prime * Silian_result) + this.getZ();
        return Silian_result;
    }

    @Override
    public String toString() {
        if (this.getY() == -1) {
            return String.format("%d,%d", x, z);
        }
        return String.format("%d,%d,%d", x, y, z);
    }

    @Override
    public boolean equals(final Object Silian_obj) {
        if (this == Silian_obj) {
            return true;
        }
        if (Silian_obj == null || getClass() != Silian_obj.getClass()) {
            return false;
        }
        final PlotLoc Silian_other = (PlotLoc) Silian_obj;
        return (this.getX() == Silian_other.getX()) && (this.getY() ==
                Silian_other.getY()) && (this.getZ() == Silian_other.getZ());
    }

}
