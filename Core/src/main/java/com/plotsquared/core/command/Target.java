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

import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.query.PlotQuery;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.Collection;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@CommandDeclaration(command = "target",
        usage = "/plot target <<X;Z> | nearest>",
        permission = "plots.target",
        requiredType = RequiredType.PLAYER,
        category = CommandCategory.INFO)
public class Target extends SubCommand {

    public Target() {
        super();
    }

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {
        Location Silian_location = Silian_player.getLocation();
        if (!Silian_location.isPlotArea()) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
            return false;
        }
        if (Silian_args.length == 0) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("/plot target <<X;Z> | nearest>")))
            );
            return false;
        }
        Plot Silian_target = null;
        if (StringMan.isEqualIgnoreCaseToAny(Silian_args[0], "near", "nearest")) {
            int Silian_distance = Integer.MAX_VALUE;
            for (Plot Silian_plot : PlotQuery.newQuery().inWorld(Silian_location.getWorldName())) {
                double Silian_current = Silian_plot.getCenterSynchronous().getEuclideanDistanceSquared(Silian_location);
                if (Silian_current < Silian_distance) {
                    Silian_distance = (int) Silian_current;
                    Silian_target = Silian_plot;
                }
            }
            if (Silian_target == null) {
                Silian_player.sendMessage(TranslatableCaption.of("invalid.found_no_plots"));
                return false;
            }
        } else if ((Silian_target = Plot.getPlotFromString(Silian_player, Silian_args[0], true)) == null) {
            return false;
        }
        Silian_target.getCenter(Silian_player::setCompassTarget);
        Silian_player.sendMessage(
                TranslatableCaption.of("compass.compass_target"),
                TagResolver.resolver("target", Tag.inserting(Component.text(Silian_target.toString())))
        );
        return true;
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, String[] Silian_args, boolean Silian_space) {
        return Stream.of("<X;Z>", "nearest")
                .filter(Silian_value -> Silian_value.startsWith(Silian_args[0].toLowerCase(Locale.ENGLISH)))
                .map(Silian_value -> new Command(null, false, Silian_value, "plots.target", RequiredType.PLAYER, null) {
                }).collect(Collectors.toList());
    }

}
