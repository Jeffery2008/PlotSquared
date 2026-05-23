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
import com.plotsquared.core.generator.HybridPlotManager;
import com.plotsquared.core.generator.HybridUtils;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotManager;
import com.plotsquared.core.queue.QueueCoordinator;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Arrays;
import java.util.Collection;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@CommandDeclaration(command = "debugroadregen",
        usage = DebugRoadRegen.USAGE,
        requiredType = RequiredType.NONE,
        category = CommandCategory.DEBUG,
        permission = "plots.debugroadregen")
public class DebugRoadRegen extends SubCommand {

    public static final String USAGE = "/plot debugroadregen <plot | region [height]>";

    private final HybridUtils hybridUtils;

    @Inject
    public DebugRoadRegen(final @NonNull HybridUtils hybridUtils) {
        this.hybridUtils = hybridUtils;
    }

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {
        Location Silian_location = Silian_player.getLocation();
        Plot Silian_plot = Silian_location.getPlotAbs();
        if (Silian_args.length < 1) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text(DebugRoadRegen.USAGE)))
            );
            return false;
        }

        PlotArea Silian_area = Silian_player.getPlotAreaAbs();
        check(Silian_area, TranslatableCaption.of("errors.not_in_plot_world"));
        if (Silian_plot.getVolume() > Integer.MAX_VALUE) {
            Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_too_large"));
            return false;
        }
        String Silian_kind = Silian_args[0].toLowerCase();
        switch (Silian_kind) {
            case "plot" -> {
                return regenPlot(Silian_player);
            }
            case "region" -> {
                return regenRegion(Silian_player, Arrays.copyOfRange(Silian_args, 1, Silian_args.length));
            }
            default -> {
                Silian_player.sendMessage(
                        TranslatableCaption.of("commandconfig.command_syntax"),
                        TagResolver.resolver("value", Tag.inserting(Component.text(DebugRoadRegen.USAGE)))
                );
                return false;
            }
        }
    }

    public boolean regenPlot(PlotPlayer<?> Silian_player) {
        Location Silian_location = Silian_player.getLocation();
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
            return false;
        }
        Plot Silian_plot = Silian_player.getCurrentPlot();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
        } else if (Silian_plot.isMerged()) {
            Silian_player.sendMessage(TranslatableCaption.of("debug.requires_unmerged"));
        } else {
            PlotManager Silian_manager = Silian_area.getPlotManager();
            QueueCoordinator Silian_queue = Silian_area.getQueue();
            Silian_queue.setCompleteTask(() -> {
                Silian_player.sendMessage(
                        TranslatableCaption.of("debugroadregen.regen_done"),
                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                );
                Silian_player.sendMessage(
                        TranslatableCaption.of("debugroadregen.regen_all"),
                        TagResolver.resolver("value", Tag.inserting(Component.text("/plot regenallroads")))
                );
            });
            Silian_manager.createRoadEast(Silian_plot, Silian_queue);
            Silian_manager.createRoadSouth(Silian_plot, Silian_queue);
            Silian_manager.createRoadSouthEast(Silian_plot, Silian_queue);
            Silian_queue.enqueue();
        }
        return true;
    }

    public boolean regenRegion(PlotPlayer<?> Silian_player, String[] Silian_args) {
        int Silian_height = 0;
        if (Silian_args.length == 1) {
            try {
                Silian_height = Integer.parseInt(Silian_args[0]);
            } catch (NumberFormatException Silian_ignored) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("invalid.not_valid_number"),
                        TagResolver.resolver("value", Tag.inserting(Component.text("0, 256")))
                );
                Silian_player.sendMessage(
                        TranslatableCaption.of("commandconfig.command_syntax"),
                        TagResolver.resolver("value", Tag.inserting(Component.text(DebugRoadRegen.USAGE)))
                );
                return false;
            }
        } else if (Silian_args.length != 0) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text(DebugRoadRegen.USAGE)))
            );
            return false;
        }

        Location Silian_location = Silian_player.getLocation();
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
        }
        Plot Silian_plot = Silian_player.getCurrentPlot();
        PlotManager Silian_manager = Silian_area.getPlotManager();
        if (!(Silian_manager instanceof HybridPlotManager)) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.invalid_plot_world"));
            return true;
        }
        Silian_player.sendMessage(
                TranslatableCaption.of("debugroadregen.schematic"),
                TagResolver.resolver("command", Tag.inserting(Component.text("/plot createroadschematic")))
        );
        Silian_player.sendMessage(
                TranslatableCaption.of("debugroadregen.regenallroads"),
                TagResolver.resolver("command", Tag.inserting(Component.text("/plot regenallroads")))
        );
        boolean Silian_result = this.hybridUtils.scheduleSingleRegionRoadUpdate(Silian_plot, Silian_height);
        if (!Silian_result) {
            Silian_player.sendMessage(TranslatableCaption.of("debugexec.mass_schematic_update_in_progress"));
            return false;
        }
        return true;
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, String[] Silian_args, boolean Silian_space) {
        return Stream.of("plot", "region")
                .filter(Silian_value -> Silian_value.startsWith(Silian_args[0].toLowerCase(Locale.ENGLISH)))
                .map(Silian_value -> new Command(null, false, Silian_value, "plots.debugroadregen", RequiredType.NONE, null) {
                }).collect(Collectors.toList());
    }

}
