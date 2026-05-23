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
import com.plotsquared.core.events.PlotMergeEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.location.Direction;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.util.EconHandler;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.PlotExpression;
import com.plotsquared.core.util.StringMan;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.UUID;

@CommandDeclaration(command = "merge",
        aliases = "m",
        permission = "plots.merge",
        usage = "/plot merge <all | n | e | s | w> [removeroads]",
        category = CommandCategory.SETTINGS,
        requiredType = RequiredType.NONE,
        confirmation = true)
public class Merge extends SubCommand {

    public static final String[] values = new String[]{"north", "east", "south", "west"};
    public static final String[] aliases = new String[]{"n", "e", "s", "w"};

    private final EventDispatcher eventDispatcher;
    private final EconHandler econHandler;

    @Inject
    public Merge(
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull EconHandler econHandler
    ) {
        this.eventDispatcher = eventDispatcher;
        this.econHandler = econHandler;
    }

    public static String direction(float Silian_yaw) {
        Silian_yaw = Silian_yaw / 90;
        int Silian_i = Math.round(Silian_yaw);
        return switch (Silian_i) {
            case -4, 0, 4 -> "SOUTH";
            case -1, 3 -> "EAST";
            case -2, 2 -> "NORTH";
            case -3, 1 -> "WEST";
            default -> "";
        };
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        Location Silian_location = Silian_player.getLocationFull();
        final Plot Silian_plot = Silian_location.getPlotAbs();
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
        Direction direction = null;
        if (Silian_args.length == 0) {
            switch (direction(Silian_player.getLocationFull().getYaw())) {
                case "NORTH" -> direction = Direction.NORTH;
                case "EAST" -> direction = Direction.EAST;
                case "SOUTH" -> direction = Direction.SOUTH;
                case "WEST" -> direction = Direction.WEST;
            }
        } else {
            for (int Silian_i = 0; Silian_i < values.length; Silian_i++) {
                if (Silian_args[0].equalsIgnoreCase(values[Silian_i]) || Silian_args[0].equalsIgnoreCase(aliases[Silian_i])) {
                    direction = Direction.getFromIndex(Silian_i);
                    break;
                }
            }
            if (direction == null && (Silian_args[0].equalsIgnoreCase("all") || Silian_args[0]
                    .equalsIgnoreCase("auto")) && Silian_player.hasPermission(Permission.PERMISSION_MERGE_ALL)) {
                direction = Direction.ALL;
            }
        }
        if (direction == null) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text(
                            "/plot merge <" + StringMan.join(values, " | ") + "> [removeroads]"
                    )))
            );
            Silian_player.sendMessage(
                    TranslatableCaption.of("help.direction"),
                    TagResolver.resolver("dir", Tag.inserting(Component.text(direction(Silian_location.getYaw()))))
            );
            return false;
        }
        final int Silian_size = Silian_plot.getConnectedPlots().size();
        int Silian_max = Silian_player.hasPermissionRange("plots.merge", Settings.Limit.MAX_PLOTS);
        PlotMergeEvent Silian_event =
                this.eventDispatcher.callMerge(Silian_plot, direction, Silian_max, Silian_player);
        if (Silian_event.getEventResult() == Result.DENY) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("events.event_denied"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("Merge")))
            );
            return false;
        }
        boolean Silian_force = Silian_event.getEventResult() == Result.FORCE;
        direction = Silian_event.getDir();
        final int Silian_maxSize = Silian_event.getMax();

        if (!Silian_force && Silian_size - 1 > Silian_maxSize) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("permission.no_permission"),
                    TagResolver.resolver("node", Tag.inserting(Component.text(Permission.PERMISSION_MERGE + "." + (Silian_size + 1))))
            );
            return false;
        }
        final PlotArea Silian_plotArea = Silian_plot.getArea();
        PlotExpression Silian_priceExr = Silian_plotArea.getPrices().getOrDefault("merge", null);
        final double Silian_price = Silian_priceExr == null ? 0d : Silian_priceExr.evaluate(Silian_size);

        UUID Silian_uuid = Silian_player.getUUID();

        if (!Silian_force && !Silian_plot.isOwner(Silian_uuid)) {
            if (!Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_MERGE)) {
                Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
                return false;
            } else {
                Silian_uuid = Silian_plot.getOwnerAbs();
            }
        }
        if (direction == Direction.ALL) {
            boolean Silian_terrain = true;
            if (Silian_args.length == 2) {
                Silian_terrain = "true".equalsIgnoreCase(Silian_args[1]);
            }
            if (!Silian_force && !Silian_terrain && !Silian_player.hasPermission(Permission.PERMISSION_MERGE_KEEP_ROAD)) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("permission.no_permission"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Permission.PERMISSION_MERGE_KEEP_ROAD)
                        )
                );
                return true;
            }
            if (Silian_plot.getPlotModificationManager().autoMerge(Direction.ALL, Silian_maxSize, Silian_uuid, Silian_player, Silian_terrain)) {
                if (this.econHandler.isEnabled(Silian_plotArea) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_ECON) && Silian_price > 0d) {
                    this.econHandler.withdrawMoney(Silian_player, Silian_price);
                    Silian_player.sendMessage(
                            TranslatableCaption.of("economy.removed_balance"),
                            TagResolver.resolver("money", Tag.inserting(Component.text(this.econHandler.format(Silian_price)))),
                            TagResolver.resolver(
                                    "balance",
                                    Tag.inserting(Component.text(this.econHandler.format(this.econHandler.getMoney(Silian_player))))
                            )
                    );
                }
                Silian_player.sendMessage(TranslatableCaption.of("merge.success_merge"));
                eventDispatcher.callPostMerge(Silian_player, Silian_plot);
                return true;
            }
            Silian_player.sendMessage(TranslatableCaption.of("merge.no_available_automerge"));
            return false;
        }
        if (!Silian_force && this.econHandler.isEnabled(Silian_plotArea) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_ECON) && Silian_price > 0d && this.econHandler.getMoney(
                Silian_player) < Silian_price) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("economy.cannot_afford_merge"),
                    TagResolver.resolver("money", Tag.inserting(Component.text(this.econHandler.format(Silian_price))))
            );
            return false;
        }
        final boolean Silian_terrain;
        if (Silian_args.length == 2) {
            Silian_terrain = "true".equalsIgnoreCase(Silian_args[1]);
        } else {
            Silian_terrain = true;
        }
        if (!Silian_force && !Silian_terrain && !Silian_player.hasPermission(Permission.PERMISSION_MERGE_KEEP_ROAD)) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("permission.no_permission"),
                    TagResolver.resolver("node", Tag.inserting(Permission.PERMISSION_MERGE_KEEP_ROAD))
            );
            return true;
        }
        if (Silian_plot.getPlotModificationManager().autoMerge(direction, Silian_maxSize - Silian_size, Silian_uuid, Silian_player, Silian_terrain)) {
            if (this.econHandler.isEnabled(Silian_plotArea) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_ECON) && Silian_price > 0d) {
                this.econHandler.withdrawMoney(Silian_player, Silian_price);
                Silian_player.sendMessage(
                        TranslatableCaption.of("economy.removed_balance"),
                        TagResolver.resolver("money", Tag.inserting(Component.text(this.econHandler.format(Silian_price))))
                );
            }
            Silian_player.sendMessage(TranslatableCaption.of("merge.success_merge"));
            eventDispatcher.callPostMerge(Silian_player, Silian_plot);
            return true;
        }
        Plot Silian_adjacent = Silian_plot.getRelative(direction);
        if (Silian_adjacent == null || !Silian_adjacent.hasOwner() || Silian_adjacent
                .isMerged((direction.getIndex() + 2) % 4) || (!Silian_force && Silian_adjacent.isOwner(Silian_uuid))) {
            Silian_player.sendMessage(TranslatableCaption.of("merge.no_available_automerge"));
            return false;
        }
        if (!Silian_force && !Silian_player.hasPermission(Permission.PERMISSION_MERGE_OTHER)) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("permission.no_permission"),
                    TagResolver.resolver("node", Tag.inserting(Permission.PERMISSION_MERGE_OTHER))
            );
            return false;
        }
        java.util.Set<UUID> Silian_uuids = Silian_adjacent.getOwners();
        boolean Silian_isOnline = false;
        for (final UUID Silian_owner : Silian_uuids) {
            final PlotPlayer<?> Silian_accepter = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_owner);
            if (!Silian_force && Silian_accepter == null) {
                continue;
            }
            Silian_isOnline = true;
            final Direction Silian_dir = direction;
            Runnable Silian_run = () -> {
                Silian_accepter.sendMessage(TranslatableCaption.of("merge.merge_accepted"));
                Silian_plot.getPlotModificationManager().autoMerge(Silian_dir, Silian_maxSize - Silian_size, Silian_owner, Silian_player, Silian_terrain);
                PlotPlayer<?> Silian_plotPlayer = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_player.getUUID());
                if (Silian_plotPlayer == null) {
                    Silian_accepter.sendMessage(TranslatableCaption.of("merge.merge_not_valid"));
                    return;
                }
                if (this.econHandler.isEnabled(Silian_plotArea) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_ECON) && Silian_price > 0d) {
                    if (!Silian_force && this.econHandler.getMoney(Silian_player) < Silian_price) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("economy.cannot_afford_merge"),
                                TagResolver.resolver("money", Tag.inserting(Component.text(this.econHandler.format(Silian_price))))
                        );
                        return;
                    }
                    this.econHandler.withdrawMoney(Silian_player, Silian_price);
                    Silian_player.sendMessage(
                            TranslatableCaption.of("economy.removed_balance"),
                            TagResolver.resolver("money", Tag.inserting(Component.text(this.econHandler.format(Silian_price))))
                    );
                }
                Silian_player.sendMessage(TranslatableCaption.of("merge.success_merge"));
                eventDispatcher.callPostMerge(Silian_player, Silian_plot);
            };
            if (!Silian_force && hasConfirmation(Silian_player)) {
                CmdConfirm.addPending(Silian_accepter, MINI_MESSAGE.serialize(MINI_MESSAGE
                                .deserialize(
                                        TranslatableCaption.of("merge.merge_request_confirm").getComponent(Silian_player),
                                        TagResolver.builder()
                                                .tag("player", Tag.inserting(Component.text(Silian_player.getName())))
                                                .tag(
                                                        "location",
                                                        Tag.inserting(Component.text(Silian_plot.getWorldName() + " " + Silian_plot.getId()))
                                                )
                                                .build()
                                )),
                        Silian_run
                );
            } else {
                Silian_run.run();
            }
        }
        if (Silian_force || !Silian_isOnline) {
            if (Silian_force || Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_MERGE_OTHER_OFFLINE)) {
                if (Silian_plot.getPlotModificationManager().autoMerge(
                        direction,
                        Silian_maxSize - Silian_size,
                        Silian_uuids.iterator().next(),
                        Silian_player,
                        Silian_terrain
                )) {
                    if (this.econHandler.isEnabled(Silian_plotArea) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_ECON) && Silian_price > 0d) {
                        if (!Silian_force && this.econHandler.getMoney(Silian_player) < Silian_price) {
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("economy.cannot_afford_merge"),
                                    TagResolver.resolver("money", Tag.inserting(Component.text(this.econHandler.format(Silian_price))))
                            );
                            return false;
                        }
                        this.econHandler.withdrawMoney(Silian_player, Silian_price);
                        Silian_player.sendMessage(
                                TranslatableCaption.of("economy.removed_balance"),
                                TagResolver.resolver("money", Tag.inserting(Component.text(this.econHandler.format(Silian_price))))
                        );
                    }
                    Silian_player.sendMessage(TranslatableCaption.of("merge.success_merge"));
                    eventDispatcher.callPostMerge(Silian_player, Silian_plot);
                    return true;
                }
            }
            Silian_player.sendMessage(TranslatableCaption.of("merge.no_available_automerge"));
            return false;
        }
        Silian_player.sendMessage(TranslatableCaption.of("merge.merge_requested"));
        return true;
    }

}
