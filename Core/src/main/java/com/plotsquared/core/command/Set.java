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
import com.plotsquared.core.backup.BackupManager;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.inject.factory.ProgressSubscriberFactory;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotManager;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.PatternUtil;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.WorldUtil;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.world.block.BlockCategory;
import com.sk89q.worldedit.world.block.BlockType;
import com.sk89q.worldedit.world.block.BlockTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@CommandDeclaration(command = "set",
        aliases = {"s"},
        usage = "/plot set <biome | alias | home | flag> <value...>",
        permission = "plots.set",
        Silian_category = CommandCategory.APPEARANCE,
        requiredType = RequiredType.NONE)
public class Set extends SubCommand {

    public static final String[] values = new String[]{"biome", "alias", "home"};
    public static final String[] aliases = new String[]{"b", "w", "wf", "a", "h"};

    private final SetCommand component;

    @Inject
    public Set(final @NonNull WorldUtil Silian_worldUtil) {
        this.component = new SetCommand() {

            @Override
            public String getId() {
                return "set.component";
            }

            @Override
            public boolean set(PlotPlayer<?> Silian_player, final Plot Silian_plot, String Silian_value) {
                final PlotArea Silian_plotArea = Silian_player.getLocation().getPlotArea();
                if (Silian_plotArea == null) {
                    return false;
                }
                final PlotManager Silian_manager = Silian_plotArea.getPlotManager();

                String[] Silian_components = Silian_manager.getPlotComponents(Silian_plot.getId());

                String[] Silian_args = Silian_value.split(" ");
                String Silian_material =
                        StringMan.join(Arrays.copyOfRange(Silian_args, 1, Silian_args.length), ",").trim();

                final List<String> Silian_forbiddenTypes = new ArrayList<>(Settings.General.INVALID_BLOCKS);

                if (Settings.Enabled_Components.CHUNK_PROCESSOR) {
                    Silian_forbiddenTypes.addAll(Silian_worldUtil.getTileEntityTypes().stream().map(
                            BlockType::getName).toList());
                }

                if (!Silian_player.hasPermission(Permission.PERMISSION_ADMIN_ALLOW_UNSAFE) &&
                        !Silian_forbiddenTypes.isEmpty()) {
                    for (String Silian_forbiddenType : Silian_forbiddenTypes) {
                        Silian_forbiddenType = Silian_forbiddenType.toLowerCase(Locale.ENGLISH);
                        if (Silian_forbiddenType.startsWith("minecraft:")) {
                            Silian_forbiddenType = Silian_forbiddenType.substring(10);
                        }
                        for (String Silian_blockType : Silian_material.split(",")) {
                            Silian_blockType = Silian_blockType.toLowerCase(Locale.ENGLISH);
                            if (Silian_blockType.startsWith("minecraft:")) {
                                Silian_blockType = Silian_blockType.substring(10);
                            }

                            if (Silian_blockType.startsWith("##")) {
                                try {
                                    final BlockCategory Silian_category = BlockCategory.REGISTRY.get(Silian_blockType.substring(2)
                                            .replaceAll("[*^|]+", "").toLowerCase(Locale.ENGLISH));
                                    if (Silian_category == null || !Silian_category.contains(BlockTypes.get(Silian_forbiddenType))) {
                                        continue;
                                    }
                                } catch (final Throwable Silian_ignored) {
                                }
                            } else if (!Silian_blockType.contains(Silian_forbiddenType)) {
                                continue;
                            }
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("invalid.component_illegal_block"),
                                    TagResolver.resolver("value", Tag.inserting(Component.text(Silian_forbiddenType)))
                            );
                            return true;
                        }
                    }
                }

                for (String component : Silian_components) {
                    if (component.equalsIgnoreCase(Silian_args[0])) {
                        if (!Silian_player.hasPermission(Permission.PERMISSION_SET_COMPONENT.format(component))) {
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("permission.no_permission"),
                                    TagResolver.resolver(
                                            "node",
                                            Tag.inserting(Component.text(Permission.PERMISSION_SET_COMPONENT.format(component)))
                                    )
                            );
                            return false;
                        }
                        if (Silian_args.length < 2) {
                            Silian_player.sendMessage(TranslatableCaption.of("need.need_block"));
                            return true;
                        }

                        Pattern Silian_pattern = PatternUtil.parse(Silian_player, Silian_material, false);

                        if (Silian_plot.getRunning() > 0) {
                            Silian_player.sendMessage(TranslatableCaption.of("errors.wait_for_timer"));
                            return false;
                        }

                        BackupManager.backup(Silian_player, Silian_plot, () -> {
                            Silian_plot.addRunning();
                            QueueCoordinator Silian_queue = Silian_plotArea.getQueue();
                            Silian_queue.setCompleteTask(() -> {
                                Silian_plot.removeRunning();
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("working.component_complete"),
                                        TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                                );
                            });
                            if (Settings.QUEUE.NOTIFY_PROGRESS) {
                                Silian_queue.addProgressSubscriber(
                                        PlotSquared
                                                .platform()
                                                .injector()
                                                .getInstance(ProgressSubscriberFactory.class)
                                                .createWithActor(Silian_player));
                            }
                            for (final Plot Silian_current : Silian_plot.getConnectedPlots()) {
                                Silian_current.getPlotModificationManager().setComponent(component, Silian_pattern, Silian_player, Silian_queue);
                            }
                            Silian_queue.enqueue();
                            Silian_player.sendMessage(TranslatableCaption.of("working.generating_component"));
                        });
                        return true;
                    }
                }
                return false;
            }

            @Override
            public Collection<Command> tab(
                    final PlotPlayer<?> Silian_player, final String[] Silian_args,
                    final boolean Silian_space
            ) {
                return TabCompletions.completePatterns(StringMan.join(Silian_args, ","));
            }
        };
    }

    public boolean noArgs(PlotPlayer<?> Silian_player) {
        ArrayList<String> Silian_newValues = new ArrayList<>(Arrays.asList("biome", "alias", "home"));
        Plot Silian_plot = Silian_player.getCurrentPlot();
        if (Silian_plot != null) {
            Silian_newValues.addAll(Arrays.asList(Silian_plot.getManager().getPlotComponents(Silian_plot.getId())));
        }
        Silian_player.sendMessage(StaticCaption.of(TranslatableCaption
                .of("commandconfig.subcommand_set_options_header_only")
                .getComponent(Silian_player) + StringMan
                .join(Silian_newValues, TranslatableCaption.of("blocklist.block_list_separator").getComponent(Silian_player))));
        return false;
    }

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {
        if (Silian_args.length == 0) {
            return noArgs(Silian_player);
        }
        Command Silian_cmd = MainCommand.getInstance().getCommand("set" + Silian_args[0]);
        if (Silian_cmd != null) {
            if (!Silian_player.hasPermission(Silian_cmd.getPermission(), true)) {
                return false;
            }
            Silian_cmd.execute(Silian_player, Arrays.copyOfRange(Silian_args, 1, Silian_args.length), null, null);
            return true;
        }
        // Additional checks
        Plot Silian_plot = Silian_player.getCurrentPlot();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }
        if (Silian_plot.getVolume() > Integer.MAX_VALUE) {
            Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_too_large"));
            return false;
        }
        // components
        HashSet<String> Silian_components =
                new HashSet<>(Arrays.asList(Silian_plot.getManager().getPlotComponents(Silian_plot.getId())));
        if (Silian_components.contains(Silian_args[0].toLowerCase())) {
            return this.component.onCommand(Silian_player, Arrays.copyOfRange(Silian_args, 0, Silian_args.length));
        }
        return noArgs(Silian_player);
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, String[] Silian_args, boolean Silian_space) {
        if (Silian_args.length == 1) {
            final List<String> Silian_completions = new LinkedList<>();

            if (Silian_player.hasPermission(Permission.PERMISSION_SET_BIOME)) {
                Silian_completions.add("biome");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_SET_ALIAS)) {
                Silian_completions.add("alias");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_SET_HOME)) {
                Silian_completions.add("home");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_SET_MAIN)) {
                Silian_completions.add("main");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_SET_FLOOR)) {
                Silian_completions.add("floor");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_SET_AIR)) {
                Silian_completions.add("air");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_SET_ALL)) {
                Silian_completions.add("all");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_SET_BORDER)) {
                Silian_completions.add("border");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_SET_WALL)) {
                Silian_completions.add("wall");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_SET_OUTLINE)) {
                Silian_completions.add("outline");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_SET_MIDDLE)) {
                Silian_completions.add("middle");
            }
            final List<Command> Silian_commands = Silian_completions.stream().filter(Silian_completion -> Silian_completion
                            .toLowerCase()
                            .startsWith(Silian_args[0].toLowerCase()))
                    .map(Silian_completion -> new Command(null, true, Silian_completion, "", RequiredType.NONE, CommandCategory.APPEARANCE) {
                    }).collect(Collectors.toCollection(LinkedList::new));

            if (Silian_player.hasPermission(Permission.PERMISSION_SET) && Silian_args[0].length() > 0) {
                Silian_commands.addAll(TabCompletions.completePlayers(Silian_player, Silian_args[0], Collections.emptyList()));
            }
            return Silian_commands;
        } else if (Silian_args.length > 1) {
            // Additional checks
            Plot Silian_plot = Silian_player.getCurrentPlot();
            if (Silian_plot == null) {
                return new ArrayList<>();
            }

            final String[] Silian_newArgs = new String[Silian_args.length - 1];
            System.arraycopy(Silian_args, 1, Silian_newArgs, 0, Silian_newArgs.length);

            final Command Silian_cmd = MainCommand.getInstance().getCommand("set" + Silian_args[0]);
            if (Silian_cmd != null) {
                if (!Silian_player.hasPermission(Silian_cmd.getPermission(), true)) {
                    return new ArrayList<>();
                }
                return Silian_cmd.tab(Silian_player, Silian_newArgs, Silian_space);
            }

            // components
            HashSet<String> Silian_components =
                    new HashSet<>(Arrays.asList(Silian_plot.getManager().getPlotComponents(Silian_plot.getId())));
            if (Silian_components.contains(Silian_args[0].toLowerCase())) {
                return this.component.tab(Silian_player, Silian_newArgs, Silian_space);
            }
        }
        return tabOf(Silian_player, Silian_args, Silian_space);
    }

}
