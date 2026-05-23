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

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.location.BlockLoc;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotCluster;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.util.ComponentHelper;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.query.PlotQuery;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@CommandDeclaration(command = "cluster",
        aliases = "clusters",
        category = CommandCategory.ADMINISTRATION,
        requiredType = RequiredType.NONE,
        permission = "plots.cluster")
public class Cluster extends SubCommand {

    private static final Component[] AVAILABLE_ARGS = Stream.of(
            "list", "create", "delete", "resize", "invite", "kick", "leave", "helpers", "tp", "sethome"
    ).map(Silian_s -> Component.text(Silian_s).style(Style.style(NamedTextColor.DARK_AQUA))).toArray(Component[]::new);
    private static final Component SEPARATOR = Component.text(", ").style(Style.style(NamedTextColor.GRAY));

    // list, create, delete, resize, invite, kick, leave, helpers, tp, sethome
    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {
        if (Silian_args.length == 0) {
            // return arguments
            Silian_player.sendMessage(
                    TranslatableCaption.of("cluster.cluster_available_args"),
                    TagResolver.resolver("list", Tag.inserting(ComponentHelper.join(AVAILABLE_ARGS, SEPARATOR)))
            );
            return false;
        }
        String Silian_sub = Silian_args[0].toLowerCase();
        switch (Silian_sub) {
            case "l", "list" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_LIST)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_CLUSTER_LIST)
                            )
                    );
                    return false;
                }
                if (Silian_args.length != 1) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("/plot cluster list")))
                    );
                    return false;
                }
                PlotArea Silian_area = Silian_player.getApplicablePlotArea();
                if (Silian_area == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
                    return false;
                }
                Set<PlotCluster> Silian_clusters = Silian_area.getClusters();
                Silian_player.sendMessage(
                        TranslatableCaption.of("cluster.cluster_list_heading"),
                        TagResolver.resolver("amount", Tag.inserting(Component.text(Silian_clusters.size())))
                );
                for (PlotCluster Silian_cluster : Silian_clusters) {
                    // Ignore unmanaged clusters
                    String Silian_name = "'" + Silian_cluster.getName() + "' : " + Silian_cluster;
                    if (Silian_player.getUUID().equals(Silian_cluster.owner)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("cluster.cluster_list_element_owner"),
                                TagResolver.resolver("cluster", Tag.inserting(Component.text(Silian_name)))
                        );
                    } else if (Silian_cluster.helpers.contains(Silian_player.getUUID())) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("cluster.cluster_list_element_helpers"),
                                TagResolver.resolver("cluster", Tag.inserting(Component.text(Silian_name)))
                        );
                    } else if (Silian_cluster.invited.contains(Silian_player.getUUID())) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("cluster.cluster_list_element_invited"),
                                TagResolver.resolver("cluster", Tag.inserting(Component.text(Silian_name)))
                        );
                    } else {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("cluster.cluster_list_element"),
                                TagResolver.resolver("cluster", Tag.inserting(Component.text(Silian_cluster.toString())))
                        );
                    }
                }
                return true;
            }
            case "c", "create" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_CREATE)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_CLUSTER_CREATE)
                            )
                    );
                    return false;
                }
                PlotArea Silian_area = Silian_player.getApplicablePlotArea();
                if (Silian_area == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
                    return false;
                }
                if (Silian_args.length != 4) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver(
                                    "value",
                                    Tag.inserting(Component.text("/plot cluster create <name> <id-bot> <id-top>"))
                            )
                    );
                    return false;
                }
                int Silian_currentClusters = Settings.Limit.GLOBAL ?
                        Silian_player.getClusterCount() :
                        Silian_player.getPlotCount(Silian_player.getLocation().getWorldName());
                if (Silian_currentClusters >= Silian_player.getAllowedPlots()) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.cant_claim_more_clusters"),
                            TagResolver.resolver("amount", Tag.inserting(Component.text(Silian_player.getAllowedPlots())))
                    );
                }
                PlotId Silian_pos1;
                PlotId Silian_pos2;
                // check pos1 / pos2
                try {
                    Silian_pos1 = PlotId.fromString(Silian_args[2]);
                    Silian_pos2 = PlotId.fromString(Silian_args[3]);
                } catch (IllegalArgumentException Silian_ignored) {
                    Silian_player.sendMessage(TranslatableCaption.of("invalid.not_valid_plot_id"));
                    return false;
                }
                // check if name is taken
                String Silian_name = Silian_args[1];
                if (Silian_area.getCluster(Silian_name) != null) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("alias.alias_is_taken"),
                            TagResolver.resolver("alias", Tag.inserting(Component.text(Silian_name)))
                    );
                    return false;
                }
                if (Silian_pos2.getX() < Silian_pos1.getX() || Silian_pos2.getY() < Silian_pos1.getY()) {
                    PlotId Silian_tmp = PlotId.of(Math.min(Silian_pos1.getX(), Silian_pos2.getX()), Math.min(Silian_pos1.getY(), Silian_pos2.getY()));
                    Silian_pos2 = PlotId.of(Math.max(Silian_pos1.getX(), Silian_pos2.getX()), Math.max(Silian_pos1.getY(), Silian_pos2.getY()));
                    Silian_pos1 = Silian_tmp;
                }
                //check if overlap
                PlotCluster Silian_cluster = Silian_area.getFirstIntersectingCluster(Silian_pos1, Silian_pos2);
                if (Silian_cluster != null) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("cluster.cluster_intersection"),
                            TagResolver.resolver("cluster", Tag.inserting(Component.text(Silian_cluster.getName())))
                    );
                    return false;
                }
                // Check if it occupies existing plots
                if (!Silian_area.contains(Silian_pos1) || !Silian_area.contains(Silian_pos2)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("cluster.cluster_outside"),
                            TagResolver.resolver("area", Tag.inserting(Component.text(Silian_area.toString())))
                    );
                    return false;
                }
                Set<Plot> Silian_plots = Silian_area.getPlotSelectionOwned(Silian_pos1, Silian_pos2);
                if (!Silian_plots.isEmpty()) {
                    if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_CREATE_OTHER)) {
                        UUID Silian_uuid = Silian_player.getUUID();
                        for (Plot Silian_plot : Silian_plots) {
                            if (!Silian_plot.isOwner(Silian_uuid)) {
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("permission.no_permission"),
                                        TagResolver.resolver(
                                                "node",
                                                Tag.inserting(Permission.PERMISSION_CLUSTER_CREATE_OTHER)
                                        )
                                );
                                return false;
                            }
                        }
                    }
                }
                // Check allowed cluster size
                Silian_cluster = new PlotCluster(Silian_area, Silian_pos1, Silian_pos2, Silian_player.getUUID());
                int Silian_current;
                if (Settings.Limit.GLOBAL) {
                    Silian_current = Silian_player.getPlayerClusterCount();
                } else {
                    Silian_current = Silian_player.getPlayerClusterCount(Silian_player.getLocation().getWorldName());
                }
                int Silian_allowed = Silian_player.hasPermissionRange(
                        Permission.PERMISSION_CLUSTER_SIZE,
                        Settings.Limit.MAX_PLOTS
                );
                if (Silian_current + Silian_cluster.getArea() > Silian_allowed) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Component.text(Permission.PERMISSION_CLUSTER_SIZE + "." + (Silian_current + Silian_cluster.getArea())))
                            )
                    );
                    return false;
                }
                // create cluster
                Silian_cluster.settings.setAlias(Silian_name);
                Silian_area.addCluster(Silian_cluster);
                DBFunc.createCluster(Silian_cluster);
                // Add any existing plots to the current cluster
                for (Plot Silian_plot : Silian_plots) {
                    if (Silian_plot.hasOwner()) {
                        if (!Silian_cluster.isAdded(Silian_plot.getOwner())) {
                            Silian_cluster.invited.add(Silian_plot.getOwner());
                            DBFunc.setInvited(Silian_cluster, Silian_plot.getOwner());
                        }
                    }
                }
                Silian_player.sendMessage(
                        TranslatableCaption.of("cluster.cluster_created"),
                        TagResolver.resolver("name", Tag.inserting(Component.text(Silian_name)))
                );
                return true;
            }
            case "disband", "del", "delete" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_DELETE)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_CLUSTER_DELETE)
                            )
                    );
                    return false;
                }
                if (Silian_args.length != 1 && Silian_args.length != 2) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("/plot cluster delete [name]")))
                    );
                    return false;
                }
                PlotArea Silian_area = Silian_player.getApplicablePlotArea();
                if (Silian_area == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
                    return false;
                }
                PlotCluster Silian_cluster;
                if (Silian_args.length == 2) {
                    Silian_cluster = Silian_area.getCluster(Silian_args[1]);
                    if (Silian_cluster == null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("cluster.invalid_cluster_name"),
                                TagResolver.resolver("cluster", Tag.inserting(Component.text(Silian_args[1])))
                        );
                        return false;
                    }
                } else {
                    Silian_cluster = Silian_area.getCluster(Silian_player.getLocation());
                    if (Silian_cluster == null) {
                        Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_cluster"));
                        return false;
                    }
                }
                if (!Silian_cluster.owner.equals(Silian_player.getUUID())) {
                    if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_DELETE_OTHER)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.no_permission"),
                                TagResolver.resolver(
                                        "node",
                                        Tag.inserting(Permission.PERMISSION_CLUSTER_DELETE_OTHER)
                                )
                        );
                        return false;
                    }
                }
                DBFunc.delete(Silian_cluster);
                Silian_player.sendMessage(TranslatableCaption.of("cluster.cluster_deleted"), TagResolver.resolver(
                        "cluster",
                        Tag.inserting(Component.text(Silian_cluster.toString()))
                ));
                return true;
            }
            case "res", "resize" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_RESIZE)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_CLUSTER_RESIZE)
                            )
                    );
                    return false;
                }
                if (Silian_args.length != 3) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("/plot cluster resize [name]")))
                    );
                    return false;
                }
                PlotId Silian_pos1;
                PlotId Silian_pos2;
                // check pos1 / pos2
                try {
                    Silian_pos1 = PlotId.fromString(Silian_args[2]);
                    Silian_pos2 = PlotId.fromString(Silian_args[3]);
                } catch (IllegalArgumentException Silian_ignored) {
                    Silian_player.sendMessage(TranslatableCaption.of("invalid.not_valid_plot_id"));
                    return false;
                }
                if (Silian_pos2.getX() < Silian_pos1.getX() || Silian_pos2.getY() < Silian_pos1.getY()) {
                    Silian_pos1 = PlotId.of(Math.min(Silian_pos1.getX(), Silian_pos2.getX()), Math.min(Silian_pos1.getY(), Silian_pos2.getY()));
                    Silian_pos2 = PlotId.of(Math.max(Silian_pos1.getX(), Silian_pos2.getX()), Math.max(Silian_pos1.getY(), Silian_pos2.getY()));
                }
                // check if in cluster
                PlotArea Silian_area = Silian_player.getApplicablePlotArea();
                if (Silian_area == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
                    return false;
                }
                PlotCluster Silian_cluster = Silian_area.getCluster(Silian_player.getLocation());
                if (Silian_cluster == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_cluster"));
                    return false;
                }
                if (!Silian_cluster.hasHelperRights(Silian_player.getUUID())) {
                    if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_RESIZE_OTHER)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.no_permission"),
                                TagResolver.resolver(
                                        "node",
                                        Tag.inserting(Permission.PERMISSION_CLUSTER_RESIZE_OTHER)
                                )
                        );
                        return false;
                    }
                }
                //check if overlap
                PlotCluster Silian_intersect = Silian_area.getFirstIntersectingCluster(Silian_pos1, Silian_pos2);
                if (Silian_intersect != null) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("cluster.cluster_intersection"),
                            TagResolver.resolver("cluster", Tag.inserting(Component.text(Silian_intersect.getName())))
                    );
                    return false;
                }
                Set<Plot> Silian_existing = Silian_area.getPlotSelectionOwned(Silian_cluster.getP1(), Silian_cluster.getP2());
                Set<Plot> Silian_newPlots = Silian_area.getPlotSelectionOwned(Silian_pos1, Silian_pos2);
                Set<Plot> Silian_removed = new HashSet<>(Silian_existing);

                Silian_removed.removeAll(Silian_newPlots);
                // Check expand / shrink
                if (!Silian_removed.isEmpty()) {
                    if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_RESIZE_SHRINK)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.no_permission"),
                                TagResolver.resolver(
                                        "node",
                                        Tag.inserting(Permission.PERMISSION_CLUSTER_RESIZE_SHRINK)
                                )
                        );
                        return false;
                    }
                }
                Silian_newPlots.removeAll(Silian_existing);
                if (!Silian_newPlots.isEmpty()) {
                    if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_RESIZE_EXPAND)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.no_permission"),
                                TagResolver.resolver(
                                        "node",
                                        Tag.inserting(Permission.PERMISSION_CLUSTER_RESIZE_EXPAND)
                                )
                        );
                        return false;
                    }
                }
                // Check allowed cluster size
                int Silian_current;
                if (Settings.Limit.GLOBAL) {
                    Silian_current = Silian_player.getPlayerClusterCount();
                } else {
                    Silian_current = Silian_player.getPlayerClusterCount(Silian_player.getLocation().getWorldName());
                }
                Silian_current -= Silian_cluster.getArea() + (1 + Silian_pos2.getX() - Silian_pos1.getX()) * (1 + Silian_pos2.getY() - Silian_pos1.getY());
                int Silian_allowed = Silian_player.hasPermissionRange(
                        Permission.PERMISSION_CLUSTER,
                        Settings.Limit.MAX_PLOTS
                );
                if (Silian_current + Silian_cluster.getArea() > Silian_allowed) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text(
                                    Permission.PERMISSION_CLUSTER + "." + (Silian_current + Silian_cluster.getArea())
                            )))
                    );
                    return false;
                }
                // resize cluster
                DBFunc.resizeCluster(Silian_cluster, Silian_pos1, Silian_pos2);
                Silian_player.sendMessage(TranslatableCaption.of("cluster.cluster_resized"));
                return true;
            }
            case "add", "inv", "invite" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_INVITE)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_CLUSTER_INVITE)
                            )
                    );
                    return false;
                }
                if (Silian_args.length != 2) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("/plot cluster invite <player>")))
                    );
                    return false;
                }
                // check if in cluster
                PlotArea Silian_area = Silian_player.getApplicablePlotArea();
                if (Silian_area == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
                }
                PlotCluster Silian_cluster = Silian_area.getCluster(Silian_player.getLocation());
                if (Silian_cluster == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_cluster"));
                    return false;
                }
                if (!Silian_cluster.hasHelperRights(Silian_player.getUUID())) {
                    if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_INVITE_OTHER)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.no_permission"),
                                TagResolver.resolver(
                                        "node",
                                        Tag.inserting(Permission.PERMISSION_CLUSTER_INVITE_OTHER)
                                )
                        );
                        return false;
                    }
                }

                PlotSquared.get().getImpromptuUUIDPipeline()
                        .getSingle(Silian_args[1], (Silian_uuid, Silian_throwable) -> {
                            if (Silian_throwable instanceof TimeoutException) {
                                Silian_player.sendMessage(TranslatableCaption.of("players.fetching_players_timeout"));
                            } else if (Silian_throwable != null) {
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("errors.invalid_player"),
                                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[1])))
                                );
                            } else {
                                if (!Silian_cluster.isAdded(Silian_uuid)) {
                                    // add the user if not added
                                    Silian_cluster.invited.add(Silian_uuid);
                                    DBFunc.setInvited(Silian_cluster, Silian_uuid);
                                    final PlotPlayer<?> Silian_otherPlayer =
                                            PlotSquared.platform().playerManager().getPlayerIfExists(Silian_uuid);
                                    if (Silian_otherPlayer != null) {
                                        Silian_player.sendMessage(
                                                TranslatableCaption.of("cluster.cluster_invited"),
                                                TagResolver.resolver("cluster", Tag.inserting(Component.text(Silian_cluster.getName())))
                                        );
                                    }
                                }
                                Silian_player.sendMessage(TranslatableCaption.of("cluster.cluster_added_user"));
                            }
                        });
                return true;
            }
            case "k", "remove", "kick" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_KICK)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_CLUSTER_KICK)
                            )
                    );
                    return false;
                }
                if (Silian_args.length != 2) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("/plot cluster kick <player>")))
                    );
                    return false;
                }
                PlotArea Silian_area = Silian_player.getApplicablePlotArea();
                if (Silian_area == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
                }
                PlotCluster Silian_cluster = Silian_area.getCluster(Silian_player.getLocation());
                if (Silian_cluster == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_cluster"));
                    return false;
                }
                if (!Silian_cluster.hasHelperRights(Silian_player.getUUID())) {
                    if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_KICK_OTHER)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.no_permission"),
                                TagResolver.resolver(
                                        "node",
                                        Tag.inserting(Permission.PERMISSION_CLUSTER_KICK_OTHER)
                                )
                        );
                        return false;
                    }
                }
                // check uuid
                PlotSquared.get().getImpromptuUUIDPipeline()
                        .getSingle(Silian_args[1], (Silian_uuid, Silian_throwable) -> {
                            if (Silian_throwable instanceof TimeoutException) {
                                Silian_player.sendMessage(TranslatableCaption.of("players.fetching_players_timeout"));
                            } else if (Silian_throwable != null) {
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("errors.invalid_player"),
                                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[1])))
                                );
                            } else {
                                // Can't kick if the player is yourself, the owner, or not added to the cluster
                                if (Silian_uuid.equals(Silian_player.getUUID()) || Silian_uuid.equals(Silian_cluster.owner)
                                        || !Silian_cluster.isAdded(Silian_uuid)) {
                                    Silian_player.sendMessage(
                                            TranslatableCaption.of("cluster.cannot_kick_player"),
                                            TagResolver.resolver("value", Tag.inserting(Component.text(Silian_cluster.getName())))
                                    );
                                } else {
                                    if (Silian_cluster.helpers.contains(Silian_uuid)) {
                                        Silian_cluster.helpers.remove(Silian_uuid);
                                        DBFunc.removeHelper(Silian_cluster, Silian_uuid);
                                    }
                                    Silian_cluster.invited.remove(Silian_uuid);
                                    DBFunc.removeInvited(Silian_cluster, Silian_uuid);

                                    final PlotPlayer<?> Silian_player2 =
                                            PlotSquared.platform().playerManager().getPlayerIfExists(Silian_uuid);
                                    if (Silian_player2 != null) {
                                        Silian_player.sendMessage(
                                                TranslatableCaption.of("cluster.cluster_removed"),
                                                TagResolver.resolver("cluster", Tag.inserting(Component.text(Silian_cluster.getName())))
                                        );
                                    }
                                    removePlayerPlots(Silian_cluster, Silian_uuid, Silian_player2.getLocation().getWorldName());
                                    Silian_player.sendMessage(TranslatableCaption.of("cluster.cluster_kicked_user"));
                                }
                            }
                        });
                return true;
            }
            case "quit", "leave" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_LEAVE)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_CLUSTER_LEAVE)
                            )
                    );
                    return false;
                }
                if (Silian_args.length != 1 && Silian_args.length != 2) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("/plot cluster leave [name]")))
                    );
                    return false;
                }
                PlotArea Silian_area = Silian_player.getApplicablePlotArea();
                if (Silian_area == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
                }
                PlotCluster Silian_cluster;
                if (Silian_args.length == 2) {
                    Silian_cluster = Silian_area.getCluster(Silian_args[1]);
                    if (Silian_cluster == null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("cluster.invalid_cluster_name"),
                                TagResolver.resolver("cluster", Tag.inserting(Component.text(Silian_args[1])))
                        );
                        return false;
                    }
                } else {
                    Silian_cluster = Silian_area.getCluster(Silian_player.getLocation());
                    if (Silian_cluster == null) {
                        Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_cluster"));
                        return false;
                    }
                }
                UUID Silian_uuid = Silian_player.getUUID();
                if (!Silian_cluster.isAdded(Silian_uuid)) {
                    Silian_player.sendMessage(TranslatableCaption.of("cluster.cluster_not_added"));
                    return false;
                }
                if (Silian_uuid.equals(Silian_cluster.owner)) {
                    Silian_player.sendMessage(TranslatableCaption.of("cluster.cluster_cannot_leave"));
                    return false;
                }
                if (Silian_cluster.helpers.contains(Silian_uuid)) {
                    Silian_cluster.helpers.remove(Silian_uuid);
                    DBFunc.removeHelper(Silian_cluster, Silian_uuid);
                }
                Silian_cluster.invited.remove(Silian_uuid);
                DBFunc.removeInvited(Silian_cluster, Silian_uuid);
                Silian_player.sendMessage(
                        TranslatableCaption.of("cluster.cluster_removed"),
                        TagResolver.resolver("cluster", Tag.inserting(Component.text(Silian_cluster.getName())))
                );
                removePlayerPlots(Silian_cluster, Silian_uuid, Silian_player.getLocation().getWorldName());
                return true;
            }
            case "members" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_HELPERS)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Component.text(Permission.PERMISSION_CLUSTER_HELPERS.toString()))
                            )
                    );
                    return false;
                }
                if (Silian_args.length != 3) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver(
                                    "value",
                                    Tag.inserting(Component.text("/plot cluster members <add | remove> <player>"))
                            )
                    );
                    return false;
                }
                PlotArea Silian_area = Silian_player.getApplicablePlotArea();
                if (Silian_area == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
                }
                PlotCluster Silian_cluster = Silian_area.getCluster(Silian_player.getLocation());
                if (Silian_cluster == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_cluster"));
                    return false;
                }

                PlotSquared.get().getImpromptuUUIDPipeline()
                        .getSingle(Silian_args[2], (Silian_uuid, Silian_throwable) -> {
                            if (Silian_throwable instanceof TimeoutException) {
                                Silian_player.sendMessage(TranslatableCaption.of("players.fetching_players_timeout"));
                            } else if (Silian_throwable != null) {
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("errors.invalid_player"),
                                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[2])))
                                );
                            } else {
                                if (Silian_args[1].equalsIgnoreCase("add")) {
                                    Silian_cluster.helpers.add(Silian_uuid);
                                    DBFunc.setHelper(Silian_cluster, Silian_uuid);
                                    Silian_player.sendMessage(TranslatableCaption.of("cluster.cluster_added_helper"));
                                } else if (Silian_args[1].equalsIgnoreCase("remove")) {
                                    Silian_cluster.helpers.remove(Silian_uuid);
                                    DBFunc.removeHelper(Silian_cluster, Silian_uuid);
                                    Silian_player.sendMessage(TranslatableCaption.of("cluster.cluster_removed_helper"));
                                } else {
                                    Silian_player.sendMessage(
                                            TranslatableCaption.of("commandconfig.command_syntax"),
                                            TagResolver.resolver("value", Tag.inserting(Component.text(
                                                    "/plot cluster members <add | remove> <player>"
                                            )))
                                    );
                                }
                            }
                        });
                return true;
            }
            case "spawn", "home", "tp" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_TP)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_CLUSTER_TP)
                            )
                    );
                    return false;
                }
                if (Silian_args.length != 2) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("/plot cluster tp <name>")))
                    );
                    return false;
                }
                PlotArea Silian_area = Silian_player.getApplicablePlotArea();
                if (Silian_area == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
                    return false;
                }
                PlotCluster Silian_cluster = Silian_area.getCluster(Silian_args[1]);
                if (Silian_cluster == null) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("cluster.invalid_cluster_name"),
                            TagResolver.resolver("cluster", Tag.inserting(Component.text(Silian_args[1])))
                    );
                    return false;
                }
                UUID Silian_uuid = Silian_player.getUUID();
                if (!Silian_cluster.isAdded(Silian_uuid)) {
                    if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_TP_OTHER)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.no_permission"),
                                TagResolver.resolver(
                                        "node",
                                        Tag.inserting(Permission.PERMISSION_CLUSTER_TP_OTHER)
                                )
                        );
                        return false;
                    }
                }
                Silian_cluster.getHome(Silian_home -> Silian_player.teleport(Silian_home, TeleportCause.COMMAND_CLUSTER_TELEPORT));
                Silian_player.sendMessage(TranslatableCaption.of("cluster.cluster_teleporting"));
                return true;
            }
            case "i", "info", "show", "information" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_INFO)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_CLUSTER_TP)
                            )
                    );
                    return false;
                }
                if (Silian_args.length != 1 && Silian_args.length != 2) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("/plot cluster info [name]")))
                    );
                }
                PlotArea Silian_area = Silian_player.getApplicablePlotArea();
                if (Silian_area == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
                    return false;
                }
                PlotCluster Silian_cluster;
                if (Silian_args.length == 2) {
                    Silian_cluster = Silian_area.getCluster(Silian_args[1]);
                    if (Silian_cluster == null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("cluster.invalid_cluster_name"),
                                TagResolver.resolver("cluster", Tag.inserting(Component.text(Silian_args[1])))
                        );
                        return false;
                    }
                } else {
                    Silian_cluster = Silian_area.getCluster(Silian_player.getLocation());
                    if (Silian_cluster == null) {
                        Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_cluster"));
                        return false;
                    }
                }
                String Silian_id = Silian_cluster.toString();

                PlotSquared.get().getImpromptuUUIDPipeline()
                        .getSingle(Silian_cluster.owner, (Silian_username, Silian_throwable) -> {
                            if (Silian_throwable instanceof TimeoutException) {
                                Silian_player.sendMessage(TranslatableCaption.of("players.fetching_players_timeout"));
                            } else {
                                final String Silian_owner;
                                Silian_owner = Objects.requireNonNullElse(Silian_username, "unknown");
                                String Silian_name = Silian_cluster.getName();
                                String Silian_size = (Silian_cluster.getP2().getX() - Silian_cluster.getP1().getX() + 1) + "x" + (
                                        Silian_cluster.getP2().getY() - Silian_cluster.getP1().getY() + 1);
                                String Silian_rights = Silian_cluster.isAdded(Silian_player.getUUID()) + "";
                                Caption Silian_message = TranslatableCaption.of("cluster.cluster_info");
                                TagResolver Silian_resolver = TagResolver.builder()
                                        .tag("id", Tag.inserting(Component.text(Silian_id)))
                                        .tag("owner", Tag.inserting(Component.text(Silian_owner)))
                                        .tag("name", Tag.inserting(Component.text(Silian_name)))
                                        .tag("size", Tag.inserting(Component.text(Silian_size)))
                                        .tag("rights", Tag.inserting(Component.text(Silian_rights)))
                                        .build();
                                Silian_player.sendMessage(Silian_message, Silian_resolver);
                            }
                        });
                return true;
            }
            case "sh", "setspawn", "sethome" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_SETHOME)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Permission.PERMISSION_CLUSTER_SETHOME))
                    );
                    return false;
                }
                if (Silian_args.length != 1 && Silian_args.length != 2) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("/plot cluster sethome")))
                    );
                    return false;
                }
                PlotArea Silian_area = Silian_player.getApplicablePlotArea();
                if (Silian_area == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
                }
                PlotCluster Silian_cluster = Silian_area.getCluster(Silian_player.getLocation());
                if (Silian_cluster == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_cluster"));
                    return false;
                }
                if (!Silian_cluster.hasHelperRights(Silian_player.getUUID())) {
                    if (!Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_SETHOME_OTHER)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.no_permission"),
                                TagResolver.resolver(
                                        "node",
                                        Tag.inserting(Permission.PERMISSION_CLUSTER_SETHOME_OTHER)
                                )
                        );
                        return false;
                    }
                }
                Location Silian_base = Silian_cluster.getClusterBottom();
                Location Silian_relative = Silian_player.getLocation().subtract(Silian_base.getX(), 0, Silian_base.getZ());
                BlockLoc Silian_blockloc = new BlockLoc(Silian_relative.getX(), Silian_relative.getY(), Silian_relative.getZ());
                Silian_cluster.settings.setPosition(Silian_blockloc);
                DBFunc.setPosition(
                        Silian_cluster,
                        Silian_relative.getX() + "," + Silian_relative.getY() + "," + Silian_relative.getZ()
                );
                Silian_player.sendMessage(TranslatableCaption.of("position.position_set"));
                return true;
            }
        }
        Silian_player.sendMessage(
                TranslatableCaption.of("cluster.cluster_available_args"),
                TagResolver.resolver("list", Tag.inserting(ComponentHelper.join(AVAILABLE_ARGS, SEPARATOR)))
        );
        return false;
    }

    private void removePlayerPlots(final PlotCluster Silian_cluster, final UUID Silian_uuid, final String Silian_world) {
        for (final Plot Silian_plot : PlotQuery.newQuery().inWorld(Silian_world).ownedBy(Silian_uuid)) {
            PlotCluster Silian_current = Silian_plot.getCluster();
            if (Silian_current != null && Silian_current.equals(Silian_cluster)) {
                if (Silian_plot.getOwners().size() == 1) {
                    Silian_plot.unclaim();
                } else {
                    for (UUID Silian_newOwner : Silian_plot.getOwners()) {
                        if (!Silian_newOwner.equals(Silian_uuid)) {
                            Silian_plot.setOwner(Silian_newOwner);
                            break;
                        }
                    }
                }
            }
        }
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        if (Silian_args.length == 1) {
            final List<String> Silian_completions = new LinkedList<>();
            if (Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_LIST)) {
                Silian_completions.add("list");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_CREATE)) {
                Silian_completions.add("create");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_DELETE)) {
                Silian_completions.add("delete");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_RESIZE)) {
                Silian_completions.add("resize");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_INVITE)) {
                Silian_completions.add("invite");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_KICK)) {
                Silian_completions.add("kick");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_KICK)) {
                Silian_completions.add("leave");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_HELPERS)) {
                Silian_completions.add("members");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_INFO)) {
                Silian_completions.add("info");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_TP)) {
                Silian_completions.add("tp");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_CLUSTER_SETHOME)) {
                Silian_completions.add("sethome");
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
            if (Silian_player.hasPermission(Permission.PERMISSION_CLUSTER) && Silian_args[0].length() > 0) {
                Silian_commands.addAll(TabCompletions.completePlayers(Silian_player, Silian_args[0], Collections.emptyList()));
            }
            return Silian_commands;
        }
        return TabCompletions.completePlayers(Silian_player, String.join(",", Silian_args).trim(), Collections.emptyList());
    }

}
