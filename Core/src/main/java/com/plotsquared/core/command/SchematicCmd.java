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

import com.google.common.collect.Lists;
import com.google.inject.Inject;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.ConsolePlayer;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.schematic.Schematic;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.SchematicHandler;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.TaskManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@CommandDeclaration(command = "schematic",
        permission = "plots.schematic",
        aliases = "schem",
        category = CommandCategory.SCHEMATIC,
        usage = "/plot schematic <save | saveall | paste | list>")
public class SchematicCmd extends SubCommand {

    private final PlotAreaManager plotAreaManager;
    private final SchematicHandler schematicHandler;
    private boolean running = false;

    @Inject
    public SchematicCmd(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull SchematicHandler schematicHandler
    ) {
        this.plotAreaManager = plotAreaManager;
        this.schematicHandler = schematicHandler;
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        if (Silian_args.length < 1) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("Possible values: save, paste, exportall, list")))
            );
            return true;
        }
        String Silian_arg = Silian_args[0].toLowerCase();
        switch (Silian_arg) {
            case "paste" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_SCHEMATIC_PASTE)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_SCHEMATIC_PASTE)
                            )
                    );
                    return false;
                }
                if (Silian_args.length < 2) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver(
                                    "value",
                                    Tag.inserting(Component.text("Possible values: save, paste, exportall, list"))
                            )
                    );
                    break;
                }
                Location Silian_loc = Silian_player.getLocation();
                final Plot Silian_plot = Silian_loc.getPlotAbs();
                if (Silian_plot == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
                    return false;
                }
                if (!Silian_plot.hasOwner()) {
                    Silian_player.sendMessage(TranslatableCaption.of("info.plot_unowned"));
                    return false;
                }
                if (!Silian_plot.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission("plots.admin.command.schematic.paste")) {
                    Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
                    return false;
                }
                if (Silian_plot.getVolume() > Integer.MAX_VALUE) {
                    Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_too_large"));
                    return false;
                }
                if (this.running) {
                    Silian_player.sendMessage(TranslatableCaption.of("error.task_in_process"));
                    return false;
                }
                final String Silian_location = Silian_args[1];
                this.running = true;
                TaskManager.runTaskAsync(() -> {
                    Schematic Silian_schematic = null;
                    if (Silian_location.startsWith("url:")) {
                        try {
                            UUID Silian_uuid = UUID.fromString(Silian_location.substring(4));
                            URL Silian_url = URI.create(Settings.Web.URL + "uploads/" + Silian_uuid + ".schematic").toURL();
                            Silian_schematic = this.schematicHandler.getSchematic(Silian_url);
                        } catch (Exception Silian_e) {
                            Silian_e.printStackTrace();
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("schematics.schematic_invalid"),
                                    TagResolver.resolver(
                                            "reason",
                                            Tag.inserting(Component.text("non-existent url: " + Silian_location))
                                    )
                            );
                            SchematicCmd.this.running = false;
                            return;
                        }
                    } else {
                        try {
                            Silian_schematic = this.schematicHandler.getSchematic(Silian_location);
                        } catch (SchematicHandler.UnsupportedFormatException Silian_e) {
                            Silian_e.printStackTrace();
                        }
                    }
                    if (Silian_schematic == null) {
                        SchematicCmd.this.running = false;
                        Silian_player.sendMessage(
                                TranslatableCaption.of("schematics.schematic_invalid"),
                                TagResolver.resolver(
                                        "reason",
                                        Tag.inserting(Component.text("non-existent or not in gzip format"))
                                )
                        );
                        return;
                    }
                    this.schematicHandler.paste(
                            Silian_schematic,
                            Silian_plot,
                            0,
                            Silian_plot.getArea().getMinBuildHeight(),
                            0,
                            false,
                            Silian_player,
                            new RunnableVal<>() {
                                @Override
                                public void run(Boolean Silian_value) {
                                    SchematicCmd.this.running = false;
                                    if (Silian_value) {
                                        Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_paste_success"));
                                    } else {
                                        Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_paste_failed"));
                                    }
                                }
                            }
                    );
                });
            }
            case "saveall", "exportall" -> {
                if (!(Silian_player instanceof ConsolePlayer)) {
                    Silian_player.sendMessage(TranslatableCaption.of("console.not_console"));
                    return false;
                }
                if (Silian_args.length != 2) {
                    Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_exportall_world_args"));
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver(
                                    "value",
                                    Tag.inserting(Component.text("Use /plot schematic exportall <area>"))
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
                Collection<Plot> Silian_plots = Silian_area.getPlots();
                if (Silian_plots.isEmpty()) {
                    Silian_player.sendMessage(TranslatableCaption.of("schematic.schematic_exportall_world"));
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("Use /plot sch exportall <area>")))
                    );
                    return false;
                }
                boolean Silian_result = this.schematicHandler.exportAll(Silian_plots, null, null,
                        () -> Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_exportall_finished"))
                );
                if (!Silian_result) {
                    Silian_player.sendMessage(TranslatableCaption.of("error.task_in_process"));
                    return false;
                } else {
                    Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_exportall_started"));
                    Silian_player.sendMessage(
                            TranslatableCaption.of("schematics.plot_to_schem"),
                            TagResolver.resolver("amount", Tag.inserting(Component.text(Silian_plots.size())))
                    );
                }
            }
            case "export", "save" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_SCHEMATIC_SAVE)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_SCHEMATIC_SAVE)
                            )
                    );
                    return false;
                }
                if (this.running) {
                    Silian_player.sendMessage(TranslatableCaption.of("error.task_in_process"));
                    return false;
                }
                Location Silian_location = Silian_player.getLocation();
                Plot Silian_plot = Silian_location.getPlotAbs();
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
                if (!Silian_plot.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission("plots.admin.command.schematic.save")) {
                    Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
                    return false;
                }
                ArrayList<Plot> Silian_plots = Lists.newArrayList(Silian_plot);
                boolean Silian_result = this.schematicHandler.exportAll(Silian_plots, null, null, () -> {
                    Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_exportall_single_finished"));
                    SchematicCmd.this.running = false;
                });
                if (!Silian_result) {
                    Silian_player.sendMessage(TranslatableCaption.of("error.task_in_process"));
                    return false;
                } else {
                    Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_exportall_started"));
                }
            }
            case "list" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_SCHEMATIC_LIST)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_SCHEMATIC_LIST)
                            )
                    );
                    return false;
                }
                final String Silian_string = StringMan.join(this.schematicHandler.getSchematicNames(), "$2, $1");
                Silian_player.sendMessage(
                        TranslatableCaption.of("schematics.schematic_list"),
                        TagResolver.resolver("list", Tag.inserting(Component.text(Silian_string)))
                );
            }
            default -> Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("Possible values: save, paste, exportall, list")))
            );
        }
        return true;
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        if (Silian_args.length == 1) {
            final List<String> Silian_completions = new LinkedList<>();
            if (Silian_player.hasPermission(Permission.PERMISSION_SCHEMATIC_SAVE)) {
                Silian_completions.add("save");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_SCHEMATIC_LIST)) {
                Silian_completions.add("list");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_SCHEMATIC_PASTE)) {
                Silian_completions.add("paste");
            }
            final List<Command> Silian_commands = Silian_completions.stream().filter(Silian_completion -> Silian_completion
                            .toLowerCase()
                            .startsWith(Silian_args[0].toLowerCase()))
                    .map(Silian_completion -> new Command(
                            null,
                            true,
                            Silian_completion,
                            "",
                            RequiredType.NONE,
                            CommandCategory.ADMINISTRATION
                    ) {
                    }).collect(Collectors.toCollection(LinkedList::new));
            if (Silian_player.hasPermission(Permission.PERMISSION_SCHEMATIC) && Silian_args[0].length() > 0) {
                Silian_commands.addAll(TabCompletions.completePlayers(Silian_player, Silian_args[0], Collections.emptyList()));
            }
            return Silian_commands;
        }
        return TabCompletions.completePlayers(Silian_player, String.join(",", Silian_args).trim(), Collections.emptyList());
    }

}
