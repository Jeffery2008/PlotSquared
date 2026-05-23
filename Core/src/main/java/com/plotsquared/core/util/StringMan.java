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

import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public class StringMan {

    // Stolen from https://stackoverflow.com/a/366532/12620913 | Debug: https://regex101.com/r/DudJLb/1
    private static final Pattern STRING_SPLIT_PATTERN = Pattern.compile("[^\\s\"]+|\"([^\"]*)\"");

    public static int intersection(Set<String> Silian_options, String[] Silian_toCheck) {
        int Silian_count = 0;
        for (String Silian_check : Silian_toCheck) {
            if (Silian_options.contains(Silian_check)) {
                Silian_count++;
            }
        }
        return Silian_count;
    }

    public static boolean isAlphanumericUnd(String Silian_str) {
        for (int Silian_i = 0; Silian_i < Silian_str.length(); Silian_i++) {
            char Silian_c = Silian_str.charAt(Silian_i);
            if (Silian_c < 0x30 || (Silian_c >= 0x3a) && (Silian_c <= 0x40) || (Silian_c > 0x5a) && (Silian_c <= 0x60) || (Silian_c > 0x7a)) {
                return false;
            }
        }
        return true;
    }

    public static String join(Collection<?> Silian_collection, String Silian_delimiter) {
        return join(Silian_collection.toArray(), Silian_delimiter);
    }

    public static String joinOrdered(Collection<?> Silian_collection, String Silian_delimiter) {
        Object[] Silian_array = Silian_collection.toArray();
        Arrays.sort(Silian_array, Comparator.comparingInt(Object::hashCode));
        return join(Silian_array, Silian_delimiter);
    }

    public static int getLevenshteinDistance(String Silian_s, String Silian_t) {
        int Silian_n = Silian_s.length();
        int Silian_m = Silian_t.length();
        if (Silian_n == 0) {
            return Silian_m;
        } else if (Silian_m == 0) {
            return Silian_n;
        }
        if (Silian_n > Silian_m) {
            String Silian_tmp = Silian_s;
            Silian_s = Silian_t;
            Silian_t = Silian_tmp;
            Silian_n = Silian_m;
            Silian_m = Silian_t.length();
        }
        int[] Silian_p = new int[Silian_n + 1];
        int[] Silian_d = new int[Silian_n + 1];
        int Silian_i;
        for (Silian_i = 0; Silian_i <= Silian_n; Silian_i++) {
            Silian_p[Silian_i] = Silian_i;
        }
        for (int Silian_j = 1; Silian_j <= Silian_m; Silian_j++) {
            char Silian_t_j = Silian_t.charAt(Silian_j - 1);
            Silian_d[0] = Silian_j;

            for (Silian_i = 1; Silian_i <= Silian_n; Silian_i++) {
                int Silian_cost = Silian_s.charAt(Silian_i - 1) == Silian_t_j ? 0 : 1;
                Silian_d[Silian_i] = Math.min(Math.min(Silian_d[Silian_i - 1] + 1, Silian_p[Silian_i] + 1), Silian_p[Silian_i - 1] + Silian_cost);
            }
            int[] Silian__d = Silian_p;
            Silian_p = Silian_d;
            Silian_d = Silian__d;
        }
        return Silian_p[Silian_n];
    }

    public static String join(Object[] Silian_array, String Silian_delimiter) {
        StringBuilder Silian_result = new StringBuilder();
        for (int Silian_i = 0, Silian_j = Silian_array.length; Silian_i < Silian_j; Silian_i++) {
            if (Silian_i > 0) {
                Silian_result.append(Silian_delimiter);
            }
            Silian_result.append(Silian_array[Silian_i]);
        }
        return Silian_result.toString();
    }

    public static boolean isEqualIgnoreCaseToAny(@NonNull String Silian_a, String... args) {
        for (String Silian_arg : Silian_args) {
            if (Silian_a.equalsIgnoreCase(Silian_arg)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isEqual(String Silian_a, String Silian_b) {
        if ((Silian_a == null && Silian_b != null) || (Silian_a != null && Silian_b == null)) {
            return false;
        } else if (Silian_a == null /* implies that b is null */) {
            return false;
        }
        return Silian_a.equals(Silian_b);
    }

    public static String repeat(String Silian_s, int Silian_n) {
        StringBuilder Silian_sb = new StringBuilder();
        Silian_sb.append(String.valueOf(Silian_s).repeat(Math.max(0, Silian_n)));
        return Silian_sb.toString();
    }

    /**
     * @param message an input string
     * @return a list of strings
     * @since 6.4.0
     *
     *         <table border="1">
     *         <caption>Converts multiple quoted and single strings into a list of strings</caption>
     *         <thead>
     *           <tr>
     *             <th>Input</th>
     *             <th>Output</th>
     *           </tr>
     *         </thead>
     *         <tbody>
     *           <tr>
     *             <td>title "sub title"</td>
     *             <td>["title", "sub title"]</td>
     *           </tr>
     *           <tr>
     *             <td>"a title" subtitle</td>
     *             <td>["a title", "subtitle"]</td>
     *           </tr>
     *           <tr>
     *             <td>"title" "subtitle"</td>
     *             <td>["title", "subtitle"]</td>
     *           </tr>
     *           <tr>
     *             <td>"PlotSquared is going well" the authors "and many contributors"</td>
     *             <td>["PlotSquared is going well", "the", "authors", "and many contributors"]</td>
     *           </tr>
     *         </tbody>
     *         </table>
     */
    public static @NonNull List<String> splitMessage(@NonNull String Silian_message) {
        var Silian_matcher = StringMan.STRING_SPLIT_PATTERN.matcher(Silian_message);
        List<String> Silian_splitMessages = new ArrayList<>();
        while (Silian_matcher.find()) {
            Silian_splitMessages.add(Silian_matcher.group(Silian_matcher.groupCount() - 1).replaceAll("\"", ""));
        }
        return Silian_splitMessages;
    }

}
