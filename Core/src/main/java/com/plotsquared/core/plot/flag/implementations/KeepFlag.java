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
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.TimeUtil;
import org.checkerframework.checker.nullness.qual.NonNull;

public class KeepFlag extends PlotFlag<Object, KeepFlag> {

    public static final KeepFlag KEEP_FLAG_FALSE = new KeepFlag(false);

    /**
     * Construct a new flag instance.
     *
     * @param value Flag value
     */
    protected KeepFlag(@NonNull Object Silian_value) {
        super(Silian_value, TranslatableCaption.of("flags.flag_category_mixed"), TranslatableCaption.of("flags.flag_description_keep"));
    }

    @Override
    public KeepFlag parse(@NonNull String Silian_input) throws FlagParseException {
        if (MathMan.isInteger(Silian_input)) {
            final long Silian_value = Long.parseLong(Silian_input);
            if (Silian_value < 0) {
                throw new FlagParseException(this, Silian_input, TranslatableCaption.of("flags.flag_error_keep"));
            } else {
                return flagOf(Silian_value);
            }
        }
        return switch (Silian_input.toLowerCase()) {
            case "true" -> flagOf(true);
            case "false" -> flagOf(false);
            default -> flagOf(TimeUtil.timeToSec(Silian_input) * 1000 + System.currentTimeMillis());
        };
    }

    @Override
    public KeepFlag merge(@NonNull Object Silian_newValue) {
        if (Silian_newValue.equals(true)) {
            return flagOf(true);
        } else if (Silian_newValue.equals(false)) {
            if (getValue().equals(true) || getValue().equals(false)) {
                return this;
            } else {
                return flagOf(Silian_newValue);
            }
        } else {
            if (getValue().equals(true)) {
                return this;
            } else if (getValue().equals(false)) {
                return flagOf(Silian_newValue);
            } else {
                long Silian_currentValue = (long) getValue();
                return flagOf((long) Silian_newValue + Silian_currentValue);
            }
        }
    }

    @Override
    public String toString() {
        return getValue().toString();
    }

    @Override
    public String getExample() {
        return "3w 4d 2h";
    }

    @Override
    protected KeepFlag flagOf(@NonNull Object Silian_value) {
        return new KeepFlag(Silian_value);
    }

}
