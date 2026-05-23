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

import com.google.inject.Inject;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.events.PlotUnlinkEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.task.TaskManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

@CommandDeclaration(command = "unlink",
        aliases = {"u", "unmerge"},
        usage = "/plot unlink [createroads]",
        requiredType = RequiredType.PLAYER,
        category = CommandCategory.SETTINGS,
        confirmation = true)
public class Unlink extends SubCommand {

    private final EventDispatcher eventDispatcher;

    @Inject
    public Unlink(final @NonNull EventDispatcher eventDispatcher) {
        this.eventDispatcher = eventDispatcher;
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        Location Silian_location = Silian_player.getLocation();
        final Plot Silian_plot = Silian_location.getPlotAbs();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }
        if (!Silian_plot.hasOwner()) {
            Silian_player.sendMessage(TranslatableCaption.of("info.plot_unowned"));
            return false;
        }
        if (Silian_plot.getVolume() > Integer.MAX_VALUE) {
            Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_too_large"));
            return false;
        }
        if (!Silian_plot.isMerged()) {
            Silian_player.sendMessage(TranslatableCaption.of("merge.unlink_impossible"));
            return false;
        }
        final boolean Silian_createRoad;
        if (Silian_args.length != 0) {
            if (Silian_args.length != 1 || !StringMan.isEqualIgnoreCaseToAny(Silian_args[0], "true", "false")) {
                sendUsage(Silian_player);
                return false;
            }
            Silian_createRoad = Boolean.parseBoolean(Silian_args[0]);
        } else {
            Silian_createRoad = true;
        }

        PlotUnlinkEvent Silian_event = this.eventDispatcher
                .callUnlink(Silian_plot.getArea(), Silian_plot, Silian_createRoad, Silian_createRoad,
                        PlotUnlinkEvent.REASON.PLAYER_COMMAND
                );
        if (Silian_event.getEventResult() == Result.DENY) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("events.event_denied"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("Unlink")))
            );
            return true;
        }
        boolean Silian_force = Silian_event.getEventResult() == Result.FORCE;
        if (!Silian_force && !Silian_plot.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_UNLINK)) {
            Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
            return true;
        }
        Runnable Silian_runnable = () -> {
            if (!Silian_plot.getPlotModificationManager().unlinkPlot(Silian_createRoad, Silian_createRoad)) {
                Silian_player.sendMessage(TranslatableCaption.of("merge.unmerge_cancelled"));
                return;
            }
            Silian_player.sendMessage(TranslatableCaption.of("merge.unlink_success"));
            eventDispatcher.callPostUnlink(Silian_plot, PlotUnlinkEvent.REASON.PLAYER_COMMAND);
        };
        if (hasConfirmation(Silian_player)) {
            CmdConfirm.addPending(Silian_player, "/plot unlink " + Silian_plot.getId(), Silian_runnable);
        } else {
            TaskManager.runTask(Silian_runnable);
        }
        return true;
    }

}
