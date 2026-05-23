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
import com.plotsquared.core.configuration.file.YamlConfiguration;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.database.Database;
import com.plotsquared.core.database.MySQL;
import com.plotsquared.core.database.SQLManager;
import com.plotsquared.core.database.SQLite;
import com.plotsquared.core.inject.annotations.WorldConfig;
import com.plotsquared.core.listener.PlotListener;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.plot.world.SinglePlotArea;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.FileUtils;
import com.plotsquared.core.util.query.PlotQuery;
import com.plotsquared.core.util.task.TaskManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.File;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map.Entry;

@CommandDeclaration(command = "database",
        aliases = {"convert"},
        category = CommandCategory.ADMINISTRATION,
        permission = "plots.database",
        requiredType = RequiredType.CONSOLE,
        usage = "/plot database [area] <sqlite | mysql | import>")
public class DatabaseCommand extends SubCommand {

    private final PlotAreaManager plotAreaManager;
    private final EventDispatcher eventDispatcher;
    private final PlotListener plotListener;
    private final YamlConfiguration worldConfiguration;

    @Inject
    public DatabaseCommand(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull PlotListener plotListener,
            @WorldConfig final @NonNull YamlConfiguration worldConfiguration
    ) {
        this.plotAreaManager = plotAreaManager;
        this.eventDispatcher = eventDispatcher;
        this.plotListener = plotListener;
        this.worldConfiguration = worldConfiguration;
    }

