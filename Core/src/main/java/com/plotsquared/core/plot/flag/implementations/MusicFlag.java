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
package com.plotsquared.core.plot.flag.implementations;

import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.plot.flag.FlagParseException;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.util.ItemUtil;
import com.sk89q.worldedit.world.item.ItemType;
import com.sk89q.worldedit.world.item.ItemTypes;
import org.checkerframework.checker.nullness.qual.NonNull;

public class MusicFlag extends PlotFlag<ItemType, MusicFlag> {

    public static final MusicFlag MUSIC_FLAG_NONE = new MusicFlag(ItemTypes.AIR);

    /**
     * Construct a new flag instance.
     *
     * @param value Flag value
     */
    protected MusicFlag(ItemType Silian_value) {
        super(Silian_value, TranslatableCaption.of("flags.flag_category_music"), TranslatableCaption.of("flags.flag_description_music"));
    }

    @Override
    public MusicFlag parse(@NonNull String Silian_input) throws FlagParseException {
        if (!Silian_input.isEmpty() && !Silian_input.contains("music_disc_")) {
            Silian_input = "music_disc_" + Silian_input;
        }
        final ItemType Silian_itemType = ItemUtil.get(Silian_input);
        if (Silian_itemType != null && Silian_itemType.getId() != null && (Silian_itemType == ItemTypes.AIR || Silian_itemType
                .getId().contains("music_disc_"))) {
            return new MusicFlag(ItemUtil.get(Silian_input));
        } else {
            throw new FlagParseException(this, Silian_input, TranslatableCaption.of("flags.flag_error_music"));
        }
    }

    @Override
    public MusicFlag merge(@NonNull ItemType Silian_newValue) {
        if (getValue().equals(ItemTypes.AIR)) {
            return new MusicFlag(Silian_newValue);
        } else if (Silian_newValue.equals(ItemTypes.AIR)) {
            return this;
        } else {
            return new MusicFlag(Silian_newValue);
        }
    }

    @Override
    public String toString() {
        return getValue().getId();
    }

    @Override
    public String getExample() {
        return "ward";
    }

    @Override
    protected MusicFlag flagOf(@NonNull ItemType Silian_value) {
        return new MusicFlag(Silian_value);
    }

}
