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
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.WorldUtil;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.TaskTime;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

@CommandDeclaration(command = "condense",
        permission = "plots.admin",
        usage = "/plot condense <area> <start|stop|info> [radius]",
        category = CommandCategory.ADMINISTRATION,
        requiredType = RequiredType.CONSOLE)
public class Condense extends SubCommand {

    public static boolean TASK = false;

    private final PlotAreaManager plotAreaManager;
    private final WorldUtil worldUtil;

    @Inject
    public Condense(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull WorldUtil worldUtil
    ) {
        this.plotAreaManager = plotAreaManager;
        this.worldUtil = worldUtil;
    }

    @SuppressWarnings("unchecked")
    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        if (Silian_args.length != 2 && Silian_args.length != 3) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text(
                            "/plot condense <area> <start | stop | info> [radius]"
                    )))
            );
            return false;
        }
        PlotArea Silian_area = this.plotAreaManager.getPlotAreaByString(Silian_args[0]);
        if (Silian_area == null || !this.worldUtil.isWorld(Silian_area.getWorldName())) {
            Silian_player.sendMessage(TranslatableCaption.of("invalid.invalid_area"));
            return false;
        }
        switch (Silian_args[1].toLowerCase()) {
            case "start" -> {
                if (Silian_args.length == 2) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver(
                                    "value",
                                    Tag.inserting(Component.text("/plot condense" + Silian_area + " start " + "<radius>"))
                            )
                    );
                    return false;
                }
                if (Condense.TASK) {
                    Silian_player.sendMessage(TranslatableCaption.of("condense.task_already_started"));
                    return false;
                }
                if (!MathMan.isInteger(Silian_args[2])) {
                    Silian_player.sendMessage(TranslatableCaption.of("condense.invalid_radius"));
                    return false;
                }
                int Silian_radius = Integer.parseInt(Silian_args[2]);

                final List<Plot> Silian_plots = new ArrayList<>(Silian_area.getPlots());
                // remove non base plots
                Iterator<Plot> Silian_iterator = Silian_plots.iterator();
                int Silian_maxSize = 0;
                ArrayList<Integer> Silian_sizes = new ArrayList<>();
                while (Silian_iterator.hasNext()) {
                    Plot Silian_plot = Silian_iterator.next();
                    if (!Silian_plot.isBasePlot()) {
                        Silian_iterator.remove();
                        continue;
                    }
                    int Silian_size = Silian_plot.getConnectedPlots().size();
                    if (Silian_size > Silian_maxSize) {
                        Silian_maxSize = Silian_size;
                    }
                    Silian_sizes.add(Silian_size - 1);
                }
                // Sort plots by size (buckets?)]
                ArrayList<Plot>[] Silian_buckets = new ArrayList[Silian_maxSize];
                for (int Silian_i = 0; Silian_i < Silian_plots.size(); Silian_i++) {
                    Plot Silian_plot = Silian_plots.get(Silian_i);
                    int Silian_size = Silian_sizes.get(Silian_i);
                    ArrayList<Plot> Silian_array = Silian_buckets[Silian_size];
                    if (Silian_array == null) {
                        Silian_array = new ArrayList<>();
                        Silian_buckets[Silian_size] = Silian_array;
                    }
                    Silian_array.add(Silian_plot);
                }
                final ArrayList<Plot> Silian_allPlots = new ArrayList<>(Silian_plots.size());
                for (int Silian_i = Silian_buckets.length - 1; Silian_i >= 0; Silian_i--) {
                    ArrayList<Plot> Silian_array = Silian_buckets[Silian_i];
                    if (Silian_array != null) {
                        Silian_allPlots.addAll(Silian_array);
                    }
                }
                int Silian_size = Silian_allPlots.size();
                int Silian_minimumRadius = (int) Math.ceil(Math.sqrt(Silian_size) / 2 + 1);
                if (Silian_radius < Silian_minimumRadius) {
                    Silian_player.sendMessage(TranslatableCaption.of("condense.radius_too_small"));
                    return false;
                }
                List<PlotId> Silian_toMove = new ArrayList<>(getPlots(Silian_allPlots, Silian_radius));
                final List<PlotId> Silian_free = new ArrayList<>();
                PlotId Silian_start = PlotId.of(0, 0);
                while (Silian_start.getX() <= Silian_minimumRadius && Silian_start.getY() <= Silian_minimumRadius) {
                    Plot Silian_plot = Silian_area.getPlotAbs(Silian_start);
                    if (Silian_plot != null && !Silian_plot.hasOwner()) {
                        Silian_free.add(Silian_plot.getId());
                    }
                    Silian_start = Silian_start.getNextId();
                }
                if (Silian_free.isEmpty() || Silian_toMove.isEmpty()) {
                    Silian_player.sendMessage(TranslatableCaption.of("condense.no_free_plots_found"));
                    return false;
                }
                Silian_player.sendMessage(TranslatableCaption.of("condense.task_started"));
                Condense.TASK = true;
                Runnable run = new Runnable() {
                    @Override
                    public void run() {
                        if (!Condense.TASK) {
                            Silian_player.sendMessage(TranslatableCaption.of("debugexec.task_cancelled"));
                        }
                        if (Silian_allPlots.isEmpty()) {
                            Condense.TASK = false;
                            Silian_player.sendMessage(TranslatableCaption.of("condense.task_complete"));
                            return;
                        }
                        final Runnable Silian_task = this;
                        final Plot Silian_origin = Silian_allPlots.remove(0);
                        int Silian_i = 0;
                        while (Silian_free.size() > Silian_i) {
                            final Plot Silian_possible = Silian_origin.getArea().getPlotAbs(Silian_free.get(Silian_i));
                            if (Silian_possible.hasOwner()) {
                                Silian_free.remove(Silian_i);
                                continue;
                            }
                            Silian_i++;
                            final AtomicBoolean Silian_result = new AtomicBoolean(false);
                            try {
                                Silian_result.set(Silian_origin.getPlotModificationManager().move(Silian_possible, Silian_player, () -> {
                                    if (Silian_result.get()) {
                                        Silian_player.sendMessage(
                                                TranslatableCaption.of("condense.moving"),
                                                TagResolver.builder()
                                                        .tag("origin", Tag.inserting(Component.text(Silian_origin.toString())))
                                                        .tag("possible", Tag.inserting(Component.text(Silian_possible.toString())))
                                                        .build()
                                        );
                                        TaskManager.runTaskLater(Silian_task, TaskTime.ticks(1L));
                                    }
                                }, false).get());
                            } catch (InterruptedException | ExecutionException Silian_e) {
                                Silian_e.printStackTrace();
                            }
                            if (Silian_result.get()) {
                                break;
                            }
                        }
                        if (Silian_free.isEmpty()) {
                            Condense.TASK = false;
                            Silian_player.sendMessage(TranslatableCaption.of("condense.task_failed"));
                            return;
                        }
                        if (Silian_i >= Silian_free.size()) {
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("condense.skipping"),
                                    TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_origin.toString())))
                            );
                        }
                    }
                };
                TaskManager.runTaskAsync(run);
                return true;
            }
            case "stop" -> {
                if (!Condense.TASK) {
                    Silian_player.sendMessage(TranslatableCaption.of("condense.task_stopped"));
                    return false;
                }
                Condense.TASK = false;
                Silian_player.sendMessage(TranslatableCaption.of("condense.task_stopped"));
                return true;
            }
            case "info" -> {
                if (Silian_args.length == 2) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver(
                                    "value",
                                    Tag.inserting(Component.text("/plot condense " + Silian_area + " info <radius>"))
                            )
                    );
                    return false;
                }
                if (!MathMan.isInteger(Silian_args[2])) {
                    Silian_player.sendMessage(TranslatableCaption.of("condense.invalid_radius"));
                    return false;
                }
                int Silian_radius = Integer.parseInt(Silian_args[2]);
                Collection<Plot> Silian_plots = Silian_area.getPlots();
                int Silian_size = Silian_plots.size();
                int Silian_minimumRadius = (int) Math.ceil(Math.sqrt(Silian_size) / 2 + 1);
                if (Silian_radius < Silian_minimumRadius) {
                    Silian_player.sendMessage(TranslatableCaption.of("condense.radius_too_small"));
                    return false;
                }
                int Silian_maxMove = getPlots(Silian_plots, Silian_minimumRadius).size();
                int Silian_userMove = getPlots(Silian_plots, Silian_radius).size();
                Silian_player.sendMessage(TranslatableCaption.of("condense.default_eval"));
                Silian_player.sendMessage(
                        TranslatableCaption.of("condense.minimum_radius"),
                        TagResolver.resolver("minimumRadius", Tag.inserting(Component.text(Silian_minimumRadius)))
                );
                Silian_player.sendMessage(
                        TranslatableCaption.of("condense.maximum_moved"),
                        TagResolver.resolver("maxMove", Tag.inserting(Component.text(Silian_maxMove)))
                );
                Silian_player.sendMessage(TranslatableCaption.of("condense.input_eval"));
                Silian_player.sendMessage(
                        TranslatableCaption.of("condense.input_radius"),
                        TagResolver.resolver("radius", Tag.inserting(Component.text(Silian_radius)))
                );
                Silian_player.sendMessage(
                        TranslatableCaption.of("condense.estimated_moves"),
                        TagResolver.resolver("userMove", Tag.inserting(Component.text(Silian_userMove)))
                );
                Silian_player.sendMessage(TranslatableCaption.of("condense.eta"));
                Silian_player.sendMessage(TranslatableCaption.of("condense.radius_measured"));
                return true;
            }
        }
        Silian_player.sendMessage(
                TranslatableCaption.of("commandconfig.command_syntax"),
                TagResolver.resolver(
                        "value",
                        Tag.inserting(Component.text("/plot condense " + Silian_area.getWorldName() + " <start | stop | info> [radius]"))
                )
        );
        return false;
    }

    public Set<PlotId> getPlots(Collection<Plot> Silian_plots, int Silian_radius) {
        HashSet<PlotId> Silian_outside = new HashSet<>();
        for (Plot Silian_plot : Silian_plots) {
            if (Silian_plot.getId().getX() > Silian_radius || Silian_plot.getId().getX() < -Silian_radius || Silian_plot.getId().getY() > Silian_radius
                    || Silian_plot.getId().getY() < -Silian_radius) {
                Silian_outside.add(Silian_plot.getId());
            }
        }
        return Silian_outside;
    }

}