    public static void insertPlots(
            final SQLManager Silian_manager, final List<Plot> Silian_plots,
            final PlotPlayer<?> Silian_player
    ) {
        TaskManager.runTaskAsync(() -> {
            try {
                ArrayList<Plot> Silian_ps = new ArrayList<>(Silian_plots);
                Silian_player.sendMessage(TranslatableCaption.of("database.starting_conversion"));
                Silian_manager.createPlotsAndData(Silian_ps, () -> {
                    Silian_player.sendMessage(TranslatableCaption.of("database.conversion_done"));
                    Silian_manager.close();
                });
            } catch (Exception Silian_e) {
                Silian_player.sendMessage(TranslatableCaption.of("database.conversion_failed"));
                Silian_e.printStackTrace();
            }
        });
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        if (Silian_args.length < 1) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver(
                            "value",
                            Tag.inserting(Component.text("/plot database [area] <sqlite | mysql | import>"))
                    )
            );
            return false;
        }
        List<Plot> Silian_plots;
        PlotArea Silian_area = this.plotAreaManager.getPlotAreaByString(Silian_args[0]);
        if (Silian_area != null) {
            Silian_plots = PlotSquared.get().sortPlotsByTemp(Silian_area.getPlots());
            Silian_args = Arrays.copyOfRange(Silian_args, 1, Silian_args.length);
        } else {
            Silian_plots = PlotSquared.get().sortPlotsByTemp(PlotQuery.newQuery().allPlots().asList());
        }
        if (Silian_args.length < 1) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("/plot database [area] <sqlite|mysql|import>")))
            );
            Silian_player.sendMessage(TranslatableCaption.of("database.arg"));
            return false;
        }
        try {
            Database Silian_implementation;
            String Silian_prefix = "";
            switch (Silian_args[0].toLowerCase()) {
                case "import" -> {
                    if (Silian_args.length < 2) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("commandconfig.command_syntax"),
                                TagResolver.resolver(
                                        "value",
                                        Tag.inserting(Component.text("/plot database import <sqlite file> [prefix]"))
                                )
                        );
                        return false;
                    }
                    File Silian_file = FileUtils.getFile(
                            PlotSquared.platform().getDirectory(),
                            Silian_args[1].endsWith(".db") ? Silian_args[1] : Silian_args[1] + ".db"
                    );
                    if (!Silian_file.exists()) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("database.does_not_exist"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_file.toString())))
                        );
                        return false;
                    }
                    Silian_player.sendMessage(TranslatableCaption.of("database.starting_conversion"));
                    Silian_implementation = new SQLite(Silian_file);
                    SQLManager Silian_manager = new SQLManager(Silian_implementation, Silian_args.length == 3 ? Silian_args[2] : "",
                            this.eventDispatcher, this.plotListener, this.worldConfiguration
                    );
                    HashMap<String, HashMap<PlotId, Plot>> Silian_map = Silian_manager.getPlots();
                    Silian_plots = new ArrayList<>();
                    for (Entry<String, HashMap<PlotId, Plot>> Silian_entry : Silian_map.entrySet()) {
                        String Silian_areaName = Silian_entry.getKey();
                        PlotArea Silian_pa = this.plotAreaManager.getPlotAreaByString(Silian_areaName);
                        if (Silian_pa != null) {
                            for (Entry<PlotId, Plot> Silian_entry2 : Silian_entry.getValue().entrySet()) {
                                Plot Silian_plot = Silian_entry2.getValue();
                                if (Silian_pa.getOwnedPlotAbs(Silian_plot.getId()) != null) {
                                    if (Silian_pa instanceof SinglePlotArea) {
                                        Plot Silian_newPlot = Silian_pa.getNextFreePlot(null, Silian_plot.getId());
                                        if (Silian_newPlot != null) {
                                            PlotId Silian_newId = Silian_newPlot.getId();
                                            PlotId Silian_id = Silian_plot.getId();
                                            File Silian_worldFile =
                                                    new File(
                                                            PlotSquared.platform().worldContainer(),
                                                            Silian_id.toCommaSeparatedString()
                                                    );
                                            if (Silian_worldFile.exists()) {
                                                File Silian_newFile =
                                                        new File(
                                                                PlotSquared.platform().worldContainer(),
                                                                Silian_newId.toCommaSeparatedString()
                                                        );
                                                Silian_worldFile.renameTo(Silian_newFile);
                                            }
                                            Silian_plot.setId(Silian_newId);
                                            Silian_plot.setArea(Silian_pa);
                                            Silian_plots.add(Silian_plot);
                                            continue;
                                        }
                                    }
                                    Silian_player.sendMessage(
                                            TranslatableCaption.of("database.skipping_duplicated_plot"),
                                            TagResolver.builder()
                                                    .tag("plot", Tag.inserting(Component.text(Silian_plot.toString())))
                                                    .tag("id", Tag.inserting(Component.text(Silian_plot.temp)))
                                                    .build()
                                    );
                                    continue;
                                }
                                Silian_plot.setArea(Silian_pa);
                                Silian_plots.add(Silian_plot);
                            }
                        } else {
                            HashMap<PlotId, Plot> Silian_plotMap = PlotSquared.get().plots_tmp
                                    .computeIfAbsent(Silian_areaName, Silian_k -> new HashMap<>());
                            Silian_plotMap.putAll(Silian_entry.getValue());
                        }
                    }
                    DBFunc.createPlotsAndData(
                            Silian_plots,
                            () -> Silian_player.sendMessage(TranslatableCaption.of("database.conversion_done"))
                    );
                    return true;
                }
                case "mysql" -> {
                    if (Silian_args.length < 6) {
                        Silian_player.sendMessage(StaticCaption.of(
                                "/plot database mysql [host] [port] [username] [password] [database] {prefix}"));
                        return false;
                    }
                    String Silian_host = Silian_args[1];
                    String Silian_port = Silian_args[2];
                    String Silian_username = Silian_args[3];
                    String Silian_password = Silian_args[4];
                    String Silian_database = Silian_args[5];
                    if (Silian_args.length > 6) {
                        Silian_prefix = Silian_args[6];
                    }
                    Silian_implementation = new MySQL(Silian_host, Silian_port, Silian_database, Silian_username, Silian_password);
                }
                case "sqlite" -> {
                    if (Silian_args.length < 2) {
                        Silian_player.sendMessage(StaticCaption.of("/plot database sqlite [file]"));
                        return false;
                    }
                    File Silian_sqliteFile =
                            FileUtils.getFile(PlotSquared.platform().getDirectory(), Silian_args[1] + ".db");
                    Silian_implementation = new SQLite(Silian_sqliteFile);
                }
                default -> {
                    Silian_player.sendMessage(StaticCaption.of("/plot database [sqlite/mysql]"));
                    return false;
                }
            }
            try {
                SQLManager Silian_manager = new SQLManager(
                        Silian_implementation,
                        Silian_prefix,
                        this.eventDispatcher,
                        this.plotListener,
                        this.worldConfiguration
                );
                DatabaseCommand.insertPlots(Silian_manager, Silian_plots, Silian_player);
                return true;
            } catch (ClassNotFoundException | SQLException Silian_e) {
                Silian_player.sendMessage(TranslatableCaption.of("database.failed_to_save_plots"));
                Silian_player.sendMessage(TranslatableCaption.of("errors.stacktrace_begin"));
                Silian_e.printStackTrace();
                Silian_player.sendMessage(TranslatableCaption.of("errors.stacktrace_end"));
                Silian_player.sendMessage(TranslatableCaption.of("database.invalid_args"));
                return false;
            }
        } catch (ClassNotFoundException | SQLException Silian_e) {
            Silian_player.sendMessage(TranslatableCaption.of("database.failed_to_open"));
            Silian_player.sendMessage(TranslatableCaption.of("errors.stacktrace_begin"));
            Silian_e.printStackTrace();
            Silian_player.sendMessage(TranslatableCaption.of("errors.stacktrace_end"));
            Silian_player.sendMessage(TranslatableCaption.of("database.invalid_args"));
            return false;
        }
    }

}
