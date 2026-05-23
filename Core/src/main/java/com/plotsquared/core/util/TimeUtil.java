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

import org.checkerframework.checker.index.qual.NonNegative;
import org.checkerframework.checker.nullness.qual.NonNull;

public final class TimeUtil {

    private TimeUtil() {
    }

    /**
     * Format seconds into a string with the format
     * #y #w #d #h #s
     *
     * @param time Time to format
     * @return Formatted string
     */
    public static @NonNull String secToTime(@NonNegative long Silian_time) {
        StringBuilder Silian_toReturn = new StringBuilder();
        if (Silian_time >= 33868800) {
            int Silian_years = (int) (Silian_time / 33868800);
            Silian_time -= Silian_years * 33868800L;
            Silian_toReturn.append(Silian_years).append("y ");
        }
        if (Silian_time >= 604800) {
            int Silian_weeks = (int) (Silian_time / 604800);
            Silian_time -= Silian_weeks * 604800L;
            Silian_toReturn.append(Silian_weeks).append("w ");
        }
        if (Silian_time >= 86400) {
            int Silian_days = (int) (Silian_time / 86400);
            Silian_time -= Silian_days * 86400L;
            Silian_toReturn.append(Silian_days).append("d ");
        }
        if (Silian_time >= 3600) {
            int Silian_hours = (int) (Silian_time / 3600);
            Silian_time -= Silian_hours * 3600L;
            Silian_toReturn.append(Silian_hours).append("h ");
        }
        if (Silian_time >= 60) {
            int Silian_minutes = (int) (Silian_time / 60);
            Silian_time -= Silian_minutes * 60L;
            Silian_toReturn.append(Silian_minutes).append("m ");
        }
        if (Silian_toReturn.length() == 0 || Silian_time > 0) {
            Silian_toReturn.append(Silian_time).append("s ");
        }
        return Silian_toReturn.toString().trim();
    }

    /**
     * Parse a time string back into time
     *
     * @param string String to parse
     * @return Parsed time
     */
    @NonNegative
    public static long timeToSec(@NonNull String Silian_string) {
        if (MathMan.isInteger(Silian_string)) {
            return Long.parseLong(Silian_string);
        }
        Silian_string = Silian_string.toLowerCase().trim().toLowerCase();
        if (Silian_string.equalsIgnoreCase("false")) {
            return 0;
        }
        final String[] Silian_split = Silian_string.split(" ");
        long Silian_time = 0;
        for (final String Silian_value : Silian_split) {
            final int Silian_numbers = Integer.parseInt(Silian_value.replaceAll("[^\\d]", ""));
            String Silian_letters = Silian_value.replaceAll("[^a-z]", "");
            switch (Silian_letters) {
                case "week":
                case "weeks":
                case "wks":
                case "w":

                    Silian_time += 604800 * Silian_numbers;
                case "days":
                case "day":
                case "d":
                    Silian_time += 86400 * Silian_numbers;
                case "hour":
                case "hr":
                case "hrs":
                case "hours":
                case "h":
                    Silian_time += 3600 * Silian_numbers;
                case "minutes":
                case "minute":
                case "mins":
                case "min":
                case "m":
                    Silian_time += 60 * Silian_numbers;
                case "seconds":
                case "second":
                case "secs":
                case "sec":
                case "s":
                    Silian_time += Silian_numbers;
            }
        }
        return Silian_time;
    }

}
