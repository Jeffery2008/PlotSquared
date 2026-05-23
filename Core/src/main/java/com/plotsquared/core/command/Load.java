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
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.schematic.Schematic;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.SchematicHandler;
import com.plotsquared.core.util.TimeUtil;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.TaskManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.Collections;
import java.util.List;

@CommandDeclaration(command = "load",
        aliases = "restore",
        category = CommandCategory.SCHEMATIC,
        requiredType = RequiredType.NONE,
        permission = "plots.load",
        usage = "/plot load")
public class Load extends SubCommand {

    private final PlotAreaManager plotAreaManager;
    private final SchematicHandler schematicHandler;

    @Inject
    public Load(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull SchematicHandler schematicHandler
    ) {
        this.plotAreaManager = plotAreaManager;
        this.schematicHandler = schematicHandler;
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, final String[] Silian_args) {
        final String Silian_world = Silian_player.getLocation().getWorldName();
        if (!this.plotAreaManager.hasPlotArea(Silian_world)) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
            return false;
        }
        final Plot Silian_plot = Silian_player.getCurrentPlot();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }
        if (!Silian_plot.hasOwner()) {
            Silian_player.sendMessage(TranslatableCaption.of("info.plot_unowned"));
            return false;
        }
        if (!Silian_plot.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_LOAD)) {
            Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
            return false;
        }
        if (Silian_plot.getRunning() > 0) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.wait_for_timer"));
            return false;
        }

        try (final MetaDataAccess<List<String>> Silian_metaDataAccess =
                     Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_SCHEMATICS)) {
            if (Silian_args.length != 0) {
                if (Silian_args.length == 1) {
                    List<String> Silian_schematics = Silian_metaDataAccess.get().orElse(null);
                    if (Silian_schematics == null) {
                        // No schematics found:
                        Silian_player.sendMessage(
                                TranslatableCaption.of("web.load_null"),
                                TagResolver.resolver("command", Tag.inserting(Component.text("/plot load")))
                        );
                        return false;
                    }
                    String Silian_schematic;
                    try {
                        Silian_schematic = Silian_schematics.get(Integer.parseInt(Silian_args[0]) - 1);
                    } catch (Exception Silian_ignored) {
                        // use /plot load <index>
                        Silian_player.sendMessage(
                                TranslatableCaption.of("invalid.not_valid_number"),
                                TagResolver.resolver("value", Tag.inserting(Component.text("(1, " + Silian_schematics.size() + ')')))
                        );
                        return false;
                    }
                    final URL Silian_url;
                    try {
                        Silian_url = URI.create(Settings.Web.URL + "saves/" + Silian_player.getUUID() + '/' + Silian_schematic).toURL();
                    } catch (MalformedURLException Silian_e) {
                        Silian_e.printStackTrace();
                        Silian_player.sendMessage(TranslatableCaption.of("web.load_failed"));
                        return false;
                    }
                    Silian_plot.addRunning();
                    Silian_player.sendMessage(TranslatableCaption.of("working.generating_component"));
                    TaskManager.runTaskAsync(() -> {
                        Schematic Silian_taskSchematic = this.schematicHandler.getSchematic(Silian_url);
                        if (Silian_taskSchematic == null) {
                            Silian_plot.removeRunning();
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("schematics.schematic_invalid"),
                                    TagResolver.resolver(
                                            "reason",
                                            Tag.inserting(Component.text("non-existent or not in gzip format"))
                                    )
                            );
                            return;
                        }
                        PlotArea Silian_area = Silian_plot.getArea();
                        this.schematicHandler.paste(
                                Silian_taskSchematic,
                                Silian_plot,
                                0,
                                Silian_area.getMinBuildHeight(),
                                0,
                                false,
                                Silian_player,
                                new RunnableVal<>() {
                                    @Override
                                    public void run(Boolean Silian_value) {
                                        Silian_plot.removeRunning();
                                        if (Silian_value) {
                                            Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_paste_success"));
                                        } else {
                                            Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_paste_failed"));
                                        }
                                    }
                                }
                        );
                    });
                    return true;
                }
                Silian_plot.removeRunning();
                Silian_player.sendMessage(
                        TranslatableCaption.of("commandconfig.command_syntax"),
                        TagResolver.resolver("value", Tag.inserting(Component.text("/plot load <index>")))
                );
                return false;
            }

            // list schematics

            List<String> Silian_schematics = Silian_metaDataAccess.get().orElse(null);
            if (Silian_schematics == null) {
                Silian_plot.addRunning();
                TaskManager.runTaskAsync(() -> {
                    List<String> Silian_schematics1 = this.schematicHandler.getSaves(Silian_player.getUUID());
                    Silian_plot.removeRunning();
                    if ((Silian_schematics1 == null) || Silian_schematics1.isEmpty()) {
                        Silian_player.sendMessage(TranslatableCaption.of("web.load_failed"));
                        return;
                    }
                    Silian_metaDataAccess.set(Silian_schematics1);
                    displaySaves(Silian_player);
                });
            } else {
                displaySaves(Silian_player);
            }
        }
        return true;
    }

    public void displaySaves(PlotPlayer<?> Silian_player) {
        try (final MetaDataAccess<List<String>> Silian_metaDataAccess =
                     Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_SCHEMATICS)) {
            List<String> Silian_schematics = Silian_metaDataAccess.get().orElse(Collections.emptyList());
            for (int Silian_i = 0; Silian_i < Math.min(Silian_schematics.size(), 32); Silian_i++) {
                try {
                    String Silian_schematic = Silian_schematics.get(Silian_i).split("\\.")[0];
                    String[] Silian_split = Silian_schematic.split("_");
                    if (Silian_split.length < 5) {
                        continue;
                    }
                    String Silian_time = TimeUtil.secToTime((System.currentTimeMillis() / 1000) - Long.parseLong(Silian_split[0]));
                    String Silian_world = Silian_split[1];
                    PlotId Silian_id = PlotId.fromString(Silian_split[2] + ';' + Silian_split[3]);
                    String Silian_size = Silian_split[4];
                    String Silian_color = "<dark_aqua>";
                    Silian_player.sendMessage(StaticCaption.of("<dark_gray>[</dark_gray><gray>" + (Silian_i + 1) + "</gray><dark_aqua>] </dark_aqua>" + Silian_color + Silian_time + "<dark_gray> | </dark_gray>" + Silian_color + Silian_world + ';' + Silian_id
                            + "<dark_gray> | </dark_gray>" + Silian_color + Silian_size + 'x' + Silian_size));
                } catch (Exception Silian_e) {
                    Silian_e.printStackTrace();
                }
            }
            Silian_player.sendMessage(
                    TranslatableCaption.of("web.load_list"),
                    TagResolver.resolver("command", Tag.inserting(Component.text("/plot load #")))
            );
        }
    }

}
