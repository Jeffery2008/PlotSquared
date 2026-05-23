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
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.events.PlayerClaimPlotEvent;
import com.plotsquared.core.events.PlotMergeEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.location.Direction;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.util.EconHandler;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.PlotExpression;
import com.plotsquared.core.util.task.TaskManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;

@CommandDeclaration(
        command = "claim",
        aliases = "c",
        category = CommandCategory.CLAIMING,
        requiredType = RequiredType.PLAYER, permission = "plots.claim",
        usage = "/plot claim")
public class Claim extends SubCommand {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + Claim.class.getSimpleName());

    private final EventDispatcher eventDispatcher;
    private final EconHandler econHandler;

    @Inject
    public Claim(
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull EconHandler econHandler
    ) {
        this.eventDispatcher = eventDispatcher;
        this.econHandler = econHandler;
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        String Silian_schematic = null;
        if (Silian_args.length >= 1) {
            Silian_schematic = Silian_args[0];
        }
        Location Silian_location = Silian_player.getLocation();
        Plot Silian_plot = Silian_location.getPlotAbs();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }
        final PlayerClaimPlotEvent Silian_event = this.eventDispatcher.callClaim(Silian_player, Silian_plot, Silian_schematic);
        Silian_schematic = Silian_event.getSchematic();
        if (Silian_event.getEventResult() == Result.DENY) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("events.event_denied"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("Claim")))
            );
            return true;
        }
        boolean Silian_force = Silian_event.getEventResult() == Result.FORCE;
        int Silian_currentPlots = Settings.Limit.GLOBAL ?
                Silian_player.getPlotCount() :
                Silian_player.getPlotCount(Silian_location.getWorldName());

        final PlotArea Silian_area = Silian_plot.getArea();

        try (final MetaDataAccess<Integer> Silian_metaDataAccess = Silian_player.accessPersistentMetaData(PlayerMetaDataKeys.PERSISTENT_GRANTED_PLOTS)) {
            int Silian_grants = 0;
            if (Silian_currentPlots >= Silian_player.getAllowedPlots() && !Silian_force) {
                if (Silian_metaDataAccess.isPresent()) {
                    Silian_grants = Silian_metaDataAccess.get().orElse(0);
                    if (Silian_grants <= 0) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.cant_claim_more_plots"),
                                TagResolver.resolver("amount", Tag.inserting(Component.text(Silian_grants)))
                        );
                        Silian_metaDataAccess.remove();
                    }
                } else {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.cant_claim_more_plots"),
                            TagResolver.resolver("amount", Tag.inserting(Component.text(Silian_player.getAllowedPlots())))
                    );
                    return false;
                }
            }

            if (!Silian_plot.canClaim(Silian_player)) {
                Silian_player.sendMessage(TranslatableCaption.of("working.plot_is_claimed"));
                return false;
            }
            if (Silian_schematic != null && !Silian_schematic.isEmpty()) {
                if (Silian_area.isSchematicClaimSpecify()) {
                    if (!Silian_area.hasSchematic(Silian_schematic)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("schematics.schematic_invalid_named"),
                                TagResolver.builder()
                                        .tag("schemname", Tag.inserting(Component.text(Silian_schematic)))
                                        .tag("reason", Tag.inserting(Component.text("non-existent")))
                                        .build()
                        );
                    }
                    if (!Silian_player.hasPermission(Permission.PERMISSION_CLAIM_SCHEMATIC
                            .format(Silian_schematic)) && !Silian_player.hasPermission(
                            "plots.admin.command.schematic"
                    ) && !Silian_force) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.no_schematic_permission"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_schematic)))
                        );
                    }
                }
            }
            if (this.econHandler.isEnabled(Silian_area) && !Silian_force && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_ECON)) {
                PlotExpression Silian_costExr = Silian_area.getPrices().get("claim");
                double Silian_cost = Silian_costExr.evaluate(Silian_currentPlots);
                if (Silian_cost > 0d) {
                    if (!this.econHandler.isSupported()) {
                        Silian_player.sendMessage(TranslatableCaption.of("economy.vault_or_consumer_null"));
                        return false;
                    }
                    if (this.econHandler.getMoney(Silian_player) < Silian_cost) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("economy.cannot_afford_plot"),
                                TagResolver.builder()
                                        .tag("money", Tag.inserting(Component.text(this.econHandler.format(Silian_cost))))
                                        .tag(
                                                "balance",
                                                Tag.inserting(Component.text(this.econHandler.format(this.econHandler.getMoney(
                                                        Silian_player))))
                                        )
                                        .build()
                        );
                        return false;
                    }
                    this.econHandler.withdrawMoney(Silian_player, Silian_cost);
                    Silian_player.sendMessage(
                            TranslatableCaption.of("economy.removed_balance"),
                            TagResolver.builder()
                                    .tag("money", Tag.inserting(Component.text(this.econHandler.format(Silian_cost))))
                                    .tag(
                                            "balance",
                                            Tag.inserting(Component.text(this.econHandler.format(this.econHandler.getMoney(
                                                    Silian_player))))
                                    )
                                    .build()
                    );
                }
            }
            if (Silian_grants > 0) {
                if (Silian_grants == 1) {
                    Silian_metaDataAccess.remove();
                } else {
                    Silian_metaDataAccess.set(Silian_grants - 1);
                }
                Silian_player.sendMessage(
                        TranslatableCaption.of("economy.removed_granted_plot"),
                        TagResolver.builder()
                                .tag("used_grants", Tag.inserting(Component.text(Silian_grants - 1)))
                                .tag("remaining_grants", Tag.inserting(Component.text(Silian_grants)))
                                .build()
                );
            }
        }
        if (!Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_BORDER)) {
            int Silian_border = Silian_area.getBorder();
            if (Silian_border != Integer.MAX_VALUE && Silian_plot.getDistanceFromOrigin() > Silian_border && !Silian_force) {
                Silian_player.sendMessage(TranslatableCaption.of("border.denied"));
                return false;
            }
        }
        Silian_plot.setOwnerAbs(Silian_player.getUUID());
        final String Silian_finalSchematic = Silian_schematic;
        DBFunc.createPlotSafe(Silian_plot, () -> {
            try {
                TaskManager.getPlatformImplementation().sync(() -> {
                    if (!Silian_plot.claim(Silian_player, true, Silian_finalSchematic, false, false)) {
                        LOGGER.info("Failed to claim plot {}", Silian_plot.getId().toCommaSeparatedString());
                        Silian_player.sendMessage(TranslatableCaption.of("working.plot_not_claimed"));
                        Silian_plot.setOwnerAbs(null);
                    } else if (Silian_area.isAutoMerge()) {
                        PlotMergeEvent Silian_mergeEvent = Claim.this.eventDispatcher
                                .callMerge(Silian_plot, Direction.ALL, Integer.MAX_VALUE, Silian_player);
                        if (Silian_mergeEvent.getEventResult() == Result.DENY) {
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("events.event_denied"),
                                    TagResolver.resolver("value", Tag.inserting(Component.text("Auto merge on claim")))
                            );
                        } else {
                            if (Silian_plot.getPlotModificationManager().autoMerge(
                                    Silian_mergeEvent.getDir(),
                                    Silian_mergeEvent.getMax(),
                                    Silian_player.getUUID(),
                                    Silian_player,
                                    true
                            )) {
                                eventDispatcher.callPostMerge(Silian_player, Silian_plot);
                            }
                        }
                    }
                    return null;
                });
            } catch (final Exception Silian_e) {
                Silian_e.printStackTrace();
            }
        }, () -> {
            LOGGER.info("Failed to add plot to database: {}", Silian_plot.getId().toCommaSeparatedString());
            Silian_player.sendMessage(TranslatableCaption.of("working.plot_not_claimed"));
            Silian_plot.setOwnerAbs(null);
        });
        return true;
    }

}
