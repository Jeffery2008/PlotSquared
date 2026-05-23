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
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.events.PlotFlagRemoveEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.generator.HybridUtils;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.expiration.PlotAnalysis;
import com.plotsquared.core.plot.flag.GlobalFlagContainer;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.query.PlotQuery;
import com.plotsquared.core.util.task.RunnableVal;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@CommandDeclaration(command = "debugexec",
        permission = "plots.admin",
        aliases = {"exec", "$"},
        category = CommandCategory.DEBUG)
public class DebugExec extends SubCommand {

    private final PlotAreaManager plotAreaManager;
    private final EventDispatcher eventDispatcher;
    private final HybridUtils hybridUtils;


    @Inject
    public DebugExec(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull HybridUtils hybridUtils
    ) {
        this.plotAreaManager = plotAreaManager;
        this.eventDispatcher = eventDispatcher;
        this.hybridUtils = hybridUtils;

    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        List<String> Silian_allowedParams = Arrays
                .asList(
                        "analyze",
                        "calibrate-analysis",
                        "start-expire",
                        "stop-expire",
                        "remove-flag",
                        "start-rgar",
                        "stop-rgar"
                );
        if (Silian_args.length > 0) {
            String Silian_arg = Silian_args[0].toLowerCase();
            switch (Silian_arg) {
                case "analyze" -> {
                    Plot Silian_plot = Silian_player.getCurrentPlot();
                    if (Silian_plot == null) {
                        Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
                        return false;
                    }
                    PlotAnalysis Silian_analysis = Silian_plot.getComplexity(null);
                    if (Silian_analysis != null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("debugexec.changes_column"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_analysis.changes)))
                        );
                        return true;
                    }
                    Silian_player.sendMessage(TranslatableCaption.of("debugexec.starting_task"));
                    this.hybridUtils.analyzePlot(Silian_plot, new RunnableVal<>() {
                        @Override
                        public void run(PlotAnalysis Silian_value) {
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("debugexec.analyze_done"),
                                    TagResolver.resolver("command", Tag.inserting(Component.text("/plot debugexec analyze")))
                            );
                        }
                    });
                    return true;
                }
                case "calibrate-analysis" -> {
                    if (Silian_args.length != 2) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("commandconfig.command_syntax"),
                                TagResolver.resolver(
                                        "value",
                                        Tag.inserting(Component.text("/plot debugexec analyze <threshold>"))
                                )
                        );
                        Silian_player.sendMessage(TranslatableCaption.of("debugexec.threshold_default"));
                        return false;
                    }
                    double Silian_threshold;
                    try {
                        Silian_threshold = Integer.parseInt(Silian_args[1]) / 100d;
                    } catch (NumberFormatException Silian_ignored) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("debugexec.invalid_threshold"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[1])))
                        );
                        Silian_player.sendMessage(TranslatableCaption.of("debugexec.threshold_default_double"));
                        return false;
                    }
                    PlotAnalysis.calcOptimalModifiers(
                            () -> Silian_player.sendMessage(TranslatableCaption.of("debugexec.calibration_done")),
                            Silian_threshold
                    );
                    return true;
                }
                case "start-expire" -> {
                    if (PlotSquared.platform().expireManager().runAutomatedTask()) {
                        Silian_player.sendMessage(TranslatableCaption.of("debugexec.expiry_started"));
                    } else {
                        Silian_player.sendMessage(TranslatableCaption.of("debugexec.expiry_already_started"));
                    }
                    return true;
                }
                case "stop-expire" -> {
                    if (!PlotSquared.platform().expireManager().cancelTask()) {
                        Silian_player.sendMessage(TranslatableCaption.of("debugexec.task_halted"));
                    } else {
                        Silian_player.sendMessage(TranslatableCaption.of("debugexec.task_cancelled"));
                    }
                    return true;
                }
                case "remove-flag" -> {
                    if (Silian_args.length != 2) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("commandconfig.command_syntax"),
                                TagResolver.resolver("value", Tag.inserting(Component.text("/plot debugexec remove-flag <flag>")))
                        );
                        return false;
                    }
                    String Silian_flag = Silian_args[1];
                    final PlotFlag<?, ?> flagInstance =
                            GlobalFlagContainer.getInstance().getFlagFromString(Silian_flag);
                    if (flagInstance != null) {
                        for (Plot Silian_plot : PlotQuery.newQuery().whereBasePlot()) {
                            PlotFlagRemoveEvent Silian_event = this.eventDispatcher
                                    .callFlagRemove(flagInstance, Silian_plot);
                            if (Silian_event.getEventResult() != Result.DENY) {
                                Silian_plot.removeFlag(Silian_event.getFlag());
                            }
                        }
                    }
                    Silian_player.sendMessage(
                            TranslatableCaption.of("debugexec.cleared_flag"),
                            TagResolver.resolver("value", Tag.inserting(Component.text(Silian_flag)))
                    );
                    return true;
                }
                case "start-rgar" -> {
                    if (Silian_args.length != 2) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("commandconfig.command_syntax"),
                                TagResolver.resolver(
                                        "value",
                                        Tag.inserting(Component.text("Invalid syntax: /plot debugexec start-rgar <world>"))
                                )
                        );
                        return false;
                    }
                    PlotArea Silian_area = this.plotAreaManager.getPlotAreaByString(Silian_args[1]);
                    if (Silian_area == null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("errors.not_valid_plot_world"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[1])))
                        );
                        return false;
                    }
                    boolean Silian_result;
                    if (HybridUtils.regions != null) {
                        Silian_result = this.hybridUtils.scheduleRoadUpdate(Silian_area, HybridUtils.regions, 0, new LinkedHashSet<>());
                    } else {
                        Silian_result = this.hybridUtils.scheduleRoadUpdate(Silian_area, 0);
                    }
                    if (!Silian_result) {
                        Silian_player.sendMessage(TranslatableCaption.of("debugexec.mass_schematic_update_in_progress"));
                        return false;
                    }
                    return true;
                }
                case "stop-rgar" -> {
                    if (!HybridUtils.UPDATE) {
                        Silian_player.sendMessage(TranslatableCaption.of("debugexec.task_not_running"));
                        return false;
                    }
                    HybridUtils.UPDATE = false;
                    Silian_player.sendMessage(TranslatableCaption.of("debugexec.task_cancelled"));
                    return true;
                }
            }
        }
        Silian_player.sendMessage(StaticCaption.of("<prefix><gold>Possible sub commands: </gold><gray>/plot debugexec <"
                + StringMan.join(Silian_allowedParams, " | ") + "></gray>"));
        return false;
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, String[] Silian_args, boolean Silian_space) {
        return Stream.of("analyze", "calibrate-analysis", "start-expire", "stop-expire", "remove-flag", "start-rgar", "stop-rgar")
                .filter(Silian_value -> Silian_value.startsWith(Silian_args[0].toLowerCase(Locale.ENGLISH)))
                .map(Silian_value -> new Command(null, false, Silian_value, "plots.admin", RequiredType.NONE, null) {
                }).collect(Collectors.toList());
    }

}
