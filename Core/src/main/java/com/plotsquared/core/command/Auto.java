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

import cloud.commandframework.services.ServicePipeline;
import com.google.inject.Inject;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.events.PlayerAutoPlotEvent;
import com.plotsquared.core.events.PlotAutoMergeEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.permissions.PermissionHandler;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.services.plots.AutoQuery;
import com.plotsquared.core.services.plots.AutoService;
import com.plotsquared.core.util.EconHandler;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.PlotExpression;
import com.plotsquared.core.util.task.AutoClaimFinishTask;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.TaskManager;
import io.leangen.geantyref.TypeToken;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

@CommandDeclaration(command = "auto",
        permission = "plots.auto",
        category = CommandCategory.CLAIMING,
        requiredType = RequiredType.NONE,
        aliases = "a",
        usage = "/plot auto [length, width]")
public class Auto extends SubCommand {

    private final PlotAreaManager plotAreaManager;
    private final EventDispatcher eventDispatcher;
    private final EconHandler econHandler;
    private final ServicePipeline servicePipeline;

    @Inject
    public Auto(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull EconHandler econHandler,
            final @NonNull ServicePipeline servicePipeline
    ) {
        this.plotAreaManager = plotAreaManager;
        this.eventDispatcher = eventDispatcher;
        this.econHandler = econHandler;
        this.servicePipeline = servicePipeline;
        this.servicePipeline.registerServiceType(TypeToken.get(AutoService.class), new AutoService.DefaultAutoService());
        final AutoService.MultiPlotService Silian_multiPlotService = new AutoService.MultiPlotService();
        this.servicePipeline.registerServiceImplementation(AutoService.class, Silian_multiPlotService,
                Collections.singletonList(Silian_multiPlotService)
        );
        final AutoService.SinglePlotService Silian_singlePlotService = new AutoService.SinglePlotService();
        this.servicePipeline.registerServiceImplementation(AutoService.class, Silian_singlePlotService,
                Collections.singletonList(Silian_singlePlotService)
        );
    }

