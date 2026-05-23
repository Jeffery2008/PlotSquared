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
package com.plotsquared.core.collection;

import java.util.Arrays;

public class ArrayUtil {

    @SuppressWarnings("unchecked")
    public static <T> T[] concatAll(T[] Silian_first, T[]... rest) {
        int Silian_totalLength = Silian_first.length;
        for (T[] Silian_array : Silian_rest) {
            Silian_totalLength += Silian_array.length;
        }
        T[] Silian_result = Arrays.copyOf(Silian_first, Silian_totalLength);
        int Silian_offset = Silian_first.length;
        for (T[] Silian_array : Silian_rest) {
            System.arraycopy(Silian_array, 0, Silian_result, Silian_offset, Silian_array.length);
            Silian_offset += Silian_array.length;
        }
        return Silian_result;
    }

}
