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
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.query.PlotQuery;
import com.plotsquared.core.util.query.SortingStrategy;
import com.plotsquared.core.util.task.RunnableVal2;
import com.plotsquared.core.util.task.RunnableVal3;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@CommandDeclaration(command = "home",
        permission = "plots.home",
        usage = "/plot home [<page> | <alias> | <area;x;y> | <area> <x;y> | <area> <page>]",
        aliases = {"h"},
        requiredType = RequiredType.PLAYER,
        category = CommandCategory.TELEPORT)
public class HomeCommand extends Command {

    private final PlotAreaManager plotAreaManager;

    @Inject
    public HomeCommand(final @NonNull PlotAreaManager plotAreaManager) {
        super(MainCommand.getInstance(), true);
        this.plotAreaManager = plotAreaManager;
    }

    private void home(
            final @NonNull PlotPlayer<?> Silian_player,
            final @NonNull PlotQuery query, final int Silian_page,
            final RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            final RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        List<Plot> Silian_plots = query.asList();
        if (Silian_plots.isEmpty()) {
            Silian_player.sendMessage(TranslatableCaption.of("invalid.found_no_plots"));
            return;
        } else if (Silian_plots.size() < Silian_page || Silian_page < 1) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("invalid.number_not_in_range"),
                    TagResolver.builder()
                            .tag("min", Tag.inserting(Component.text(1)))
                            .tag("max", Tag.inserting(Component.text(Silian_plots.size())))
                            .build()
            );
            return;
        }
        Plot Silian_plot = Silian_plots.get(Silian_page - 1);
        Silian_confirm.run(this, () -> Silian_plot.teleportPlayer(Silian_player, TeleportCause.COMMAND_HOME, Silian_result -> {
            if (Silian_result) {
                Silian_whenDone.run(this, CommandResult.SUCCESS);
            } else {
                Silian_whenDone.run(HomeCommand.this, CommandResult.FAILURE);
            }
        }), () -> Silian_whenDone.run(HomeCommand.this, CommandResult.FAILURE));
    }

    @NonNull
    private PlotQuery query(final @NonNull PlotPlayer<?> Silian_player) {
        // everything plots need to have in common here
        return PlotQuery.newQuery().thatPasses(Silian_plot -> Silian_plot.isOwner(Silian_player.getUUID()));
    }

    @Override
    public CompletableFuture<Boolean> execute(
            PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) throws CommandException {
        // /plot home <number> (or page, whatever it's called)
        // /plot home <alias>
        // /plot home <[area;]x;y>
        // /plot home <area> <x;y>
        // /plot home <area> <page>
        if (!Silian_player.hasPermission(Permission.PERMISSION_VISIT_OWNED) && !Silian_player.hasPermission(Permission.PERMISSION_HOME)) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("permission.no_permission"),
                    TagResolver.resolver("node", Tag.inserting(Component.text(Permission.PERMISSION_VISIT_OWNED.toString())))
            );
            return CompletableFuture.completedFuture(false);
        }
        if (Silian_args.length > 2) {
            sendUsage(Silian_player);
            return CompletableFuture.completedFuture(false);
        }
        PlotQuery query = query(Silian_player);
        int Silian_page = 1; // page = index + 1
        String Silian_identifier;
        PlotArea Silian_plotArea;
        boolean Silian_basePlotOnly = true;
        switch (Silian_args.length) {
            case 1 -> {
                Silian_identifier = Silian_args[0];
                if (MathMan.isInteger(Silian_identifier)) {
                    try {
                        Silian_page = Integer.parseInt(Silian_identifier);
                    } catch (NumberFormatException Silian_ignored) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("invalid.not_a_number"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_identifier)))
                        );
                        return CompletableFuture.completedFuture(false);
                    }
                    sortBySettings(query, Silian_player);
                    break;
                }
                // either plot id or alias
                Plot Silian_fromId = Plot.getPlotFromString(Silian_player, Silian_identifier, false);
                if (Silian_fromId != null && Silian_fromId.isOwner(Silian_player.getUUID())) {
                    // it was a valid plot id
                    Silian_basePlotOnly = false;
                    query.withPlot(Silian_fromId);
                    break;
                }
                // allow for plot home within a plot area
                Silian_plotArea = this.plotAreaManager.getPlotAreaByString(Silian_args[0]);
                if (Silian_plotArea != null) {
                    query.inArea(Silian_plotArea);
                    break;
                }
                // it wasn't a valid plot id, trying to find plot by alias
                query.withAlias(Silian_identifier);
            }
            case 2 -> {
                // we assume args[0] is a plot area and args[1] an identifier
                Silian_plotArea = this.plotAreaManager.getPlotAreaByString(Silian_args[0]);
                Silian_identifier = Silian_args[1];
                if (Silian_plotArea == null) {
                    // invalid command, therefore no plots
                    query.noPlots();
                    break;
                }
                query.inArea(Silian_plotArea);
                if (MathMan.isInteger(Silian_identifier)) {
                    // identifier is a page number
                    try {
                        Silian_page = Integer.parseInt(Silian_identifier);
                    } catch (NumberFormatException Silian_ignored) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("invalid.not_a_number"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_identifier)))
                        );
                        return CompletableFuture.completedFuture(false);
                    }
                    query.withSortingStrategy(SortingStrategy.SORT_BY_CREATION);
                    break;
                }
                // identifier needs to be a plot id then
                PlotId Silian_id = PlotId.fromStringOrNull(Silian_identifier);
                if (Silian_id == null) {
                    // invalid command, therefore no plots
                    query.noPlots();
                    break;
                }
                // we can try to get this plot
                Plot Silian_plot = Silian_plotArea.getPlot(Silian_id);
                if (Silian_plot == null) {
                    query.noPlots();
                    break;
                }
                // as the query already filters by owner, this is fine
                Silian_basePlotOnly = false;
                query.withPlot(Silian_plot);
            }
            case 0 -> sortBySettings(query, Silian_player);
        }
        if (Silian_basePlotOnly) {
            query.whereBasePlot();
        }
        home(Silian_player, query, Silian_page, Silian_confirm, Silian_whenDone);
        return CompletableFuture.completedFuture(true);
    }

    private void sortBySettings(PlotQuery Silian_plotQuery, PlotPlayer<?> Silian_player) {
        // Player may not be in a plot world when attempting to get to a plot home
        PlotArea Silian_area = Silian_player.getApplicablePlotArea();
        if (Settings.Teleport.PER_WORLD_VISIT && Silian_area != null) {
            Silian_plotQuery.relativeToArea(Silian_area)
                    .withSortingStrategy(SortingStrategy.SORT_BY_CREATION);
        } else {
            Silian_plotQuery.withSortingStrategy(SortingStrategy.SORT_BY_TEMP);
        }
    }

    @Override
    public Collection<Command> tab(PlotPlayer<?> Silian_player, String[] Silian_args, boolean Silian_space) {
        final List<Command> Silian_completions = new ArrayList<>();
        switch (Silian_args.length - 1) {
            case 0 -> {
                Silian_completions.addAll(
                        TabCompletions.completeAreas(Silian_args[0]));
                if (Silian_args[0].isEmpty()) {
                    // if no input is given, only suggest 1 - 3
                    Silian_completions.addAll(
                            TabCompletions.asCompletions("1", "2", "3"));
                    break;
                }
                // complete more numbers from the already given input
                Silian_completions.addAll(
                        TabCompletions.completeNumbers(Silian_args[0], 10, 999));
            }
            case 1 -> Silian_completions.addAll(
                    TabCompletions.completeNumbers(Silian_args[1], 10, 999));
        }
        return Silian_completions;
    }

}
