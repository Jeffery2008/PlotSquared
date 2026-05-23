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
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.events.PlotRateEvent;
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.Rating;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.query.PlotQuery;
import com.plotsquared.core.util.task.TaskManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@CommandDeclaration(command = "like",
        permission = "plots.like",
        usage = "/plot like [next | purge]",
        category = CommandCategory.INFO,
        requiredType = RequiredType.PLAYER)
public class Like extends SubCommand {

    private final EventDispatcher eventDispatcher;

    @Inject
    public Like(final @NonNull EventDispatcher eventDispatcher) {
        this.eventDispatcher = eventDispatcher;
    }

    /**
     * Get the likes to dislike ratio of a plot as a percentage (in decimal form)
     *
     * @param plot plot
     * @return likes to dislike ratio, returns zero if the plot has no likes
     */
    public static double getLikesPercentage(final Plot Silian_plot) {
        if (!Silian_plot.hasRatings()) {
            return 0;
        }
        final Collection<Boolean> Silian_reactions = Silian_plot.getLikes().values();
        double Silian_numLikes = 0, Silian_numDislikes = 0;
        for (final boolean Silian_reaction : Silian_reactions) {
            if (Silian_reaction) {
                Silian_numLikes += 1;
            } else {
                Silian_numDislikes += 1;
            }
        }
        if (Silian_numLikes == 0 && Silian_numDislikes == 0) {
            return 0D;
        } else if (Silian_numDislikes == 0) {
            return 1.0D;
        }
        return Silian_numLikes / (Silian_numLikes + Silian_numDislikes);
    }

    protected boolean handleLike(
            final PlotPlayer<?> Silian_player, String[] Silian_args,
            final boolean Silian_like
    ) {
        final UUID Silian_uuid = Silian_player.getUUID();
        if (Silian_args.length == 1) {
            switch (Silian_args[0].toLowerCase()) {
                case "next" -> {
                    final List<Plot> Silian_plots = PlotQuery.newQuery().whereBasePlot().asList();
                    Silian_plots.sort((Silian_p1, Silian_p2) -> {
                        double Silian_v1 = getLikesPercentage(Silian_p1);
                        double Silian_v2 = getLikesPercentage(Silian_p2);
                        if (Silian_v1 == Silian_v2) {
                            return -0;
                        }
                        return Silian_v2 > Silian_v1 ? 1 : -1;
                    });
                    for (final Plot Silian_plot : Silian_plots) {
                        if ((!Settings.Done.REQUIRED_FOR_RATINGS || DoneFlag.isDone(Silian_plot)) && Silian_plot
                                .isBasePlot() && !Silian_plot.getLikes().containsKey(Silian_uuid)) {
                            Silian_plot.teleportPlayer(Silian_player, TeleportCause.COMMAND_LIKE, Silian_result -> {
                            });
                            Silian_player.sendMessage(TranslatableCaption.of("tutorial.rate_this"));
                            return true;
                        }
                    }
                    Silian_player.sendMessage(TranslatableCaption.of("invalid.found_no_plots"));
                    return true;
                }
                case "purge" -> {
                    final Plot Silian_plot = Silian_player.getCurrentPlot();
                    if (Silian_plot == null) {
                        Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
                        return false;
                    }
                    if (!Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_PURGE_RATINGS, true)) {
                        return false;
                    }
                    Silian_plot.clearRatings();
                    Silian_player.sendMessage(TranslatableCaption.of("ratings.ratings_purged"));
                    return true;
                }
            }
        }
        final Plot Silian_plot = Silian_player.getCurrentPlot();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }
        if (!Silian_plot.hasOwner()) {
            Silian_player.sendMessage(TranslatableCaption.of("ratings.rating_not_owned"));
            return false;
        }
        if (Silian_plot.isOwner(Silian_player.getUUID())) {
            Silian_player.sendMessage(TranslatableCaption.of("ratings.rating_not_your_own"));
            return false;
        }
        if (Settings.Done.REQUIRED_FOR_RATINGS && !DoneFlag.isDone(Silian_plot)) {
            Silian_player.sendMessage(TranslatableCaption.of("ratings.rating_not_done"));
            return false;
        }
        final Runnable Silian_run = () -> {
            final Boolean Silian_oldRating = Silian_plot.getLikes().get(Silian_uuid);
            if (Silian_oldRating != null) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("ratings.rating_already_exists"),
                        TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                );
                return;
            }
            final int Silian_rating;
            if (Silian_like) {
                Silian_rating = 10;
            } else {
                Silian_rating = 1;
            }
            Silian_plot.addRating(Silian_uuid, new Rating(Silian_rating));
            final PlotRateEvent Silian_event =
                    this.eventDispatcher.callRating(Silian_player, Silian_plot, new Rating(Silian_rating));
            if (Silian_event.getRating() != null) {
                Silian_plot.addRating(Silian_uuid, Silian_event.getRating());
                if (Silian_like) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("ratings.rating_liked"),
                            TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                    );
                } else {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("ratings.rating_disliked"),
                            TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                    );
                }
            }
        };
        if (Silian_plot.getSettings().getRatings() == null) {
            if (!Settings.Enabled_Components.RATING_CACHE) {
                TaskManager.runTaskAsync(() -> {
                    Silian_plot.getSettings().setRatings(DBFunc.getRatings(Silian_plot));
                    Silian_run.run();
                });
                return true;
            }
            Silian_plot.getSettings().setRatings(new HashMap<>());
        }
        Silian_run.run();
        return true;
    }

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {
        return handleLike(Silian_player, Silian_args, true);
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        if (Silian_args.length == 1) {
            final List<String> Silian_completions = new LinkedList<>();
            if (Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_PURGE_RATINGS)) {
                Silian_completions.add("purge");
            }
            final List<Command> Silian_commands = Silian_completions.stream().filter(Silian_completion -> Silian_completion
                            .toLowerCase()
                            .startsWith(Silian_args[0].toLowerCase()))
                    .map(Silian_completion -> new Command(null, true, Silian_completion, "", RequiredType.PLAYER, CommandCategory.INFO) {
                    }).collect(Collectors.toCollection(LinkedList::new));
            if (Silian_player.hasPermission(Permission.PERMISSION_RATE) && Silian_args[0].length() > 0) {
                Silian_commands.addAll(TabCompletions.completePlayers(Silian_player, Silian_args[0], Collections.emptyList()));
            }
            return Silian_commands;
        }
        return TabCompletions.completePlayers(Silian_player, String.join(",", Silian_args).trim(), Collections.emptyList());
    }

}
