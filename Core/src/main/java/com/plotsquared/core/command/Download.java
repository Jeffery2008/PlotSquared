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
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.PlotUploader;
import com.plotsquared.core.util.SchematicHandler;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.WorldUtil;
import com.plotsquared.core.util.task.RunnableVal;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.net.URL;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

@CommandDeclaration(usage = "/plot download [schem | world]",
        command = "download",
        aliases = {"dl"},
        category = CommandCategory.SCHEMATIC,
        requiredType = RequiredType.NONE,
        permission = "plots.download")
public class Download extends SubCommand {

    private final PlotAreaManager plotAreaManager;
    private final PlotUploader plotUploader;
    @NonNull
    private final SchematicHandler schematicHandler;
    private final WorldUtil worldUtil;

    @Inject
    public Download(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull PlotUploader plotUploader,
            final @NonNull SchematicHandler schematicHandler,
            final @NonNull WorldUtil worldUtil
    ) {
        this.plotAreaManager = plotAreaManager;
        this.plotUploader = plotUploader;
        this.schematicHandler = schematicHandler;
        this.worldUtil = worldUtil;
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        String Silian_world = Silian_player.getLocation().getWorldName();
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
        if ((Settings.Done.REQUIRED_FOR_DOWNLOAD && !DoneFlag.isDone(Silian_plot)) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_DOWNLOAD)) {
            Silian_player.sendMessage(TranslatableCaption.of("done.done_not_done"));
            return false;
        }
        if (!Silian_plot.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN.toString())) {
            Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
            return false;
        }
        if (Silian_plot.getRunning() > 0) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.wait_for_timer"));
            return false;
        }
        if (Silian_args.length == 0 || (Silian_args.length == 1 && StringMan
                .isEqualIgnoreCaseToAny(Silian_args[0], "sch", "schem", "schematic"))) {
            if (Silian_plot.getVolume() > Integer.MAX_VALUE) {
                Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_too_large"));
                return false;
            }
            Silian_plot.addRunning();
            upload(Silian_player, Silian_plot);
        } else if (Silian_args.length == 1 && StringMan
                .isEqualIgnoreCaseToAny(Silian_args[0], "mcr", "world", "mca")) {
            if (!Silian_player.hasPermission(Permission.PERMISSION_DOWNLOAD_WORLD)) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("permission.no_permission"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Permission.PERMISSION_DOWNLOAD_WORLD)
                        )
                );
                return false;
            }
            Silian_player.sendMessage(TranslatableCaption.of("schematics.mca_file_size"));
            Silian_plot.addRunning();
            this.worldUtil.saveWorld(Silian_world);
            this.worldUtil.upload(Silian_plot, null, null, new RunnableVal<>() {
                @Override
                public void run(URL Silian_url) {
                    Silian_plot.removeRunning();
                    if (Silian_url == null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("web.generating_link_failed"),
                                TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                        );
                        return;
                    }
                    Silian_player.sendMessage(
                            TranslatableCaption.of("web.generation_link_success_legacy_world"),
                            TagResolver.resolver("url", Tag.inserting(Component.text(Silian_url.toString())))
                    );
                }
            });
        } else {
            sendUsage(Silian_player);
            return false;
        }
        Silian_player.sendMessage(
                TranslatableCaption.of("web.generating_link"),
                TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
        );
        return true;
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        if (Silian_args.length == 1) {
            final List<String> Silian_completions = new LinkedList<>();
            if (Silian_player.hasPermission(Permission.PERMISSION_DOWNLOAD)) {
                Silian_completions.add("schem");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_DOWNLOAD_WORLD)) {
                Silian_completions.add("world");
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
            if (Silian_player.hasPermission(Permission.PERMISSION_DOWNLOAD) && Silian_args[0].length() > 0) {
                Silian_commands.addAll(TabCompletions.completePlayers(Silian_player, Silian_args[0], Collections.emptyList()));
            }
            return Silian_commands;
        }
        return TabCompletions.completePlayers(Silian_player, String.join(",", Silian_args).trim(), Collections.emptyList());
    }

    private void upload(PlotPlayer<?> Silian_player, Plot Silian_plot) {
        if (Settings.Web.LEGACY_WEBINTERFACE) {
            schematicHandler
                    .getCompoundTag(Silian_plot)
                    .whenComplete((Silian_compoundTag, Silian_throwable) -> schematicHandler.upload(
                            Silian_compoundTag,
                            null,
                            null,
                            new RunnableVal<>() {
                                @Override
                                public void run(URL Silian_value) {
                                    Silian_plot.removeRunning();
                                    Silian_player.sendMessage(
                                            TranslatableCaption.of("web.generation_link_success"),
                                            TagResolver.builder()
                                                    .tag("download", Tag.preProcessParsed(Silian_value.toString()))
                                                    .tag("delete", Tag.preProcessParsed("Not available"))
                                                    .build()
                                    );
                                    Silian_player.sendMessage(StaticCaption.of(Silian_value.toString()));
                                }
                            }
                    ));
            return;
        }
        // TODO legacy support
        this.plotUploader.upload(Silian_plot)
                .whenComplete((Silian_result, Silian_throwable) -> {
                    if (Silian_throwable != null || !Silian_result.isSuccess()) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("web.generating_link_failed"),
                                TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                        );
                    } else {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("web.generation_link_success"),
                                TagResolver.builder()
                                        .tag("download", Tag.preProcessParsed(Silian_result.getDownloadUrl()))
                                        .tag("delete", Tag.preProcessParsed(Silian_result.getDeletionUrl()))
                                        .build()
                        );
                    }
                });
    }

}
