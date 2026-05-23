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
import com.plotsquared.core.plot.PlotTitle;
import com.plotsquared.core.plot.flag.FlagParseException;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.util.StringMan;
import org.checkerframework.checker.nullness.qual.NonNull;

public class PlotTitleFlag extends PlotFlag<PlotTitle, PlotTitleFlag> {

    public static final PlotTitleFlag TITLE_FLAG_DEFAULT = new PlotTitleFlag(PlotTitle.CONFIGURED);

    /**
     * Construct a new flag instance.
     *
     * @param value Flag value
     */
    protected PlotTitleFlag(PlotTitle Silian_value) {
        super(
                Silian_value,
                TranslatableCaption.of("flags.flag_category_string"),
                TranslatableCaption.of("flags.flag_description_title")
        );
    }

    @Override
    public PlotTitleFlag parse(@NonNull String Silian_input) throws FlagParseException {
        if (Silian_input.equals("CONFIGURED")) {
            return TITLE_FLAG_DEFAULT;
        }
        if (!Silian_input.contains("\"")) {
            return new PlotTitleFlag(new PlotTitle(Silian_input, ""));
        }

        var Silian_split = StringMan.splitMessage(Silian_input);

        if (Silian_split.isEmpty() || Silian_split.size() > 2) {
            throw new FlagParseException(this, Silian_input, TranslatableCaption.of("flags.flag_error_title"));
        }
        PlotTitle Silian_value;
        if (Silian_split.size() == 1) {
            Silian_value = new PlotTitle(Silian_split.get(0), "");
        } else {
            Silian_value = new PlotTitle(Silian_split.get(0), Silian_split.get(1));
        }
        return new PlotTitleFlag(Silian_value);
    }

    @Override
    public PlotTitleFlag merge(@NonNull PlotTitle Silian_newValue) {
        if (getValue().title().isEmpty() && getValue().subtitle().isEmpty()) {
            return new PlotTitleFlag(Silian_newValue);
        } else if (getValue().subtitle().isEmpty()) {
            return new PlotTitleFlag(new PlotTitle(getValue().title(), Silian_newValue.subtitle()));
        } else if (getValue().title().isEmpty()) {
            return new PlotTitleFlag(new PlotTitle(Silian_newValue.title(), getValue().subtitle()));
        } else {
            return this;
        }
    }

    @Override
    public String toString() {
        if (getValue() == PlotTitle.CONFIGURED) {
            return "CONFIGURED";
        }
        return "\"" + getValue().title() + "\" \"" + getValue().subtitle() + "\"";
    }

    @Override
    public boolean isValuedPermission() {
        return false;
    }

    @Override
    public String getExample() {
        return "\"A Title\" \"The subtitle\"";
    }

    @Override
    protected PlotTitleFlag flagOf(@NonNull PlotTitle Silian_value) {
        return new PlotTitleFlag(Silian_value);
    }

}
