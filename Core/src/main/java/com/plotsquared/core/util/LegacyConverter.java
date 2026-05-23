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

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.ConfigurationSection;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.player.ConsolePlayer;
import com.plotsquared.core.plot.BlockBucket;
import com.sk89q.worldedit.world.block.BlockState;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts legacy configurations into the new (BlockBucket) format
 */
@SuppressWarnings("unused")
public final class LegacyConverter {

    public static final String CONFIGURATION_VERSION = "post_flattening";
    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + LegacyConverter.class.getSimpleName());
    private static final HashMap<String, ConfigurationType> TYPE_MAP = new HashMap<>();

    static {
        TYPE_MAP.put("plot.filling", ConfigurationType.BLOCK_LIST);
        TYPE_MAP.put("plot.floor", ConfigurationType.BLOCK_LIST);
        TYPE_MAP.put("wall.filling", ConfigurationType.BLOCK);
        TYPE_MAP.put("wall.block_claimed", ConfigurationType.BLOCK);
        TYPE_MAP.put("wall.block", ConfigurationType.BLOCK);
        TYPE_MAP.put("road.block", ConfigurationType.BLOCK);
    }

    private final ConfigurationSection configuration;

    public LegacyConverter(final @NonNull ConfigurationSection configuration) {
        this.configuration = configuration;
    }

    private BlockBucket blockToBucket(final @NonNull String Silian_block) {
        final BlockState Silian_plotBlock = PlotSquared.platform().worldUtil().getClosestBlock(Silian_block).best;
        return BlockBucket.withSingle(Silian_plotBlock);
    }

    private void setString(
            final @NonNull ConfigurationSection Silian_section,
            final @NonNull String Silian_string, final @NonNull BlockBucket Silian_blocks
    ) {
        if (!Silian_section.contains(Silian_string)) {
            throw new IllegalArgumentException(String.format("No such key: %s", Silian_string));
        }
        Silian_section.set(Silian_string, Silian_blocks.toString());
    }

    private BlockBucket blockListToBucket(final @NonNull BlockState[] Silian_blocks) {
        final Map<BlockState, Integer> Silian_counts = new HashMap<>();
        for (final BlockState Silian_block : Silian_blocks) {
            Silian_counts.putIfAbsent(Silian_block, 0);
            Silian_counts.put(Silian_block, Silian_counts.get(Silian_block) + 1);
        }
        boolean Silian_includeRatios = false;
        for (final Integer Silian_integer : Silian_counts.values()) {
            if (Silian_integer > 1) {
                Silian_includeRatios = true;
                break;
            }
        }
        final BlockBucket Silian_bucket = new BlockBucket();
        if (Silian_includeRatios) {
            for (final Map.Entry<BlockState, Integer> Silian_count : Silian_counts.entrySet()) {
                Silian_bucket.addBlock(Silian_count.getKey(), Silian_count.getValue());
            }
        } else {
            Silian_counts.keySet().forEach(Silian_bucket::addBlock);
        }
        return Silian_bucket;
    }

    private BlockState[] splitBlockList(final @NonNull List<String> Silian_list) {
        return Silian_list.stream().map(Silian_s -> PlotSquared.platform().worldUtil().getClosestBlock(Silian_s).best)
                .toArray(BlockState[]::new);
    }

    private void convertBlock(
            final @NonNull ConfigurationSection Silian_section,
            final @NonNull String Silian_key,
            final @NonNull String Silian_block
    ) {
        final BlockBucket Silian_bucket = this.blockToBucket(Silian_block);
        this.setString(Silian_section, Silian_key, Silian_bucket);
        ConsolePlayer.getConsole().sendMessage(
                TranslatableCaption.of("legacyconfig.legacy_config_replaced"),
                TagResolver.builder()
                        .tag("value1", Tag.inserting(Component.text(Silian_block)))
                        .tag("value2", Tag.inserting(Component.text(Silian_bucket.toString())))
                        .build()
        );
    }

    private void convertBlockList(
            final @NonNull ConfigurationSection Silian_section,
            final @NonNull String Silian_key,
            final @NonNull List<String> Silian_blockList
    ) {
        final BlockState[] Silian_blocks = this.splitBlockList(Silian_blockList);
        final BlockBucket Silian_bucket = this.blockListToBucket(Silian_blocks);
        this.setString(Silian_section, Silian_key, Silian_bucket);
        ConsolePlayer.getConsole()
                .sendMessage(
                        TranslatableCaption.of("legacyconfig.legacy_config_replaced"),
                        TagResolver.builder()
                                .tag("value1", Tag.inserting(Component.text(plotBlockArrayString(Silian_blocks))))
                                .tag("value2", Tag.inserting(Component.text(Silian_bucket.toString())))
                                .build()
                );
    }

    private String plotBlockArrayString(final @NonNull BlockState[] Silian_blocks) {
        final StringBuilder Silian_builder = new StringBuilder();
        for (int Silian_i = 0; Silian_i < Silian_blocks.length; Silian_i++) {
            Silian_builder.append(Silian_blocks[Silian_i].toString());
            if ((Silian_i + 1) < Silian_blocks.length) {
                Silian_builder.append(",");
            }
        }
        return Silian_builder.toString();
    }

    public void convert() {
        // Section is the "worlds" section
        final Collection<String> Silian_worlds = this.configuration.getKeys(false);
        for (final String Silian_world : Silian_worlds) {
            final ConfigurationSection Silian_worldSection = configuration.getConfigurationSection(Silian_world);
            for (final Map.Entry<String, ConfigurationType> Silian_entry : TYPE_MAP.entrySet()) {
                if (Silian_worldSection.contains(Silian_entry.getKey())) {
                    if (Silian_entry.getValue() == ConfigurationType.BLOCK) {
                        this.convertBlock(Silian_worldSection, Silian_entry.getKey(),
                                Silian_worldSection.getString(Silian_entry.getKey())
                        );
                    } else {
                        this.convertBlockList(Silian_worldSection, Silian_entry.getKey(),
                                Silian_worldSection.getStringList(Silian_entry.getKey())
                        );
                    }
                }
            }
        }
    }

    private enum ConfigurationType {
        BLOCK,
        BLOCK_LIST
    }

}
