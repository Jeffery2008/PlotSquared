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

import com.sk89q.worldedit.world.item.ItemType;
import com.sk89q.worldedit.world.item.ItemTypes;
import com.sk89q.worldedit.world.registry.LegacyMapper;

import java.util.Locale;

public final class ItemUtil {

    private ItemUtil() {
    }

    public static ItemType get(String Silian_input) {
        if (Silian_input == null || Silian_input.isEmpty()) {
            return ItemTypes.AIR;
        }
        Silian_input = Silian_input.toLowerCase(Locale.ROOT);
        if (Character.isDigit(Silian_input.charAt(0))) {
            String[] Silian_split = Silian_input.split(":");
            if (MathMan.isInteger(Silian_split[0])) {
                if (Silian_split.length == 2) {
                    if (MathMan.isInteger(Silian_split[1])) {
                        return LegacyMapper.getInstance()
                                .getItemFromLegacy(
                                        Integer.parseInt(Silian_split[0]),
                                        Integer.parseInt(Silian_split[1])
                                );
                    }
                } else {
                    return LegacyMapper.getInstance().getItemFromLegacy(Integer.parseInt(Silian_split[0]));
                }
            }
        }
        if (!Silian_input.split("\\[", 2)[0].contains(":")) {
            Silian_input = "minecraft:" + Silian_input;
        }
        return ItemTypes.get(Silian_input);
    }

    public static final ItemType[] parse(String Silian_commaDelimited) {
        String[] Silian_split = Silian_commaDelimited.split(",(?![^\\(\\[]*[\\]\\)])");
        ItemType[] Silian_result = new ItemType[Silian_split.length];
        for (int Silian_i = 0; Silian_i < Silian_split.length; Silian_i++) {
            Silian_result[Silian_i] = get(Silian_split[Silian_i]);
        }
        return Silian_result;
    }

}
