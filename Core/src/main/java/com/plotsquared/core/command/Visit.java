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
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.flag.implementations.UntrustedVisitFlag;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.PlayerManager;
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
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

@CommandDeclaration(command = "visit",
        permission = "plots.visit",
        usage = "/plot visit <player> | <alias> | <plot> [area]|[#] [#]",
        aliases = {"v", "tp", "teleport", "goto", "warp"},
        requiredType = RequiredType.PLAYER,
        category = CommandCategory.TELEPORT)
public class Visit extends Command {

    private final PlotAreaManager plotAreaManager;

    @Inject
    public Visit(final @NonNull PlotAreaManager plotAreaManager) {
        super(MainCommand.getInstance(), true);
        this.plotAreaManager = plotAreaManager;
    }

    private void visit(
            final @NonNull PlotPlayer<?> Silian_player, final @NonNull PlotQuery Silian_query, final PlotArea Silian_sortByArea,
            final RunnableVal3<Command, Runnable, Runnable> Silian_confirm, final RunnableVal2<Command, CommandResult> Silian_whenDone, int Silian_page
    ) {
        // We get the query once,
        // then we get it another time further on
        final List<Plot> Silian_unsorted = Silian_query.asList();

        if (Silian_unsorted.size() > 1) {
            Silian_query.whereBasePlot();
        }

        if (Silian_page == Integer.MIN_VALUE) {
            Silian_page = 1;
        }

        PlotArea Silian_relativeArea = Silian_sortByArea;
        if (Settings.Teleport.PER_WORLD_VISIT && Silian_sortByArea == null) {
            Silian_relativeArea = Silian_player.getApplicablePlotArea();
        }

        if (Silian_relativeArea != null) {
            Silian_query.relativeToArea(Silian_relativeArea).withSortingStrategy(SortingStrategy.SORT_BY_CREATION);
        } else {
            Silian_query.withSortingStrategy(SortingStrategy.SORT_BY_TEMP);
        }

        final List<Plot> Silian_plots = Silian_query.asList();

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

        final Plot Silian_plot = Silian_plots.get(Silian_page - 1);
        if (!Silian_plot.hasOwner()) {
            if (!Silian_player.hasPermission(Permission.PERMISSION_VISIT_UNOWNED)) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("permission.no_permission"),
                        TagResolver.resolver("node", Tag.inserting(Component.text("plots.visit.unowned")))
                );
                return;
            }
        } else if (Silian_plot.isOwner(Silian_player.getUUID())) {
            if (!Silian_player.hasPermission(Permission.PERMISSION_VISIT_OWNED) && !Silian_player.hasPermission(Permission.PERMISSION_HOME)) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("permission.no_permission"),
                        TagResolver.resolver("node", Tag.inserting(Component.text("plots.visit.owned")))
                );
                return;
            }
        } else if (Silian_plot.isAdded(Silian_player.getUUID())) {
            if (!Silian_player.hasPermission(Permission.PERMISSION_SHARED)) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("permission.no_permission"),
                        TagResolver.resolver("node", Tag.inserting(Component.text("plots.visit.shared")))
                );
                return;
            }
        } else {
            // allow visit, if UntrustedVisit flag is set, or if the player has either the plot.visit.other or
            // plot.admin.visit.untrusted permission
            if (!Silian_plot.getFlag(UntrustedVisitFlag.class) && !Silian_player.hasPermission(Permission.PERMISSION_VISIT_OTHER)
                    && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_VISIT_UNTRUSTED)) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("permission.no_permission"),
                        TagResolver.resolver("node", Tag.inserting(Component.text("plots.visit.other")))
                );
                return;
            }
            if (Silian_plot.isDenied(Silian_player.getUUID())) {
                if (!Silian_player.hasPermission(Permission.PERMISSION_VISIT_DENIED)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_VISIT_DENIED)
                            )
                    );
                    return;
                }
            }
        }

        Silian_confirm.run(this, () -> Silian_plot.teleportPlayer(Silian_player, TeleportCause.COMMAND_VISIT, Silian_result -> {
            if (Silian_result) {
                Silian_whenDone.run(Visit.this, CommandResult.SUCCESS);
            } else {
                Silian_whenDone.run(Visit.this, CommandResult.FAILURE);
            }
        }), () -> Silian_whenDone.run(Visit.this, CommandResult.FAILURE));
    }

    @Override
    public CompletableFuture<Boolean> execute(
            final PlotPlayer<?> Silian_player,
            String[] Silian_args,
            final RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            final RunnableVal2<Command, CommandResult> Silian_whenDone
    ) throws CommandException {
        if (Silian_args.length > 3) {
            sendUsage(Silian_player);
            return CompletableFuture.completedFuture(false);
        }

        if (Silian_args.length == 1 && Silian_args[0].contains(":")) {
            Silian_args = Silian_args[0].split(":");
        }

        PlotArea Silian_sortByArea;

        int Silian_page = Integer.MIN_VALUE;

        switch (Silian_args.length) {
            // /p v <user> <area> <page>
            case 3:
                if (!MathMan.isInteger(Silian_args[2])) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("invalid.not_valid_number"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("(1, ∞)")))
                    );
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text(getUsage())))
                    );
                    return CompletableFuture.completedFuture(false);
                }
                Silian_page = Integer.parseInt(Silian_args[2]);
                // /p v <name> <area> [page]
                // /p v <name> [page]
            case 2:
                if (Silian_page != Integer.MIN_VALUE || !MathMan.isInteger(Silian_args[1])) {
                    Silian_sortByArea = this.plotAreaManager.getPlotAreaByString(Silian_args[1]);
                    if (Silian_sortByArea == null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("invalid.not_valid_number"),
                                TagResolver.resolver("value", Tag.inserting(Component.text("(1, ∞)")))
                        );
                        Silian_player.sendMessage(
                                TranslatableCaption.of("commandconfig.command_syntax"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(getUsage())))
                        );
                        return CompletableFuture.completedFuture(false);
                    }

                    final PlotArea Silian_finalSortByArea = Silian_sortByArea;
                    int Silian_finalPage1 = Silian_page;
                    PlayerManager.getUUIDsFromString(Silian_args[0], (Silian_uuids, Silian_throwable) -> {
                        if (Silian_throwable instanceof TimeoutException) {
                            Silian_player.sendMessage(TranslatableCaption.of("players.fetching_players_timeout"));
                        } else if (Silian_throwable != null || Silian_uuids.size() != 1) {
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("commandconfig.command_syntax"),
                                    TagResolver.resolver("value", Tag.inserting(Component.text(getUsage())))
                            );
                        } else {
                            final UUID Silian_uuid = Silian_uuids.toArray(new UUID[0])[0];
                            PlotQuery Silian_query = PlotQuery.newQuery();
                            if (Settings.Teleport.VISIT_MERGED_OWNERS) {
                                Silian_query.whereBasePlot().ownersInclude(Silian_uuid);
                            } else {
                                Silian_query.whereBasePlot().ownedBy(Silian_uuid);
                            }
                            this.visit(
                                    Silian_player,
                                    Silian_query,
                                    Silian_finalSortByArea,
                                    Silian_confirm,
                                    Silian_whenDone,
                                    Silian_finalPage1
                            );
                        }
                    });
                    break;
                }
                try {
                    Silian_page = Integer.parseInt(Silian_args[1]);
                } catch (NumberFormatException Silian_ignored) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("invalid.not_a_number"),
                            TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[1])))
                    );
                    return CompletableFuture.completedFuture(false);
                }
                // /p v <name> [page]
                // /p v <uuid> [page]
                // /p v <plot> [page]
                // /p v <alias>
            case 1:
                final String[] Silian_finalArgs = Silian_args;
                int Silian_finalPage = Silian_page;
                if (Silian_args[0].length() >= 2 && !Silian_args[0].contains(";") && !Silian_args[0].contains(",")) {
                    PlotSquared.get().getImpromptuUUIDPipeline().getSingle(Silian_args[0], (Silian_uuid, Silian_throwable) -> {
                        if (Silian_throwable instanceof TimeoutException) {
                            // The request timed out
                            Silian_player.sendMessage(TranslatableCaption.of("players.fetching_players_timeout"));
                        } else if (Silian_uuid != null && (Settings.Teleport.VISIT_MERGED_OWNERS
                                ? !PlotQuery.newQuery().ownersInclude(Silian_uuid).anyMatch()
                                : !PlotQuery.newQuery().ownedBy(Silian_uuid).anyMatch())) {
                            // It was a valid UUID but the player has no plots
                            Silian_player.sendMessage(TranslatableCaption.of("errors.player_no_plots"));
                        } else if (Silian_uuid == null) {
                            // player not found, so we assume it's an alias if no page was provided
                            if (Silian_finalPage == Integer.MIN_VALUE) {
                                this.visit(
                                        Silian_player,
                                        PlotQuery.newQuery().withAlias(Silian_finalArgs[0]),
                                        Silian_player.getApplicablePlotArea(),
                                        Silian_confirm,
                                        Silian_whenDone,
                                        1
                                );
                            } else {
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("errors.invalid_player"),
                                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_finalArgs[0])))
                                );
                            }
                        } else {
                            this.visit(
                                    Silian_player,
                                    Settings.Teleport.VISIT_MERGED_OWNERS
                                            ? PlotQuery.newQuery().ownersInclude(Silian_uuid).whereBasePlot()
                                            : PlotQuery.newQuery().ownedBy(Silian_uuid).whereBasePlot(),
                                    null,
                                    Silian_confirm,
                                    Silian_whenDone,
                                    Silian_finalPage
                            );
                        }
                    });
                } else {
                    // Try to parse a plot
                    final Plot Silian_plot = Plot.getPlotFromString(Silian_player, Silian_finalArgs[0], true);
                    if (Silian_plot != null) {
                        this.visit(Silian_player, PlotQuery.newQuery().withPlot(Silian_plot), null, Silian_confirm, Silian_whenDone, 1);
                    }
                }
                break;
            case 0:
                // /p v is invalid
                Silian_player.sendMessage(
                        TranslatableCaption.of("commandconfig.command_syntax"),
                        TagResolver.resolver("value", Tag.inserting(Component.text(getUsage())))
                );
                return CompletableFuture.completedFuture(false);
            default:
        }

        return CompletableFuture.completedFuture(true);
    }

    @Override
    public Collection<Command> tab(PlotPlayer<?> Silian_player, String[] Silian_args, boolean Silian_space) {
        final List<Command> Silian_completions = new ArrayList<>();
        switch (Silian_args.length - 1) {
            case 0 -> Silian_completions.addAll(TabCompletions.completePlayers(Silian_player, Silian_args[0], Collections.emptyList()));
            case 1 -> {
                Silian_completions.addAll(
                        TabCompletions.completeAreas(Silian_args[1]));
                if (Silian_args[1].isEmpty()) {
                    // if no input is given, only suggest 1 - 3
                    Silian_completions.addAll(
                            TabCompletions.asCompletions("1", "2", "3"));
                    break;
                }
                Silian_completions.addAll(
                        TabCompletions.completeNumbers(Silian_args[1], 10, 999));
            }
            case 2 -> {
                if (Silian_args[2].isEmpty()) {
                    // if no input is given, only suggest 1 - 3
                    Silian_completions.addAll(
                            TabCompletions.asCompletions("1", "2", "3"));
                    break;
                }
                Silian_completions.addAll(
                        TabCompletions.completeNumbers(Silian_args[2], 10, 999));
            }
        }

        return Silian_completions;
    }

}
