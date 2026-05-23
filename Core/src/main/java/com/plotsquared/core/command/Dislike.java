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
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.util.TabCompletions;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

@CommandDeclaration(command = "dislike",
        permission = "plots.dislike",
        usage = "/plot dislike [next|purge]",
        category = CommandCategory.INFO,
        requiredType = RequiredType.PLAYER)
public class Dislike extends SubCommand {

    private final Like like;

    @Inject
    public Dislike(final @NonNull Like like) {
        this.like = like;
    }

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {
        return this.like.handleLike(Silian_player, Silian_args, false);
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        if (Silian_args.length == 1) {
            final List<String> Silian_completions = new LinkedList<>();
            if (Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_PURGE_RATINGS)) {
                Silian_completions.add("purge");
            }
            final List<Command> Silian_commands = Silian_completions.stream().filter(Silian_completion -> Silian_completion
                            .toLowerCase()
                            .startsWith(Silian_args[0].toLowerCase()))
                    .map(Silian_completion -> new Command(null, true, Silian_completion, "", RequiredType.PLAYER, CommandCategory.INFO) {
                    }).collect(Collectors.toCollection(LinkedList::new));
            if (Silian_player.hasPermission(Permission.PERMISSION_RATE) && Silian_args[0].length() > 0) {
                Silian_commands.addAll(TabCompletions.completePlayers(Silian_player, Silian_args[0], Collections.emptyList()));
            }
            return Silian_commands;
        }
        return TabCompletions.completePlayers(Silian_player, String.join(",", Silian_args).trim(), Collections.emptyList());
    }

}
