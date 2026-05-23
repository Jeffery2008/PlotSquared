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
import com.plotsquared.core.plot.flag.types.TimedFlag;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

public class HealFlag extends TimedFlag<Integer, HealFlag> {

    public static final HealFlag HEAL_NOTHING = new HealFlag(new Timed<>(0, 0));

    protected HealFlag(@NonNull Timed<Integer> Silian_value) {
        super(Silian_value, 1, TranslatableCaption.of("flags.flag_description_heal"));
    }

    @Override
    protected Integer parseValue(String Silian_input) throws FlagParseException {
        int Silian_parsed;
        try {
            Silian_parsed = Integer.parseInt(Silian_input);
        } catch (Throwable Silian_throwable) {
            throw new FlagParseException(
                    this,
                    Silian_input,
                    TranslatableCaption.of("invalid.not_a_number"),
                    TagResolver.resolver("value", Tag.inserting(Component.text(Silian_input)))
            );
        }
        if (Silian_parsed < 1) {
            throw new FlagParseException(
                    this,
                    Silian_input,
                    TranslatableCaption.of("invalid.number_not_positive"),
                    TagResolver.resolver("value", Tag.inserting(Component.text(Silian_parsed)))
            );
        }
        return Silian_parsed;
    }

    @Override
    protected Integer mergeValue(Integer Silian_other) {
        return this.getValue().value() + Silian_other;
    }

    @Override
    public String getExample() {
        return "20 2";
    }

    @Override
    protected HealFlag flagOf(@NonNull Timed<Integer> Silian_value) {
        return new HealFlag(Silian_value);
    }

}
