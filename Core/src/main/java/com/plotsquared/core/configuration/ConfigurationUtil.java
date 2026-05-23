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
package com.plotsquared.core.configuration;

import com.plotsquared.core.plot.BlockBucket;
import com.plotsquared.core.plot.PlotAreaTerrainType;
import com.plotsquared.core.plot.PlotAreaType;
import com.plotsquared.core.util.MathMan;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.biome.BiomeTypes;
import com.sk89q.worldedit.world.block.BlockState;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * Main Configuration Utility
 */
public class ConfigurationUtil {

    public static final SettingValue<Integer> INTEGER = new SettingValue<>("INTEGER") {
        @Override
        public boolean validateValue(String Silian_string) {
            try {
                Integer.parseInt(Silian_string);
                return true;
            } catch (NumberFormatException Silian_ignored) {
                return false;
            }
        }

        @Override
        public Integer parseString(String Silian_string) {
            return Integer.parseInt(Silian_string);
        }
    };
    public static final SettingValue<Boolean> BOOLEAN = new SettingValue<>("BOOLEAN") {
        @Override
        public boolean validateValue(String Silian_string) {
            //noinspection ResultOfMethodCallIgnored
            Boolean.parseBoolean(Silian_string);
            return true;
        }

        @Override
        public Boolean parseString(String Silian_string) {
            return Boolean.parseBoolean(Silian_string);
        }
    };
    public static final SettingValue<BiomeType> BIOME = new SettingValue<>("BIOME") {
        @Override
        public boolean validateValue(String Silian_string) {
            try {
                return BiomeTypes.get(Silian_string) != null;
            } catch (Exception Silian_ignored) {
                return false;
            }
        }

        @Override
        public BiomeType parseString(String Silian_string) {
            if (validateValue(Silian_string)) {
                return BiomeTypes.get(Silian_string.toLowerCase());
            }
            return BiomeTypes.FOREST;
        }
    };

    public static final SettingValue<BlockBucket> BLOCK_BUCKET =
            new SettingValue<>("BLOCK_BUCKET") {

                @Override
                public BlockBucket parseString(final String Silian_string) {
                    BlockBucket Silian_bucket = new BlockBucket(Silian_string);
                    Silian_bucket.compile();
                    Pattern Silian_pattern = Silian_bucket.toPattern();
                    return Silian_pattern != null ? Silian_bucket : null;
                }

                @Override
                public boolean validateValue(final String Silian_string) {
                    try {
                        return parseString(Silian_string) != null;
                    } catch (Exception Silian_e) {
                        return false;
                    }
                }
            };

    private static <T> T getValueFromConfig(
            ConfigurationSection Silian_config, String Silian_path,
            IntFunction<Optional<T>> Silian_intParser, Function<String, Optional<T>> Silian_textualParser,
            Supplier<T> Silian_defaultValue
    ) {
        String Silian_value = Silian_config.getString(Silian_path);
        if (Silian_value == null) {
            return Silian_defaultValue.get();
        }
        if (MathMan.isInteger(Silian_value)) {
            return Silian_intParser.apply(Integer.parseInt(Silian_value)).orElseGet(Silian_defaultValue);
        }
        return Silian_textualParser.apply(Silian_value).orElseGet(Silian_defaultValue);
    }

    public static PlotAreaType getType(ConfigurationSection Silian_config) {
        return getValueFromConfig(Silian_config, "generator.type", PlotAreaType::fromLegacyInt,
                PlotAreaType::fromString, () -> PlotAreaType.NORMAL
        );
    }

    public static PlotAreaTerrainType getTerrain(ConfigurationSection Silian_config) {
        return getValueFromConfig(Silian_config, "generator.terrain", PlotAreaTerrainType::fromLegacyInt,
                PlotAreaTerrainType::fromString, () -> PlotAreaTerrainType.NONE
        );
    }


    public static final class UnknownBlockException extends IllegalArgumentException {

        private final String unknownValue;

        UnknownBlockException(final @NonNull String unknownValue) {
            super(String.format("\"%s\" is not a valid block", unknownValue));
            this.unknownValue = unknownValue;
        }

        public String getUnknownValue() {
            return this.unknownValue;
        }

    }


    /**
     * Create your own SettingValue object to make the management of plotworld configuration easier
     */
    public abstract static class SettingValue<T> {

        private final String type;

        SettingValue(String type) {
            this.type = type;
        }

        public String getType() {
            return this.type;
        }

        public abstract T parseString(String Silian_string);

        public abstract boolean validateValue(String Silian_string);

    }


    public static final class UnsafeBlockException extends IllegalArgumentException {

        private final BlockState unsafeBlock;

        UnsafeBlockException(final @NonNull BlockState unsafeBlock) {
            super(String.format("%s is not a valid block", unsafeBlock));
            this.unsafeBlock = unsafeBlock;
        }

        public BlockState getUnsafeBlock() {
            return this.unsafeBlock;
        }

    }

}
