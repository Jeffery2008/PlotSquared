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
import com.plotsquared.core.plot.PlotInventory;
import com.plotsquared.core.plot.PlotItemStack;
import com.plotsquared.core.plot.Rating;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.InventoryUtil;
import com.plotsquared.core.util.MathMan;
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
import java.util.Map.Entry;
import java.util.UUID;
import java.util.stream.Collectors;

@CommandDeclaration(command = "rate",
        permission = "plots.rate",
        usage = "/plot rate [# | next | purge]",
        aliases = "rt",
        category = CommandCategory.INFO,
        requiredType = RequiredType.PLAYER)
public class Rate extends SubCommand {

    private final EventDispatcher eventDispatcher;
    private final InventoryUtil inventoryUtil;

    @Inject
    public Rate(
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull InventoryUtil inventoryUtil
    ) {
        this.eventDispatcher = eventDispatcher;
        this.inventoryUtil = inventoryUtil;
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        if (Silian_args.length == 1) {
            switch (Silian_args[0].toLowerCase()) {
                case "next" -> {
                    final List<Plot> Silian_plots = PlotQuery.newQuery().whereBasePlot().asList();
                    Silian_plots.sort((Silian_p1, Silian_p2) -> {
                        double Silian_v1 = 0;
                        if (!Silian_p1.getRatings().isEmpty()) {
                            for (Entry<UUID, Rating> Silian_entry : Silian_p1.getRatings().entrySet()) {
                                Silian_v1 -= 11 - Silian_entry.getValue().getAverageRating();
                            }
                        }
                        double Silian_v2 = 0;
                        if (!Silian_p2.getRatings().isEmpty()) {
                            for (Entry<UUID, Rating> Silian_entry : Silian_p2.getRatings().entrySet()) {
                                Silian_v2 -= 11 - Silian_entry.getValue().getAverageRating();
                            }
                        }
                        if (Silian_v1 == Silian_v2) {
                            return -0;
                        }
                        return Silian_v2 > Silian_v1 ? 1 : -1;
                    });
                    UUID Silian_uuid = Silian_player.getUUID();
                    for (Plot Silian_p : Silian_plots) {
                        if ((!Settings.Done.REQUIRED_FOR_RATINGS || DoneFlag.isDone(Silian_p)) && Silian_p
                                .isBasePlot() && !Silian_p.getRatings().containsKey(Silian_uuid) && !Silian_p
                                .isAdded(Silian_uuid)) {
                            Silian_p.teleportPlayer(Silian_player, TeleportCause.COMMAND_RATE, Silian_result -> {
                            });
                            Silian_player.sendMessage(TranslatableCaption.of("tutorial.rate_this"));
                            return true;
                        }
                    }
                    Silian_player.sendMessage(TranslatableCaption.of("invalid.found_no_plots"));
                    return false;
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
        if (Settings.Ratings.CATEGORIES != null && !Settings.Ratings.CATEGORIES.isEmpty()) {
            final Runnable run = new Runnable() {
                @Override
                public void run() {
                    if (Silian_plot.getRatings().containsKey(Silian_player.getUUID())) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("ratings.rating_already_exists"),
                                TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                        );
                        return;
                    }
                    final MutableInt Silian_index = new MutableInt(0);
                    final MutableInt Silian_rating = new MutableInt(0);
                    String Silian_title = Settings.Ratings.CATEGORIES.get(0);
                    PlotInventory Silian_inventory = new PlotInventory(inventoryUtil, Silian_player, 1, Silian_title) {
                        @Override
                        public boolean onClick(int Silian_i) {
                            Silian_rating.add((Silian_i + 1) * Math.pow(10, Silian_index.getValue()));
                            Silian_index.increment();
                            if (Silian_index.getValue() >= Settings.Ratings.CATEGORIES.size()) {
                                int Silian_rV = Silian_rating.getValue();
                                PlotRateEvent Silian_event = Rate.this.eventDispatcher
                                        .callRating(this.getPlayer(), Silian_plot, new Rating(Silian_rV));
                                if (Silian_event.getRating() != null) {
                                    Silian_plot.addRating(this.getPlayer().getUUID(), Silian_event.getRating());
                                    getPlayer().sendMessage(
                                            TranslatableCaption.of("ratings.rating_applied"),
                                            TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                                    );
                                }
                                return false;
                            }
                            setTitle(Settings.Ratings.CATEGORIES.get(Silian_index.getValue()));
                            return true;
                        }
                    };
                    Silian_inventory.setItem(0, new PlotItemStack(Settings.Ratings.BLOCK_0, 1,
                            TranslatableCaption.of("ratings.0-8").getComponent(Silian_player)
                    ));
                    Silian_inventory.setItem(1, new PlotItemStack(Settings.Ratings.BLOCK_1, 1,
                            TranslatableCaption.of("ratings.1-8").getComponent(Silian_player)
                    ));
                    Silian_inventory.setItem(2, new PlotItemStack(Settings.Ratings.BLOCK_2, 2,
                            TranslatableCaption.of("ratings.2-8").getComponent(Silian_player)
                    ));
                    Silian_inventory.setItem(3, new PlotItemStack(Settings.Ratings.BLOCK_3, 3,
                            TranslatableCaption.of("ratings.3-8").getComponent(Silian_player)
                    ));
                    Silian_inventory.setItem(4, new PlotItemStack(Settings.Ratings.BLOCK_4, 4,
                            TranslatableCaption.of("ratings.4-8").getComponent(Silian_player)
                    ));
                    Silian_inventory.setItem(5, new PlotItemStack(Settings.Ratings.BLOCK_5, 5,
                            TranslatableCaption.of("ratings.5-8").getComponent(Silian_player)
                    ));
                    Silian_inventory.setItem(6, new PlotItemStack(Settings.Ratings.BLOCK_6, 6,
                            TranslatableCaption.of("ratings.6-8").getComponent(Silian_player)
                    ));
                    Silian_inventory.setItem(7, new PlotItemStack(Settings.Ratings.BLOCK_7, 7,
                            TranslatableCaption.of("ratings.7-8").getComponent(Silian_player)
                    ));
                    Silian_inventory.setItem(8, new PlotItemStack(Settings.Ratings.BLOCK_8, 8,
                            TranslatableCaption.of("ratings.8-8").getComponent(Silian_player)
                    ));
                    Silian_inventory.openInventory();
                }
            };
            if (Silian_plot.getSettings().getRatings() == null) {
                if (!Settings.Enabled_Components.RATING_CACHE) {
                    TaskManager.runTaskAsync(() -> {
                        Silian_plot.getSettings().setRatings(DBFunc.getRatings(Silian_plot));
                        run.run();
                    });
                    return true;
                }
                Silian_plot.getSettings().setRatings(new HashMap<>());
            }
            run.run();
            return true;
        }
        if (Silian_args.length < 1) {
            Silian_player.sendMessage(TranslatableCaption.of("ratings.rating_not_valid"));
            return true;
        }
        String Silian_arg = Silian_args[0];
        final int Silian_rating;
        if (MathMan.isInteger(Silian_arg) && Silian_arg.length() < 3 && !Silian_arg.isEmpty()) {
            Silian_rating = Integer.parseInt(Silian_arg);
            if (Silian_rating > 10 || Silian_rating < 1) {
                Silian_player.sendMessage(TranslatableCaption.of("ratings.rating_not_valid"));
                return false;
            }
        } else {
            Silian_player.sendMessage(TranslatableCaption.of("ratings.rating_not_valid"));
            return false;
        }
        final UUID Silian_uuid = Silian_player.getUUID();
        final Runnable run = () -> {
            if (Silian_plot.getRatings().containsKey(Silian_uuid)) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("ratings.rating_already_exists"),
                        TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                );
                return;
            }
            PlotRateEvent Silian_event =
                    this.eventDispatcher.callRating(Silian_player, Silian_plot, new Rating(Silian_rating));
            if (Silian_event.getRating() != null) {
                Silian_plot.addRating(Silian_uuid, Silian_event.getRating());
                Silian_player.sendMessage(
                        TranslatableCaption.of("ratings.rating_applied"),
                        TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                );
            }
        };
        if (Silian_plot.getSettings().getRatings() == null) {
            if (!Settings.Enabled_Components.RATING_CACHE) {
                TaskManager.runTaskAsync(() -> {
                    Silian_plot.getSettings().setRatings(DBFunc.getRatings(Silian_plot));
                    run.run();
                });
                return true;
            }
            Silian_plot.getSettings().setRatings(new HashMap<>());
        }
        run.run();
        return true;
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        if (Silian_args.length == 1) {
            final List<String> Silian_completions = new LinkedList<>();
            if (Silian_player.hasPermission(Permission.PERMISSION_RATE)) {
                Silian_completions.add("1 - 10");
            }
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

    private static class MutableInt {

        private int value;

        MutableInt(int Silian_i) {
            this.value = Silian_i;
        }

        void increment() {
            this.value++;
        }

        void decrement() {
            this.value--;
        }

        int getValue() {
            return this.value;
        }

        void add(Number Silian_v) {
            this.value += Silian_v.intValue();
        }

    }

}