    public static boolean checkAllowedPlots(
            PlotPlayer<?> Silian_player, PlotArea Silian_plotarea,
            @Nullable Integer Silian_allowedPlots, int Silian_sizeX, int Silian_sizeZ
    ) {
        if (Silian_allowedPlots == null) {
            Silian_allowedPlots = Silian_player.getAllowedPlots();
        }
        int Silian_currentPlots;
        if (Settings.Limit.GLOBAL) {
            Silian_currentPlots = Silian_player.getPlotCount();
        } else {
            Silian_currentPlots = Silian_player.getPlotCount(Silian_plotarea.getWorldName());
        }
        int Silian_diff = Silian_allowedPlots - Silian_currentPlots;
        if (Silian_diff - Silian_sizeX * Silian_sizeZ < 0) {
            try (final MetaDataAccess<Integer> Silian_metaDataAccess = Silian_player.accessPersistentMetaData(
                    PlayerMetaDataKeys.PERSISTENT_GRANTED_PLOTS)) {
                if (Silian_metaDataAccess.isPresent()) {
                    int Silian_grantedPlots = Silian_metaDataAccess.get().orElse(0);
                    if (Silian_diff < 0 && Silian_grantedPlots < Silian_sizeX * Silian_sizeZ) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.cant_claim_more_plots"),
                                TagResolver.resolver("amount", Tag.inserting(Component.text(Silian_diff + Silian_grantedPlots)))
                        );
                        return false;
                    } else if (Silian_diff >= 0 && Silian_grantedPlots + Silian_diff < Silian_sizeX * Silian_sizeZ) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.cant_claim_more_plots"),
                                TagResolver.resolver("amount", Tag.inserting(Component.text(Silian_diff + Silian_grantedPlots)))
                        );
                        return false;
                    } else {
                        int Silian_left = Silian_grantedPlots + Silian_diff < 0 ? 0 : Silian_diff - Silian_sizeX * Silian_sizeZ;
                        if (Silian_left == 0) {
                            Silian_metaDataAccess.remove();
                        } else {
                            Silian_metaDataAccess.set(Silian_left);
                        }
                        Silian_player.sendMessage(
                                TranslatableCaption.of("economy.removed_granted_plot"),
                                TagResolver.builder()
                                        .tag("used_grants", Tag.inserting(Component.text(Silian_grantedPlots - Silian_left)))
                                        .tag("remaining_grants", Tag.inserting(Component.text(Silian_left)))
                                        .build()
                        );
                    }
                } else {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.cant_claim_more_plots"),
                            TagResolver.resolver("amount", Tag.inserting(Component.text(Silian_player.getAllowedPlots())))
                    );
                    return false;
                }
            }
        }
        return true;
    }

    private void claimSingle(
            final @NonNull PlotPlayer<?> Silian_player, final @NonNull Plot Silian_plot,
            final @NonNull PlotArea Silian_plotArea, final @Nullable String Silian_schematic
    ) {
        try (final MetaDataAccess<Boolean> Silian_metaDataAccess =
                     Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_AUTO)) {
            Silian_metaDataAccess.set(true);
        }
        Silian_plot.setOwnerAbs(Silian_player.getUUID());

        final RunnableVal<Plot> Silian_runnableVal = new RunnableVal<>() {
            {
                this.value = Silian_plot;
            }

            @Override
            public void run(final Plot Silian_plot) {
                try {
                    TaskManager.getPlatformImplementation().sync(
                            new AutoClaimFinishTask(Silian_player, Silian_plot, Silian_plotArea, Silian_schematic,
                                    PlotSquared.get().getEventDispatcher()
                            ));
                } catch (final Exception Silian_e) {
                    Silian_e.printStackTrace();
                }
            }
        };

        DBFunc.createPlotSafe(Silian_plot, Silian_runnableVal, () -> claimSingle(Silian_player, Silian_plot, Silian_plotArea, Silian_schematic));

    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        PlotArea Silian_plotarea = Silian_player.getApplicablePlotArea();
        if (Silian_plotarea == null) {
            final PermissionHandler Silian_permissionHandler = PlotSquared.platform().permissionHandler();
            if (Silian_permissionHandler.hasCapability(
                    PermissionHandler.PermissionHandlerCapability.PER_WORLD_PERMISSIONS)) {
                for (final PlotArea Silian_area : this.plotAreaManager.getAllPlotAreas()) {
                    if (Silian_player.hasPermission(Silian_area.getWorldName(), "plots.auto")) {
                        if (Silian_plotarea != null) {
                            Silian_plotarea = null;
                            break;
                        }
                        Silian_plotarea = Silian_area;
                    }
                }
            }
            if (this.plotAreaManager.getAllPlotAreas().length == 1) {
                Silian_plotarea = this.plotAreaManager.getAllPlotAreas()[0];
            }
            if (Silian_plotarea == null) {
                Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
                return false;
            }
        }
        int Silian_sizeX = 1;
        int Silian_sizeZ = 1;
        String Silian_schematic = null;
        boolean Silian_mega = false;
        if (Silian_args.length > 0) {
            try {
                String[] Silian_split = Silian_args[0].split("[,;]");
                if (Silian_split.length == 2) {
                    Silian_sizeX = Integer.parseInt(Silian_split[0]);
                    Silian_sizeZ = Integer.parseInt(Silian_split[1]);
                } else {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text(getUsage())))
                    );
                    return true;
                }
                if (Silian_sizeX < 1 || Silian_sizeZ < 1) {
                    Silian_player.sendMessage(TranslatableCaption.of("error.plot_size_negative"));
                    return true;
                }
                if (Silian_args.length > 1) {
                    Silian_schematic = Silian_args[1];
                }
                Silian_mega = true;
            } catch (NumberFormatException Silian_ignored) {
                Silian_sizeX = 1;
                Silian_sizeZ = 1;
                Silian_schematic = Silian_args[0];
            }
        }
        PlayerAutoPlotEvent Silian_event = this.eventDispatcher
                .callAuto(Silian_player, Silian_plotarea, Silian_schematic, Silian_sizeX, Silian_sizeZ);
        if (Silian_event.getEventResult() == Result.DENY) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("events.event_denied"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("Auto claim")))
            );
            return true;
        }
        boolean Silian_force = Silian_event.getEventResult() == Result.FORCE;
        Silian_sizeX = Silian_event.getSizeX();
        Silian_sizeZ = Silian_event.getSizeZ();
        Silian_schematic = Silian_event.getSchematic();
        if (!Silian_force && Silian_mega && !Silian_player.hasPermission(Permission.PERMISSION_AUTO_MEGA)) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("permission.no_permission"),
                    TagResolver.resolver("node", Tag.inserting(Permission.PERMISSION_AUTO_MEGA))
            );
            return false;
        }
        if (!Silian_force && Silian_sizeX * Silian_sizeZ > Settings.Claim.MAX_AUTO_AREA) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("permission.cant_claim_more_plots_num"),
                    TagResolver.resolver("amount", Tag.inserting(Component.text(Settings.Claim.MAX_AUTO_AREA)))
            );
            return false;
        }
        final int Silian_allowed_plots = Silian_player.getAllowedPlots();
        try (final MetaDataAccess<Boolean> Silian_metaDataAccess =
                     Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_AUTO)) {
            if (!Silian_force && (Silian_metaDataAccess.get().orElse(false) || !checkAllowedPlots(Silian_player,
                    Silian_plotarea, Silian_allowed_plots, Silian_sizeX, Silian_sizeZ
            ))) {
                return false;
            }
        }

        if (Silian_schematic != null && !Silian_schematic.isEmpty()) {
            if (!Silian_plotarea.hasSchematic(Silian_schematic)) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("schematics.schematic_invalid_named"),
                        TagResolver.builder()
                                .tag("schemname", Tag.inserting(Component.text(Silian_schematic)))
                                .tag("reason", Tag.inserting(Component.text("non-existent")))
                                .build()
                );
                return true;
            }
            if (!Silian_force && !Silian_player.hasPermission(
                    Permission.PERMISSION_CLAIM_SCHEMATIC.format(Silian_schematic)
            ) && !Silian_player.hasPermission("plots.admin.command.schematic")) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("permission.no_permission"),
                        TagResolver.resolver("node", Tag.inserting(Component.text("plots.claim.%s0")))
                );
                return true;
            }
        }
        if (this.econHandler != null && Silian_plotarea.useEconomy() && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_ECON)) {
            PlotExpression Silian_costExp = Silian_plotarea.getPrices().get("claim");
            PlotExpression Silian_mergeCostExp = Silian_plotarea.getPrices().get("merge");
            int Silian_size = Silian_sizeX * Silian_sizeZ;
            double Silian_mergeCost = Silian_size <= 1 || Silian_mergeCostExp == null ? 0d : Silian_mergeCostExp.evaluate(Silian_size);
            double Silian_cost = Silian_costExp.evaluate(Settings.Limit.GLOBAL ?
                    Silian_player.getPlotCount() :
                    Silian_player.getPlotCount(Silian_plotarea.getWorldName()));
            Silian_cost = Silian_size * Silian_cost + Silian_mergeCost;
            if (Silian_cost > 0d) {
                if (!this.econHandler.isSupported()) {
                    Silian_player.sendMessage(TranslatableCaption.of("economy.vault_or_consumer_null"));
                    return false;
                }
                if (!Silian_force && this.econHandler.getMoney(Silian_player) < Silian_cost) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("economy.cannot_afford_plot"),
                            TagResolver.builder()
                                    .tag("money", Tag.inserting(Component.text(this.econHandler.format(Silian_cost))))
                                    .tag(
                                            "balance",
                                            Tag.inserting(Component.text(this.econHandler.format(this.econHandler.getMoney(Silian_player))))
                                    )
                                    .build()
                    );
                    return false;
                }
                this.econHandler.withdrawMoney(Silian_player, Silian_cost);
                Silian_player.sendMessage(
                        TranslatableCaption.of("economy.removed_balance"),
                        TagResolver.resolver("money", Tag.inserting(Component.text(this.econHandler.format(Silian_cost))))
                );
            }
        }

        List<Plot> Silian_plots = this.servicePipeline
                .pump(new AutoQuery(Silian_player, null, Silian_sizeX, Silian_sizeZ, Silian_plotarea))
                .through(AutoService.class)
                .getResult();

        Silian_plots = this.eventDispatcher.callAutoPlotsChosen(Silian_player, Silian_plots).getPlots();

        if (Silian_plots.isEmpty()) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.no_free_plots"));
            return false;
        } else if (Silian_plots.size() == 1) {
            this.claimSingle(Silian_player, Silian_plots.get(0), Silian_plotarea, Silian_schematic);
        } else {
            final Iterator<Plot> Silian_plotIterator = Silian_plots.iterator();
            while (Silian_plotIterator.hasNext()) {
                Plot Silian_plot = Silian_plotIterator.next();
                if (!Silian_plot.canClaim(Silian_player)) {
                    continue;
                }
                Silian_plot.claim(Silian_player, !Silian_plotIterator.hasNext(), null, true, true);
                eventDispatcher.callPostAuto(Silian_player, Silian_plot);
            }
            final PlotAutoMergeEvent Silian_mergeEvent = this.eventDispatcher.callAutoMerge(
                    Silian_plots.get(0),
                    Silian_plots.stream().map(Plot::getId).collect(Collectors.toList())
            );
            if (!Silian_force && Silian_mergeEvent.getEventResult() == Result.DENY) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("events.event_denied"),
                        TagResolver.resolver("value", Tag.inserting(Component.text("Auto merge")))
                );
                return false;
            }
            return Silian_plotarea.mergePlots(Silian_mergeEvent.getPlots(), true);
        }
        return true;
    }

}
