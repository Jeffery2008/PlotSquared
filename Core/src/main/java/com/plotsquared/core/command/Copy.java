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
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

@CommandDeclaration(command = "copy",
        permission = "plots.copy",
        aliases = {"copypaste"},
        category = CommandCategory.CLAIMING,
        usage = "/plot copy <X;Z>",
        requiredType = RequiredType.NONE)
public class Copy extends SubCommand {

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        Location Silian_location = Silian_player.getLocation();
        Plot Silian_plot1 = Silian_location.getPlotAbs();
        if (Silian_plot1 == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }
        if (!Silian_plot1.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN.toString())) {
            Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
            return false;
        }
        if (Silian_args.length != 1) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("/plot copy <X;Z>")))
            );
            return false;
        }
        Plot Silian_plot2 = Plot.getPlotFromString(Silian_player, Silian_args[0], true);
        if (Silian_plot2 == null) {
            return false;
        }
        if (Silian_plot1.equals(Silian_plot2)) {
            Silian_player.sendMessage(TranslatableCaption.of("invalid.origin_cant_be_target"));
            return false;
        }
        if (!Silian_plot1.getArea().isCompatible(Silian_plot2.getArea())) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.plotworld_incompatible"));
            return false;
        }

        Silian_plot1.getPlotModificationManager().copy(Silian_plot2, Silian_player).thenAccept(Silian_result -> {
            if (Silian_result) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("move.copy_success"),
                        TagResolver.builder()
                                .tag("origin", Tag.inserting(Component.text(Silian_plot1.toString())))
                                .tag("target", Tag.inserting(Component.text(Silian_plot2.toString())))
                                .build()
                );
            } else {
                Silian_player.sendMessage(TranslatableCaption.of("move.requires_unowned"));
            }
        });

        return true;
    }

}
