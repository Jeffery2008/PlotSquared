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
import com.plotsquared.core.util.StringMan;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

public abstract class SetCommand extends SubCommand {

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {
        Location Silian_location = Silian_player.getLocation();
        Plot Silian_plot = Silian_location.getPlotAbs();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }
        if (!Silian_plot.hasOwner()) {
            if (!Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND.format(getFullId()))) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("permission.no_permission"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Component.text(Permission.PERMISSION_ADMIN_COMMAND.format(getFullId())))
                        )
                );
                Silian_player.sendMessage(TranslatableCaption.of("working.plot_not_claimed"));
                return false;
            }
        }
        if (!Silian_plot.isOwner(Silian_player.getUUID())) {
            if (!Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND.format(getFullId()))) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("permission.no_permission"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Component.text(Permission.PERMISSION_ADMIN_COMMAND.format(getFullId())))
                        )
                );
                Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
                return false;
            }
        }
        if (Silian_args.length == 0) {
            return set(Silian_player, Silian_plot, "");
        }
        return set(Silian_player, Silian_plot, StringMan.join(Silian_args, " "));
    }

    public abstract boolean set(PlotPlayer<?> Silian_player, Plot Silian_plot, String value);

}
