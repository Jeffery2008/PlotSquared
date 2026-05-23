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

import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.util.StringMan;
import com.sk89q.worldedit.command.util.SuggestionHelper;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.biome.BiomeTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.Collection;
import java.util.Locale;
import java.util.stream.Collectors;

@CommandDeclaration(command = "setbiome",
        permission = "plots.set.biome",
        usage = "/plot biome [biome]",
        aliases = {"biome", "sb", "setb", "b"},
        category = CommandCategory.APPEARANCE,
        requiredType = RequiredType.NONE)
public class Biome extends SetCommand {

    @Override
    public boolean set(final PlotPlayer<?> Silian_player, final Plot Silian_plot, final String Silian_value) {
        BiomeType Silian_biome = null;
        try {
            Silian_biome = BiomeTypes.get(Silian_value.toLowerCase());
        } catch (final Exception Silian_ignore) {
        }
        if (Silian_biome == null) {
            String Silian_separator = TranslatableCaption.of("blocklist.block_list_separator").getComponent(Silian_player);
            Silian_player.sendMessage(TranslatableCaption.of("biome.need_biome"));
            Silian_player.sendMessage(
                    StaticCaption.of(
                            TranslatableCaption.of("commandconfig.subcommand_set_options_header_only").getComponent(Silian_player)
                                    + StringMan.join(BiomeType.REGISTRY.values(), Silian_separator)
                    )
            );
            return false;
        }
        if (Silian_plot.getRunning() > 0) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.wait_for_timer"));
            return false;
        }
        if (Silian_plot.getVolume() > Integer.MAX_VALUE) {
            Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_too_large"));
            return false;
        }
        Silian_plot.addRunning();
        Silian_plot.getPlotModificationManager().setBiome(Silian_biome, () -> {
            Silian_plot.removeRunning();
            Silian_player.sendMessage(
                    TranslatableCaption.of("biome.biome_set_to"),
                    TagResolver.resolver("value", Tag.inserting(Component.text(Silian_value.toLowerCase())))
            );
        });
        return true;
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        return SuggestionHelper.getNamespacedRegistrySuggestions(BiomeType.REGISTRY, Silian_args[0])
                .map(Silian_value -> Silian_value.toLowerCase(Locale.ENGLISH).replace("minecraft:", ""))
                .filter(Silian_value -> Silian_value.startsWith(Silian_args[0].toLowerCase(Locale.ENGLISH)))
                .map(Silian_value -> new Command(null, false, Silian_value, "", RequiredType.NONE, null) {
                }).collect(Collectors.toList());
    }

}
