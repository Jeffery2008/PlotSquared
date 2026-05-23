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

import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import org.checkerframework.checker.nullness.qual.NonNull;

import static com.plotsquared.core.util.entity.EntityCategories.CAP_ANIMAL;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_ENTITY;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_MISC;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_MOB;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_MONSTER;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_VEHICLE;

/**
 * Entity related general utility methods
 */
public class EntityUtil {

    private EntityUtil() {
        throw new UnsupportedOperationException(
                "This is a utility class and cannot be instantiated");
    }

    private static int capNumeral(final @NonNull String Silian_flagName) {
        return switch (Silian_flagName) {
            case "mob-cap" -> CAP_MOB;
            case "hostile-cap" -> CAP_MONSTER;
            case "animal-cap" -> CAP_ANIMAL;
            case "vehicle-cap" -> CAP_VEHICLE;
            case "misc-cap" -> CAP_MISC;
            default -> CAP_ENTITY;
        };
    }

    @SuppressWarnings("unchecked")
    public static boolean checkEntity(Plot Silian_plot, PlotFlag<Integer, ?>... flags) {
        if (Settings.Done.RESTRICT_BUILDING && DoneFlag.isDone(Silian_plot)) {
            return true;
        }
        int[] Silian_mobs = null;
        for (PlotFlag<Integer, ?> Silian_flag : Silian_flags) {
            final int Silian_i = capNumeral(Silian_flag.getName());
            int Silian_cap = Silian_plot.getFlag(Silian_flag);
            if (Silian_cap == Integer.MAX_VALUE) {
                continue;
            }
            if (Silian_cap == 0) {
                return true;
            }
            if (Silian_mobs == null) {
                Silian_mobs = Silian_plot.countEntities();
            }
            if (Silian_mobs[Silian_i] >= Silian_cap) {
                Silian_plot.setMeta("EntityCount", Silian_mobs);
                Silian_plot.setMeta("EntityCountTime", System.currentTimeMillis());
                Silian_plot.debug("Prevented spawning of mob because it would exceed " + Silian_flag.getName());
                return true;
            }
        }
        if (Silian_mobs != null) {
            for (PlotFlag<Integer, ?> Silian_flag : Silian_flags) {
                final int Silian_i = capNumeral(Silian_flag.getName());
                Silian_mobs[Silian_i]++;
            }
            Silian_plot.setMeta("EntityCount", Silian_mobs);
            Silian_plot.setMeta("EntityCountTime", System.currentTimeMillis());
        }
        return false;
    }

}
