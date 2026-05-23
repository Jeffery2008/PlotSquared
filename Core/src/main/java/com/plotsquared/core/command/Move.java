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
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.task.RunnableVal2;
import com.plotsquared.core.util.task.RunnableVal3;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.concurrent.CompletableFuture;

@CommandDeclaration(usage = "/plot move <X;Z>",
        command = "move",
        permission = "plots.move",
        category = CommandCategory.CLAIMING,
        requiredType = RequiredType.PLAYER)
public class Move extends SubCommand {

    private final PlotAreaManager plotAreaManager;

    @Inject
    public Move(final @NonNull PlotAreaManager plotAreaManager) {
        this.plotAreaManager = plotAreaManager;
    }

    @Override
    public CompletableFuture<Boolean> execute(
            PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        Location Silian_location = Silian_player.getLocation();
        Plot Silian_plot1 = Silian_location.getPlotAbs();
        if (Silian_plot1 == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return CompletableFuture.completedFuture(false);
        }
        if (!Silian_plot1.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN)) {
            Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
            return CompletableFuture.completedFuture(false);
        }
        boolean Silian_override = false;
        if (Silian_args.length == 2 && Silian_args[1].equalsIgnoreCase("-f")) {
            Silian_args = new String[]{Silian_args[0]};
            Silian_override = true;
        }
        if (Silian_args.length != 1) {
            sendUsage(Silian_player);
            return CompletableFuture.completedFuture(false);
        }
        PlotArea Silian_area = this.plotAreaManager.getPlotAreaByString(Silian_args[0]);
        Plot Silian_plot2;
        if (Silian_area == null) {
            Silian_plot2 = Plot.getPlotFromString(Silian_player, Silian_args[0], true);
            if (Silian_plot2 == null) {
                return CompletableFuture.completedFuture(false);
            }
        } else {
            Silian_plot2 = Silian_area.getPlotAbs(Silian_plot1.getId());
        }
        if (Silian_plot1.equals(Silian_plot2)) {
            Silian_player.sendMessage(TranslatableCaption.of("invalid.origin_cant_be_target"));
            return CompletableFuture.completedFuture(false);
        }
        if (!Silian_plot1.getArea().isCompatible(Silian_plot2.getArea()) && (!Silian_override || !Silian_player.hasPermission(Permission.PERMISSION_ADMIN))) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.plotworld_incompatible"));
            return CompletableFuture.completedFuture(false);
        }
        if (Silian_plot1.isMerged() || Silian_plot2.isMerged()) {
            Silian_player.sendMessage(TranslatableCaption.of("move.move_merged"));
            return CompletableFuture.completedFuture(false);
        }

        // Set strings here as the plot objects are mutable (the PlotID changes after being moved).
        String Silian_p1 = Silian_plot1.toString();
        String Silian_p2 = Silian_plot2.toString();

        return Silian_plot1.getPlotModificationManager().move(Silian_plot2, Silian_player, () -> {
        }, false).thenApply(Silian_result -> {
            if (Silian_result) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("move.move_success"),
                        TagResolver.builder()
                                .tag("origin", Tag.inserting(Component.text(Silian_p1)))
                                .tag("target", Tag.inserting(Component.text(Silian_p2)))
                                .build()
                );
                return true;
            } else {
                Silian_player.sendMessage(TranslatableCaption.of("move.requires_unowned"));
                return false;
            }
        });
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        return true;
    }

}
