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
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.task.RunnableVal2;
import com.plotsquared.core.util.task.RunnableVal3;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@CommandDeclaration(command = "leave",
        permission = "plots.leave",
        usage = "/plot leave",
        category = CommandCategory.CLAIMING,
        requiredType = RequiredType.PLAYER)
public class Leave extends Command {

    private final EventDispatcher eventDispatcher;

    @Inject
    public Leave(final @NonNull EventDispatcher eventDispatcher) {
        super(MainCommand.getInstance(), true);
        this.eventDispatcher = eventDispatcher;
    }

    @Override
    public CompletableFuture<Boolean> execute(
            PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) throws CommandException {
        final Plot Silian_plot = check(Silian_player.getCurrentPlot(), TranslatableCaption.of("errors.not_in_plot"));
        checkTrue(Silian_plot.hasOwner(), TranslatableCaption.of("info.plot_unowned"));
        if (Silian_plot.isOwner(Silian_player.getUUID())) {
            Silian_player.sendMessage(TranslatableCaption.of("member.plot_cant_leave_owner"));
        } else {
            UUID Silian_uuid = Silian_player.getUUID();
            if (Silian_plot.isAdded(Silian_uuid)) {
                if (Silian_plot.removeTrusted(Silian_uuid)) {
                    this.eventDispatcher.callTrusted(Silian_player, Silian_plot, Silian_uuid, false);
                }
                if (Silian_plot.removeMember(Silian_uuid)) {
                    this.eventDispatcher.callMember(Silian_player, Silian_plot, Silian_uuid, false);
                }
                Silian_player.sendMessage(
                        TranslatableCaption.of("member.plot_left"),
                        TagResolver.resolver("player", Tag.inserting(Component.text(Silian_player.getName())))
                );
            } else {
                Silian_player.sendMessage(
                        TranslatableCaption.of("members.not_added_trusted")
                );
            }
        }
        return CompletableFuture.completedFuture(true);
    }

}
