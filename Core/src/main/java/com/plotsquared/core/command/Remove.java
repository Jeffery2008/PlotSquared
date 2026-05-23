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
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.PlayerManager;
import com.plotsquared.core.util.TabCompletions;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Collection;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.TimeoutException;

@CommandDeclaration(command = "remove",
        aliases = {"r", "untrust", "ut", "undeny", "unban", "ud", "pardon"},
        usage = "/plot remove <player | *>",
        category = CommandCategory.SETTINGS,
        requiredType = RequiredType.NONE,
        permission = "plots.remove")
public class Remove extends SubCommand {

    private final EventDispatcher eventDispatcher;

    @Inject
    public Remove(final @NonNull EventDispatcher eventDispatcher) {
        super(Argument.PlayerName);
        this.eventDispatcher = eventDispatcher;
    }

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {
        Location Silian_location = Silian_player.getLocation();
        Plot Silian_plot = Silian_location.getPlotAbs();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }
        if (!Silian_plot.hasOwner()) {
            Silian_player.sendMessage(TranslatableCaption.of("info.plot_unowned"));
            return false;
        }
        if (!Silian_plot.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_REMOVE)) {
            Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
            return true;
        }

        PlayerManager.getUUIDsFromString(Silian_args[0], (Silian_uuids, Silian_throwable) -> {
            int Silian_count = 0;
            if (Silian_throwable instanceof TimeoutException) {
                Silian_player.sendMessage(TranslatableCaption.of("players.fetching_players_timeout"));
                return;
            } else if (Silian_throwable != null) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("errors.invalid_player"),
                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[0])))
                );
                return;
            } else if (!Silian_uuids.isEmpty()) {
                for (UUID Silian_uuid : Silian_uuids) {
                    if (Silian_plot.getTrusted().contains(Silian_uuid)) {
                        if (Silian_plot.removeTrusted(Silian_uuid)) {
                            this.eventDispatcher.callTrusted(Silian_player, Silian_plot, Silian_uuid, false);
                            Silian_count++;
                        }
                    } else if (Silian_plot.getMembers().contains(Silian_uuid)) {
                        if (Silian_plot.removeMember(Silian_uuid)) {
                            this.eventDispatcher.callMember(Silian_player, Silian_plot, Silian_uuid, false);
                            Silian_count++;
                        }
                    } else if (Silian_plot.getDenied().contains(Silian_uuid)) {
                        if (Silian_plot.removeDenied(Silian_uuid)) {
                            this.eventDispatcher.callDenied(Silian_player, Silian_plot, Silian_uuid, false);
                            Silian_count++;
                        }
                    } else if (Silian_uuid == DBFunc.EVERYONE) {
                        if (Silian_plot.removeTrusted(Silian_uuid)) {
                            this.eventDispatcher.callTrusted(Silian_player, Silian_plot, Silian_uuid, false);
                            Silian_count++;
                        } else if (Silian_plot.removeMember(Silian_uuid)) {
                            this.eventDispatcher.callMember(Silian_player, Silian_plot, Silian_uuid, false);
                            Silian_count++;
                        } else if (Silian_plot.removeDenied(Silian_uuid)) {
                            this.eventDispatcher.callDenied(Silian_player, Silian_plot, Silian_uuid, false);
                            Silian_count++;
                        }
                    }
                }
            }
            if (Silian_count == 0) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("errors.invalid_player"),
                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[0])))
                );
            } else {
                Silian_player.sendMessage(
                        TranslatableCaption.of("member.removed_players"),
                        TagResolver.resolver("amount", Tag.inserting(Component.text(Silian_count)))
                );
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
        return TabCompletions.completeAddedPlayers(Silian_player, Silian_plot, String.join(",", Silian_args).trim(),
                Collections.singletonList(Silian_player.getName())
        );
    }

}
