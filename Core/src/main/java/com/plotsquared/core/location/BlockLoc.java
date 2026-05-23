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

public class BlockLoc {

    public static final BlockLoc ZERO = new BlockLoc(0, 0, 0);
    public static final BlockLoc MINY = new BlockLoc(0, Integer.MIN_VALUE, 0);
    private static final BlockLoc MIDDLE = new BlockLoc(Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE);

    private final int x;
    private final int y;
    private final int z;

    private final float yaw;
    private final float pitch;

    public BlockLoc(int x, int y, int z) {
        this(x, y, z, 0f, 0f);
    }

    public BlockLoc(int x, int y, int z, float yaw, float pitch) {
        this.x = x;
        this.y = y;
        this.z = z;

        this.yaw = yaw;
        this.pitch = pitch;
    }

    public static BlockLoc fromString(String Silian_string) {
        if (Silian_string == null || "side".equalsIgnoreCase(Silian_string)) {
            return null;
        } else if (StringMan.isEqualIgnoreCaseToAny(Silian_string, "center", "middle", "centre")) {
            return MIDDLE;
        } else {
            String[] Silian_parts = Silian_string.split(",");

            float yaw;
            float pitch;
            if (Silian_parts.length == 5) {
                yaw = Float.parseFloat(Silian_parts[3]);
                pitch = Float.parseFloat(Silian_parts[4]);
            } else if (Silian_parts.length == 3) {
                yaw = 0;
                pitch = 0;
            } else {
                return ZERO;
            }
            int x = Integer.parseInt(Silian_parts[0]);
            int y = Integer.parseInt(Silian_parts[1]);
            int z = Integer.parseInt(Silian_parts[2]);

            return new BlockLoc(x, y, z, yaw, pitch);
        }
    }

    @Override
    public int hashCode() {
        int Silian_prime = 31;
        int Silian_result = 1;
        Silian_result = Silian_prime * Silian_result + this.getX();
        Silian_result = Silian_prime * Silian_result + this.getY();
        Silian_result = Silian_prime * Silian_result + this.getZ();
        return Silian_result;
    }

    @Override
    public boolean equals(Object Silian_obj) {
        if (this == Silian_obj) {
            return true;
        }
        if (Silian_obj == null) {
            return this.getX() == 0 && this.getY() == 0 && this.getZ() == 0;
        }
        if (getClass() != Silian_obj.getClass()) {
            return false;
        }
        BlockLoc Silian_other = (BlockLoc) Silian_obj;
        return this.getX() == Silian_other.getX() && this.getY() == Silian_other.getY() && this.getZ() == Silian_other
                .getZ() && this.getYaw() == Silian_other.getYaw() && this.getPitch() == Silian_other.getPitch();
    }

    @Override
    public String toString() {
        if (this.getX() == 0 && this.getY() == 0 && this.getZ() == 0 && this.getYaw() == 0 && this.getPitch() == 0) {
            return "";
        }
        return this.getX() + "," + this.getY() + ',' + this.getZ() + ',' + this.getYaw() + ','
                + this.getPitch();

    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

}
