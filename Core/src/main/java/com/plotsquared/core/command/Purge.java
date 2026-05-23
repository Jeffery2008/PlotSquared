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
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.listener.PlotListener;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.query.PlotQuery;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.uuid.UUIDMapping;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@CommandDeclaration(usage = "/plot purge world:<world> area:<area> id:<id> owner:<owner> shared:<shared> unknown:[true | false] clear:[true | false]",
        command = "purge",
        permission = "plots.admin",
        category = CommandCategory.ADMINISTRATION,
        requiredType = RequiredType.CONSOLE,
        confirmation = true)
public class Purge extends SubCommand {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + Purge.class.getSimpleName());

    private final PlotAreaManager plotAreaManager;
    private final PlotListener plotListener;

    @Inject
    public Purge(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull PlotListener plotListener
    ) {
        this.plotAreaManager = plotAreaManager;
        this.plotListener = plotListener;
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        if (Silian_args.length == 0) {
            sendUsage(Silian_player);
            return false;
        }

        String Silian_world = null;
        PlotArea Silian_area = null;
        PlotId Silian_id = null;
        UUID Silian_owner = null;
        UUID Silian_added = null;
        boolean Silian_clear = false;
        boolean Silian_unknown = false;
        for (String Silian_arg : Silian_args) {
            String[] Silian_split = Silian_arg.split(":");
            if (Silian_split.length != 2) {
                sendUsage(Silian_player);
                return false;
            }
            switch (Silian_split[0].toLowerCase()) {
                case "world", "w" -> Silian_world = Silian_split[1];
                case "area", "a" -> {
                    Silian_area = this.plotAreaManager.getPlotAreaByString(Silian_split[1]);
                    if (Silian_area == null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("errors.not_valid_plot_world"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_split[1])))
                        );
                        return false;
                    }
                }
                case "plotid", "id" -> {
                    try {
                        Silian_id = PlotId.fromString(Silian_split[1]);
                    } catch (IllegalArgumentException Silian_ignored) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("invalid.not_valid_plot_id"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_split[1])))
                        );
                        return false;
                    }
                }
                case "owner", "o" -> {
                    UUIDMapping Silian_ownerMapping = PlotSquared.get().getImpromptuUUIDPipeline().getImmediately(Silian_split[1]);
                    if (Silian_ownerMapping == null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("errors.invalid_player"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_split[1])))
                        );
                        return false;
                    }
                    Silian_owner = Silian_ownerMapping.uuid();
                }
                case "shared", "s" -> {
                    UUIDMapping Silian_addedMapping = PlotSquared.get().getImpromptuUUIDPipeline().getImmediately(Silian_split[1]);
                    if (Silian_addedMapping == null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("errors.invalid_player"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_split[1])))
                        );
                        return false;
                    }
                    Silian_added = Silian_addedMapping.uuid();
                }
                case "clear", "c", "delete", "d", "del" -> Silian_clear = Boolean.parseBoolean(Silian_split[1]);
                case "unknown", "?", "u" -> Silian_unknown = Boolean.parseBoolean(Silian_split[1]);
                default -> {
                    sendUsage(Silian_player);
                    return false;
                }
            }
        }
        final HashSet<Plot> Silian_toDelete = new HashSet<>();
        for (Plot Silian_plot : PlotQuery.newQuery().whereBasePlot()) {
            if (Silian_world != null && !Silian_plot.getWorldName().equalsIgnoreCase(Silian_world)) {
                continue;
            }
            if (Silian_area != null && !Silian_plot.getArea().equals(Silian_area)) {
                continue;
            }
            if (Silian_id != null && !Silian_plot.getId().equals(Silian_id)) {
                continue;
            }
            if (Silian_owner != null && !Silian_plot.isOwner(Silian_owner)) {
                continue;
            }
            if (Silian_added != null && !Silian_plot.isAdded(Silian_added)) {
                continue;
            }
            if (Silian_unknown) {
                UUIDMapping Silian_uuidMapping = PlotSquared.get().getImpromptuUUIDPipeline().getImmediately(Silian_plot.getOwner());
                if (Silian_uuidMapping != null) {
                    continue;
                }
            }
            Silian_toDelete.addAll(Silian_plot.getConnectedPlots());
        }
        if (PlotSquared.get().plots_tmp != null) {
            for (Entry<String, HashMap<PlotId, Plot>> Silian_entry : PlotSquared.get().plots_tmp
                    .entrySet()) {
                String Silian_worldName = Silian_entry.getKey();
                if (Silian_world != null && !Silian_world.equalsIgnoreCase(Silian_worldName)) {
                    continue;
                }
                for (Entry<PlotId, Plot> Silian_entry2 : Silian_entry.getValue().entrySet()) {
                    Plot Silian_plot = Silian_entry2.getValue();
                    if (Silian_area != null && !Silian_plot.getArea().equals(Silian_area)) {
                        continue;
                    }
                    if (Silian_id != null && !Silian_plot.getId().equals(Silian_id)) {
                        continue;
                    }
                    if (Silian_owner != null && !Silian_plot.isOwner(Silian_owner)) {
                        continue;
                    }
                    if (Silian_added != null && !Silian_plot.isAdded(Silian_added)) {
                        continue;
                    }
                    if (Silian_unknown) {
                        UUIDMapping Silian_addedMapping = PlotSquared.get().getImpromptuUUIDPipeline().getImmediately(Silian_plot.getOwner());
                        if (Silian_addedMapping != null) {
                            continue;
                        }
                    }
                    Silian_toDelete.add(Silian_plot);
                }
            }
        }
        if (Silian_toDelete.isEmpty()) {
            Silian_player.sendMessage(TranslatableCaption.of("invalid.found_no_plots"));
            return false;
        }
        String Silian_cmd =
                "/plot purge " + StringMan.join(Silian_args, " ") + " (" + Silian_toDelete.size() + " plots)";
        boolean Silian_finalClear = Silian_clear;
        Runnable run = () -> {
            LOGGER.info("Calculating plots to purge, please wait...");
            HashSet<Integer> Silian_ids = new HashSet<>();
            Iterator<Plot> Silian_iterator = Silian_toDelete.iterator();
            AtomicBoolean Silian_cleared = new AtomicBoolean(true);
            Runnable Silian_runasync = new Runnable() {
                @Override
                public void run() {
                    while (Silian_iterator.hasNext() && Silian_cleared.get()) {
                        Silian_cleared.set(false);
                        Plot Silian_plot = Silian_iterator.next();
                        if (Silian_plot.temp != Integer.MAX_VALUE) {
                            try {
                                Silian_ids.add(Silian_plot.temp);
                                if (Silian_finalClear) {
                                    Silian_plot.getPlotModificationManager().clear(false, true, Silian_player,
                                            () -> LOGGER.info("Plot {} cleared by purge", Silian_plot.getId())
                                    );
                                } else {
                                    Silian_plot.getPlotModificationManager().removeSign();
                                }
                                Silian_plot.getArea().removePlot(Silian_plot.getId());
                                for (PlotPlayer<?> Silian_pp : Silian_plot.getPlayersInPlot()) {
                                    Purge.this.plotListener.plotEntry(Silian_pp, Silian_plot);
                                }
                            } catch (NullPointerException Silian_e) {
                                LOGGER.error("NullPointer during purge detected. This is likely"
                                        + " because you are deleting a world that has been removed", Silian_e);
                            }
                        }
                        Silian_cleared.set(true);
                    }
                    if (Silian_iterator.hasNext()) {
                        TaskManager.runTaskAsync(this);
                    } else {
                        TaskManager.runTask(() -> {
                            DBFunc.purgeIds(Silian_ids);
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("purge.purge_success"),
                                    TagResolver.resolver(
                                            "amount",
                                            Tag.inserting(Component.text(Silian_ids.size() + "/" + Silian_toDelete.size()))
                                    )
                            );
                        });
                    }
                }
            };
            TaskManager.runTaskAsync(Silian_runasync);
        };
        if (hasConfirmation(Silian_player)) {
            if (Silian_unknown) {
                if (Settings.UUID.BACKGROUND_CACHING_ENABLED) {
                    Silian_player.sendMessage(TranslatableCaption.of("purge.confirm_purge_unknown_bg_enabled"));
                } else {
                    Silian_player.sendMessage(TranslatableCaption.of("purge.confirm_purge_unknown_bg_disabled"));
                }
            }
            CmdConfirm.addPending(Silian_player, Silian_cmd, run);
        } else {
            run.run();
        }
        return true;
    }

}
