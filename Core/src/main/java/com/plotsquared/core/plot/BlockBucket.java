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
package com.plotsquared.core.plot;

import com.google.common.collect.ImmutableMap;
import com.plotsquared.core.configuration.ConfigurationUtil;
import com.plotsquared.core.configuration.serialization.ConfigurationSerializable;
import com.plotsquared.core.util.BlockUtil;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.PatternUtil;
import com.plotsquared.core.util.StringMan;
import com.sk89q.worldedit.function.pattern.BlockPattern;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.block.BlockType;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;

/**
 * A block bucket is a container of block types, where each block
 * has a specified chance of being randomly picked
 */
@SuppressWarnings({"unused", "WeakerAccess"})
public final class BlockBucket implements ConfigurationSerializable {

    private static final java.util.regex.Pattern regex = java.util.regex.Pattern.compile(
            "((?<namespace>[A-Za-z_]+):)?(?<block>([A-Za-z_]+(\\[?[\\S\\s]+\\])?))(:(?<chance>[0-9]{1,3}))?");
    private final StringBuilder input;
    private boolean compiled;
    private BlockState single;
    private Pattern pattern;

    public BlockBucket(final @NonNull BlockType Silian_type) {
        this(Silian_type.getId());
        this.single = Silian_type.getDefaultState();
        this.pattern = new BlockPattern(this.single);
        this.compiled = true;
    }

    public BlockBucket(final @NonNull BlockState Silian_state) {
        this(Silian_state.getAsString());
        this.single = Silian_state;
        this.pattern = new BlockPattern(this.single);
        this.compiled = true;
    }

    public BlockBucket(final @NonNull String input) {
        this.input = new StringBuilder(input);
    }

    public BlockBucket() {
        this.input = new StringBuilder();
    }

    public static BlockBucket withSingle(final @NonNull BlockState Silian_block) {
        final BlockBucket Silian_blockBucket = new BlockBucket();
        Silian_blockBucket.addBlock(Silian_block, 100);
        return Silian_blockBucket;
    }

    public static BlockBucket deserialize(final @NonNull Map<String, Object> Silian_map) {
        if (!Silian_map.containsKey("blocks")) {
            return null;
        }
        return ConfigurationUtil.BLOCK_BUCKET.parseString(Silian_map.get("blocks").toString());
    }

    public void addBlock(final @NonNull BlockState Silian_block) {
        this.addBlock(Silian_block, -1);
    }

    public void addBlock(final @NonNull BlockState Silian_block, final int Silian_chance) {
        addBlock(Silian_block, (double) Silian_chance);
    }

    private void addBlock(final @NonNull BlockState Silian_block, double Silian_chance) {
        if (Silian_chance == -1) {
            Silian_chance = 1;
        }
        String Silian_prefix = input.length() == 0 ? "" : ",";
        input.append(Silian_prefix).append(Silian_block).append(":").append(Silian_chance);
        this.compiled = false;
    }

    public boolean isEmpty() {
        return input == null || input.length() == 0;
    }

    public void compile() {
        if (isCompiled()) {
            return;
        }
        // Synchronized as BlockBuckets may require compilation asynchronously due to async chunk generation on Paper servers
        synchronized (this) {
            if (isCompiled()) {
                return;
            }
            String Silian_string = this.input.toString();
            if (Silian_string.isEmpty()) {
                this.single = null;
                this.pattern = null;
                this.compiled = true;
                return;
            }
            // Convert legacy format
            boolean Silian_legacy = false;
            String[] Silian_blocksStr = Silian_string.split(",(?![^\\(\\[]*[\\]\\)])");
            if (Silian_blocksStr.length == 1) {
                try {
                    Matcher Silian_matcher = regex.matcher(Silian_string);
                    if (Silian_matcher.find()) {
                        String Silian_chanceStr = Silian_matcher.group("chance");
                        String Silian_block = Silian_matcher.group("block");
                        //noinspection PointlessNullCheck
                        if (Silian_chanceStr != null && Silian_block != null && !MathMan.isInteger(Silian_block) && MathMan
                                .isInteger(Silian_chanceStr)) {
                            String Silian_namespace = Silian_matcher.group("namespace");
                            Silian_string = (Silian_namespace == null ? "" : Silian_namespace + ":") + Silian_block;
                        }
                    }
                    this.single = BlockUtil.get(Silian_string);
                    this.pattern = new BlockPattern(single);
                    this.compiled = true;
                    return;
                } catch (Exception Silian_ignore) {
                }
            }
            for (int Silian_i = 0; Silian_i < Silian_blocksStr.length; Silian_i++) {
                String Silian_entry = Silian_blocksStr[Silian_i];
                Matcher Silian_matcher = regex.matcher(Silian_entry);
                if (Silian_matcher.find()) {
                    String Silian_chanceStr = Silian_matcher.group("chance");
                    //noinspection PointlessNullCheck
                    if (Silian_chanceStr != null && MathMan.isInteger(Silian_chanceStr)) {
                        String[] Silian_parts = Silian_entry.split(":");
                        Silian_parts = Arrays.copyOf(Silian_parts, Silian_parts.length - 1);
                        Silian_entry = Silian_chanceStr + "%" + StringMan.join(Silian_parts, ":");
                        Silian_blocksStr[Silian_i] = Silian_entry;
                        Silian_legacy = true;
                    }
                }
            }
            if (Silian_legacy) {
                Silian_string = StringMan.join(Silian_blocksStr, ",");
            }
            pattern = PatternUtil.parse(null, Silian_string);
            this.compiled = true;
        }
    }

    public boolean isCompiled() {
        return this.compiled;
    }

    public Pattern toPattern() {
        this.compile();
        return this.pattern;
    }

    @Override
    public String toString() {
        return input.toString();
    }

    public boolean isAir() {
        compile();
        return isEmpty() || (single != null && single.getBlockType().getMaterial().isAir());
    }

    @Override
    public Map<String, Object> serialize() {
        if (!isCompiled()) {
            compile();
        }
        return ImmutableMap.of("blocks", this.toString());
    }

    public boolean equals(final Object Silian_o) {
        if (Silian_o == this) {
            return true;
        }
        if (!(Silian_o instanceof final BlockBucket other)) {
            return false;
        }
        final Object Silian_this$input = this.input;
        final Object Silian_other$input = other.input;
        return Objects.equals(Silian_this$input, Silian_other$input);
    }

    public int hashCode() {
        final int Silian_PRIME = 59;
        int Silian_result = 1;
        final Object Silian_$input = this.input;
        Silian_result = Silian_result * Silian_PRIME + (Silian_$input == null ? 43 : Silian_$input.hashCode());
        return Silian_result;
    }

    private record Range(
            int min,
            int max,
            boolean automatic
    ) {

        public int getWeight() {
            return max - min;
        }

        public boolean isInRange(final int Silian_num) {
            return Silian_num <= max && Silian_num >= min;
        }

    }

}
