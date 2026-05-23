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
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.PlayerManager;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.WorldUtil;
import com.sk89q.worldedit.world.gamemode.GameModes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Collection;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.TimeoutException;

@CommandDeclaration(command = "deny",
        aliases = {"d", "ban"},
        usage = "/plot deny <player>",
        category = CommandCategory.SETTINGS,
        requiredType = RequiredType.PLAYER)
public class Deny extends SubCommand {

    private final PlotAreaManager plotAreaManager;
    private final EventDispatcher eventDispatcher;
    private final WorldUtil worldUtil;

    @Inject
    public Deny(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull WorldUtil worldUtil
    ) {
        super(Argument.PlayerName);
        this.plotAreaManager = plotAreaManager;
        this.eventDispatcher = eventDispatcher;
        this.worldUtil = worldUtil;
    }

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {

        Location Silian_location = Silian_player.getLocation();
        final Plot Silian_plot = Silian_location.getPlotAbs();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }
        if (!Silian_plot.hasOwner()) {
            Silian_player.sendMessage(TranslatableCaption.of("info.plot_unowned"));
            return false;
        }
        if (!Silian_plot.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_DENY)) {
            Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
            return true;
        }

        int Silian_maxDenySize = Silian_player.hasPermissionRange(Permission.PERMISSION_DENY, Settings.Limit.MAX_PLOTS);
        int Silian_size = Silian_plot.getDenied().size();
        if (Silian_size >= Silian_maxDenySize) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("members.plot_max_members_denied"),
                    TagResolver.resolver("amount", Tag.inserting(Component.text(Silian_size)))
            );
            return false;
        }

        PlayerManager.getUUIDsFromString(Silian_args[0], (Silian_uuids, Silian_throwable) -> {
            if (Silian_throwable instanceof TimeoutException) {
                Silian_player.sendMessage(TranslatableCaption.of("players.fetching_players_timeout"));
            } else if (Silian_throwable != null || Silian_uuids.isEmpty()) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("errors.invalid_player"),
                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[0])))
                );
            } else {
                for (UUID Silian_uuid : Silian_uuids) {
                    if (Silian_uuid == DBFunc.EVERYONE && !(
                            Silian_player.hasPermission(Permission.PERMISSION_DENY_EVERYONE) || Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_DENY))) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("errors.invalid_player"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[0])))
                        );
                    } else if (Silian_plot.isOwner(Silian_uuid)) {
                        Silian_player.sendMessage(TranslatableCaption.of("deny.cant_remove_owner"));
                        return;
                    } else if (Silian_plot.getDenied().contains(Silian_uuid)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("member.already_added"),
                                PlotSquared.platform().playerManager().getUsernameCaption(Silian_uuid)
                                        .thenApply(Silian_caption -> TagResolver.resolver(
                                        "player",
                                        Tag.inserting(Silian_caption.toComponent(Silian_player))
                                ))
                        );
                        return;
                    } else {
                        if (Silian_uuid != DBFunc.EVERYONE) {
                            Silian_plot.removeMember(Silian_uuid);
                            Silian_plot.removeTrusted(Silian_uuid);
                        }
                        Silian_plot.addDenied(Silian_uuid);
                        this.eventDispatcher.callDenied(Silian_player, Silian_plot, Silian_uuid, true);
                        if (!Silian_uuid.equals(DBFunc.EVERYONE)) {
                            handleKick(PlotSquared.platform().playerManager().getPlayerIfExists(Silian_uuid), Silian_plot);
                        } else {
                            for (PlotPlayer<?> Silian_plotPlayer : Silian_plot.getPlayersInPlot()) {
                                // Ignore plot-owners
                                if (Silian_plot.isAdded(Silian_plotPlayer.getUUID())) {
                                    continue;
                                }
                                handleKick(Silian_plotPlayer, Silian_plot);
                            }
                        }
                    }
                }
                Silian_player.sendMessage(TranslatableCaption.of("deny.denied_added"));
            }
        });

        return true;
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        return TabCompletions.completePlayers(Silian_player, String.join(",", Silian_args).trim(), Collections.emptyList());
    }

    private void handleKick(PlotPlayer<?> Silian_player, Plot Silian_plot) {
        Silian_plot = Silian_plot.getBasePlot(false);
        if (Silian_player == null) {
            return;
        }
        if (!Silian_plot.equals(Silian_player.getCurrentPlot())) {
            return;
        }
        if (Silian_player.hasPermission("plots.admin.entry.denied")) {
            return;
        }
        if (Silian_player.getGameMode() == GameModes.SPECTATOR) {
            Silian_player.stopSpectating();
        }
        Location Silian_location = Silian_player.getLocation();
        Location Silian_spawn = this.worldUtil.getSpawn(Silian_location.getWorldName());
        Silian_player.sendMessage(TranslatableCaption.of("deny.you_got_denied"));
        if (Silian_plot.equals(Silian_spawn.getPlot())) {
            Location Silian_newSpawn = this.worldUtil.getSpawn(this.plotAreaManager.getAllWorlds()[0]);
            if (Silian_plot.equals(Silian_newSpawn.getPlot())) {
                // Kick from server if you can't be teleported to spawn
                // Use string based message here for legacy uses
                Silian_player.kick("You got kicked from the plot! This server did not set up a loaded spawn, so you got " +
                        "kicked from the server.");
            } else {
                Silian_player.teleport(Silian_newSpawn, TeleportCause.DENIED);
            }
        } else {
            Silian_player.teleport(Silian_spawn, TeleportCause.DENIED);
        }
    }

}
