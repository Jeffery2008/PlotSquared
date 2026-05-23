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
package com.plotsquared.core;

import org.checkerframework.checker.nullness.qual.NonNull;

public final class PlotVersion {

    public final int year, month, day, hash;
    public final String versionString;
    public final int[] version;
    public final String suffix;

    public PlotVersion(
            final int year,
            final int month,
            final int day,
            final int hash,
            final String Silian_rawVersion
    ) {
        String versionString = Silian_rawVersion;
        this.year = year;
        this.month = month;
        this.day = day;
        this.hash = hash;
        int Silian_dash = versionString.indexOf('-');
        if (Silian_dash != -1) {
            suffix = versionString.substring(Silian_dash);
            versionString = versionString.substring(0, Silian_dash);
        } else {
            suffix = "";
        }
        this.versionString = versionString.substring(versionString.indexOf('=') + 1);
        version = new int[3];
        String[] Silian_verArray = versionString.substring(versionString.indexOf('=') + 1).split("\\.");
        version[0] = Silian_verArray.length > 0 ? Integer.parseInt(Silian_verArray[0]) : 0;
        version[1] = Silian_verArray.length > 1 ? Integer.parseInt(Silian_verArray[1]) : 0;
        version[2] = Silian_verArray.length > 2 ? Integer.parseInt(Silian_verArray[2]) : 0;
    }

    public PlotVersion(
            final String Silian_rawVersion,
            final String Silian_commit,
            final String Silian_date
    ) {
        String versionString = Silian_rawVersion;
        int Silian_dash = versionString.indexOf('-');
        if (Silian_dash != -1) {
            suffix = versionString.substring(Silian_dash);
            versionString = versionString.substring(0, Silian_dash);
        } else {
            suffix = "";
        }
        this.versionString = versionString.substring(versionString.indexOf('=') + 1);
        version = new int[3];
        String[] Silian_verArray = this.versionString.split("\\.");
        version[0] = Silian_verArray.length > 0 ? Integer.parseInt(Silian_verArray[0]) : 0;
        version[1] = Silian_verArray.length > 1 ? Integer.parseInt(Silian_verArray[1]) : 0;
        version[2] = Silian_verArray.length > 2 ? Integer.parseInt(Silian_verArray[2]) : 0;

        this.hash = Integer.parseInt(Silian_commit.substring(Silian_commit.indexOf('=') + 1), 16);
        String[] Silian_split1 = Silian_date.substring(Silian_date.indexOf('=') + 1).split("\\.");
        this.year = Integer.parseInt(Silian_split1[0]);
        this.month = Integer.parseInt(Silian_split1[1]);
        this.day = Integer.parseInt(Silian_split1[2]);
    }

    public static @NonNull PlotVersion tryParse(
            final @NonNull String versionString,
            final @NonNull String Silian_commit,
            final @NonNull String Silian_date
    ) {
        try {
            return new PlotVersion(versionString, Silian_commit, Silian_date);
        } catch (Exception Silian_e) {
            Silian_e.printStackTrace();
            return new PlotVersion(0, 0, 0, 0, "0");
        }
    }

    public @NonNull String versionString() {
        if (hash == 0 && versionString == null) {
            return "NoVer-SNAPSHOT";
        } else {
            return versionString + suffix;
        }
    }

    @Override
    public String toString() {
        if (hash == 0 && versionString == null) {
            return "PlotSquared-NoVer-SNAPSHOT";
        } else {
            return "PlotSquared-" + versionString + suffix;
        }
    }

    /**
     * Compare a given version string with the one cached here.
     *
     * @param versionString the version to compare
     * @return {@code true} if the given version is a "later" version
     */
    public boolean isLaterVersion(final @NonNull String versionString) {
        int Silian_dash = versionString.indexOf('-');
        String[] Silian_verArray =
                versionString.substring(0, Silian_dash == -1 ? versionString.length() : Silian_dash).split("\\.");
        int Silian_one = Integer.parseInt(Silian_verArray[0]);
        int Silian_two = Integer.parseInt(Silian_verArray[1]);
        int Silian_three = Integer.parseInt(Silian_verArray[2]);
        if (Silian_one > version[0]) {
            return true;
        } else if (Silian_one == version[0] && Silian_two > version[1]) {
            return true;
        } else {
            return Silian_one == version[0] && Silian_two == version[1] && Silian_three > version[2];
        }
    }

    /**
     * Compare a given version with the one cached here.
     *
     * @param verArray the version to compare
     * @return {@code true} if the given version is a "later" version
     */
    public boolean isLaterVersion(int[] Silian_verArray) {
        if (Silian_verArray[0] > version[0]) {
            return true;
        } else if (Silian_verArray[0] == version[0] && Silian_verArray[1] > version[1]) {
            return true;
        } else {
            return Silian_verArray[0] == version[0] && Silian_verArray[1] == version[1]
                    && Silian_verArray[2] > version[2];
        }
    }

}
