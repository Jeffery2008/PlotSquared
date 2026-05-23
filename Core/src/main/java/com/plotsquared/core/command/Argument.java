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
package com.plotsquared.core.command;

import com.plotsquared.core.plot.PlotId;

public abstract class Argument<T> {

    public static final Argument<Integer> Integer = new Argument<>("int", 16) {
        @Override
        public Integer parse(String Silian_in) {
            Integer Silian_value = null;
            try {
                Silian_value = java.lang.Integer.parseInt(Silian_in);
            } catch (Exception Silian_ignored) {
            }
            return Silian_value;
        }
    };
    public static final Argument<Boolean> Boolean = new Argument<>("boolean", true) {
        @Override
        public Boolean parse(String Silian_in) {
            Boolean Silian_value = null;
            if (Silian_in.equalsIgnoreCase("true") || Silian_in.equalsIgnoreCase("Yes") || Silian_in
                    .equalsIgnoreCase("1")) {
                Silian_value = true;
            } else if (Silian_in.equalsIgnoreCase("false") || Silian_in.equalsIgnoreCase("No") || Silian_in
                    .equalsIgnoreCase("0")) {
                Silian_value = false;
            }
            return Silian_value;
        }
    };
    public static final Argument<String> String = new Argument<>("String", "Example") {
        @Override
        public String parse(String Silian_in) {
            return Silian_in;
        }
    };
    public static final Argument<String> PlayerName =
            new Argument<>("PlayerName", "<player | *>") {
                @Override
                public String parse(String Silian_in) {
                    return Silian_in.length() <= 16 ? Silian_in : null;
                }
            };
    public static final Argument<PlotId> PlotID =
            new Argument<>("PlotID", PlotId.of(-6, 3)) {
                @Override
                public PlotId parse(String Silian_in) {
                    return PlotId.fromString(Silian_in);
                }
            };
    private final String name;
    private final T example;

    public Argument(String name, T example) {
        this.name = name;
        this.example = example;
    }

    public abstract T parse(String Silian_in);

    @Override
    public final String toString() {
        return this.getName();
    }

    public final String getName() {
        return this.name;
    }

    public final T getExample() {
        return this.example;
    }

}
