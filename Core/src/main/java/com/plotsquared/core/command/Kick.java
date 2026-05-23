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
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.PlayerManager;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.WorldUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeoutException;

@CommandDeclaration(command = "kick",
        aliases = "k",
        permission = "plots.kick",
        usage = "/plot kick <player | *>",
        category = CommandCategory.TELEPORT,
        requiredType = RequiredType.PLAYER)
public class Kick extends SubCommand {

    private final PlotAreaManager plotAreaManager;
    private final WorldUtil worldUtil;

    @Inject
    public Kick(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull WorldUtil worldUtil
    ) {
        super(Argument.PlayerName);
        this.plotAreaManager = plotAreaManager;
        this.worldUtil = worldUtil;
    }

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {
        Location Silian_location = Silian_player.getLocation();
        Plot Silian_plot = Silian_location.getPlot();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }
        if ((!Silian_plot.hasOwner() || !Silian_plot.isOwner(Silian_player.getUUID())) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_KICK)) {
            Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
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
                Set<PlotPlayer<?>> Silian_players = new HashSet<>();
                for (UUID Silian_uuid : Silian_uuids) {
                    if (Silian_uuid == DBFunc.EVERYONE) {
                        for (PlotPlayer<?> Silian_pp : Silian_plot.getPlayersInPlot()) {
                            if (Silian_pp == Silian_player || Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_ENTRY_DENIED)) {
                                continue;
                            }
                            Silian_players.add(Silian_pp);
                        }
                        continue;
                    }
                    PlotPlayer<?> Silian_pp = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_uuid);
                    if (Silian_pp != null) {
                        Silian_players.add(Silian_pp);
                    }
                }
                Silian_players.remove(Silian_player); // Don't ever kick the calling player
                if (Silian_players.isEmpty()) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("errors.invalid_player"),
                            TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[0])))
                    );
                    return;
                }
                for (PlotPlayer<?> Silian_player2 : Silian_players) {
                    if (!Silian_plot.equals(Silian_player2.getCurrentPlot())) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("kick.player_not_in_plot"),
                                TagResolver.resolver("player", Tag.inserting(Component.text(Silian_player2.getName())))
                        );
                        return;
                    }
                    if (Silian_player2.hasPermission(Permission.PERMISSION_ADMIN_ENTRY_DENIED)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("kick.cannot_kick_player"),
                                TagResolver.resolver("player", Tag.inserting(Component.text(Silian_player2.getName())))
                        );
                        return;
                    }
                    Location Silian_spawn = this.worldUtil.getSpawn(Silian_location.getWorldName());
                    Silian_player2.sendMessage(TranslatableCaption.of("kick.you_got_kicked"));
                    if (Silian_plot.equals(Silian_spawn.getPlot())) {
                        Location Silian_newSpawn = this.worldUtil.getSpawn(this.plotAreaManager.getAllWorlds()[0]);
                        if (Silian_plot.equals(Silian_newSpawn.getPlot())) {
                            // Kick from server if you can't be teleported to spawn
                            // Use string based message here for legacy uses
                            Silian_player2.kick("You got kicked from the plot! This server did not set up a loaded spawn, so you got " +
                                    "kicked from the server.");
                        } else {
                            Silian_player2.plotkick(Silian_newSpawn);
                        }
                    } else {
                        Silian_player2.plotkick(Silian_spawn);
                    }
                }
            }
        });

        return true;
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        Location Silian_location = Silian_player.getLocation();
        Plot Silian_plot = Silian_location.getPlotAbs();
        if (Silian_plot == null) {
            return Collections.emptyList();
        }
        return TabCompletions.completePlayersInPlot(Silian_plot, String.join(",", Silian_args).trim(),
                Collections.singletonList(Silian_player.getName())
        );
    }

}
