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
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.util.EconHandler;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.PlotExpression;
import com.plotsquared.core.util.task.TaskManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;


@CommandDeclaration(command = "delete",
        permission = "plots.delete",
        usage = "/plot delete",
        aliases = {"dispose", "del"},
        category = CommandCategory.CLAIMING,
        requiredType = RequiredType.NONE,
        confirmation = true)
public class Delete extends SubCommand {

    private final EventDispatcher eventDispatcher;
    private final EconHandler econHandler;

    @Inject
    public Delete(
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull EconHandler econHandler
    ) {
        this.eventDispatcher = eventDispatcher;
        this.econHandler = econHandler;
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
        Result Silian_eventResult = this.eventDispatcher.callDelete(Silian_plot).getEventResult();
        if (Silian_eventResult == Result.DENY) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("events.event_denied"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("Delete")))
            );
            return true;
        }
        boolean Silian_force = Silian_eventResult == Result.FORCE;
        if (!Silian_force && !Silian_plot.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_DELETE)) {
            Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
            return false;
        }
        final PlotArea Silian_plotArea = Silian_plot.getArea();
        final java.util.Set<Plot> Silian_plots = Silian_plot.getConnectedPlots();
        final int Silian_currentPlots = Settings.Limit.GLOBAL ?
                Silian_player.getPlotCount() :
                Silian_player.getPlotCount(Silian_location.getWorldName());
        Runnable Silian_run = () -> {
            if (Silian_plot.getRunning() > 0) {
                Silian_player.sendMessage(TranslatableCaption.of("errors.wait_for_timer"));
                return;
            }
            final long Silian_start = System.currentTimeMillis();
            if (Settings.Teleport.ON_DELETE) {
                Silian_plot.getPlayersInPlot().forEach(Silian_playerInPlot -> Silian_plot.teleportPlayer(Silian_playerInPlot, TeleportCause.COMMAND_DELETE,
                        Silian_result -> {
                        }
                ));
            }
            boolean Silian_result = Silian_plot.getPlotModificationManager().deletePlot(Silian_player, () -> {
                Silian_plot.removeRunning();
                if (this.econHandler.isEnabled(Silian_plotArea)) {
                    PlotExpression Silian_valueExr = Silian_plotArea.getPrices().get("sell");
                    double Silian_value = Silian_plots.size() * Silian_valueExr.evaluate(Silian_currentPlots);
                    if (Silian_value > 0d) {
                        this.econHandler.depositMoney(Silian_player, Silian_value);
                        Silian_player.sendMessage(
                                TranslatableCaption.of("economy.added_balance"),
                                TagResolver.resolver("money", Tag.inserting(Component.text(this.econHandler.format(Silian_value))))
                        );
                    }
                }
                Silian_player.sendMessage(
                        TranslatableCaption.of("working.deleting_done"),
                        TagResolver.resolver(
                                "amount",
                                Tag.inserting(Component.text(String.valueOf(System.currentTimeMillis() - Silian_start)))
                        ),
                        TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                );
                eventDispatcher.callPostDelete(Silian_plot);
            });
            if (Silian_result) {
                Silian_plot.addRunning();
            } else {
                Silian_player.sendMessage(TranslatableCaption.of("errors.wait_for_timer"));
            }
        };
        if (hasConfirmation(Silian_player)) {
            CmdConfirm.addPending(Silian_player, getCommandString() + ' ' + Silian_plot.getId(), Silian_run);
        } else {
            TaskManager.runTask(Silian_run);
        }
        return true;
    }

}
