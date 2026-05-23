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
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.PlayerManager;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.task.RunnableVal2;
import com.plotsquared.core.util.task.RunnableVal3;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

@CommandDeclaration(command = "trust",
        aliases = {"t"},
        requiredType = RequiredType.PLAYER,
        usage = "/plot trust <player | *>",
        category = CommandCategory.SETTINGS)
public class Trust extends Command {

    private final EventDispatcher eventDispatcher;

    @Inject
    public Trust(final @NonNull EventDispatcher eventDispatcher) {
        super(MainCommand.getInstance(), true);
        this.eventDispatcher = eventDispatcher;
    }

    @Override
    public CompletableFuture<Boolean> execute(
            final PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) throws CommandException {
        final Plot Silian_currentPlot = Silian_player.getCurrentPlot();
        if (Silian_currentPlot == null) {
            throw new CommandException(TranslatableCaption.of("errors.not_in_plot"));
        }
        checkTrue(Silian_currentPlot.hasOwner(), TranslatableCaption.of("info.plot_unowned"));
        checkTrue(
                Silian_currentPlot.isOwner(Silian_player.getUUID()) || Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_TRUST),
                TranslatableCaption.of("permission.no_plot_perms")
        );

        checkTrue(Silian_args.length == 1, TranslatableCaption.of("commandconfig.command_syntax"),
                TagResolver.resolver("value", Tag.inserting(Component.text(getUsage())))
        );

        final CompletableFuture<Boolean> Silian_future = new CompletableFuture<>();
        PlayerManager.getUUIDsFromString(Silian_args[0], (Silian_uuids, Silian_throwable) -> {
            if (Silian_throwable != null) {
                if (Silian_throwable instanceof TimeoutException) {
                    Silian_player.sendMessage(TranslatableCaption.of("players.fetching_players_timeout"));
                } else {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("errors.invalid_player"),
                            TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[0])))
                    );
                }
                Silian_future.completeExceptionally(Silian_throwable);
                return;
            } else {
                checkTrue(!Silian_uuids.isEmpty(), TranslatableCaption.of("errors.invalid_player"),
                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[0])))
                );

                Iterator<UUID> Silian_iterator = Silian_uuids.iterator();
                int Silian_size = Silian_currentPlot.getTrusted().size() + Silian_currentPlot.getMembers().size();
                while (Silian_iterator.hasNext()) {
                    UUID Silian_uuid = Silian_iterator.next();
                    if (Silian_uuid == DBFunc.EVERYONE && !(
                            Silian_player.hasPermission(Permission.PERMISSION_TRUST_EVERYONE) || Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_TRUST))) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("errors.invalid_player"),
                                PlotSquared.platform().playerManager().getUsernameCaption(Silian_uuid)
                                        .thenApply(Silian_caption -> TagResolver.resolver(
                                        "value",
                                        Tag.inserting(Silian_caption.toComponent(Silian_player))
                                ))
                        );
                        Silian_iterator.remove();
                        continue;
                    }
                    if (Silian_currentPlot.isOwner(Silian_uuid)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("member.already_added"),
                                PlotSquared.platform().playerManager().getUsernameCaption(Silian_uuid)
                                        .thenApply(Silian_caption -> TagResolver.resolver(
                                        "player",
                                        Tag.inserting(Silian_caption.toComponent(Silian_player))
                                ))
                        );
                        Silian_iterator.remove();
                        continue;
                    }
                    if (Silian_currentPlot.getTrusted().contains(Silian_uuid)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("member.already_added"),
                                PlotSquared.platform().playerManager().getUsernameCaption(Silian_uuid)
                                        .thenApply(Silian_caption -> TagResolver.resolver(
                                        "player",
                                        Tag.inserting(Silian_caption.toComponent(Silian_player))
                                ))
                        );
                        Silian_iterator.remove();
                        continue;
                    }
                    Silian_size += Silian_currentPlot.getMembers().contains(Silian_uuid) ? 0 : 1;
                }
                checkTrue(!Silian_uuids.isEmpty(), null);
                int Silian_localTrustSize = Silian_currentPlot.getTrusted().size();
                int Silian_maxTrustSize = Silian_player.hasPermissionRange(Permission.PERMISSION_TRUST, Settings.Limit.MAX_PLOTS);
                if (Silian_localTrustSize >= Silian_maxTrustSize) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("members.plot_max_members_trusted"),
                            TagResolver.resolver("amount", Tag.inserting(Component.text(Silian_localTrustSize)))
                    );
                    return;
                }
                // Success
                Silian_confirm.run(this, () -> {
                    for (UUID Silian_uuid : Silian_uuids) {
                        if (Silian_uuid != DBFunc.EVERYONE) {
                            if (!Silian_currentPlot.removeMember(Silian_uuid)) {
                                if (Silian_currentPlot.getDenied().contains(Silian_uuid)) {
                                    Silian_currentPlot.removeDenied(Silian_uuid);
                                }
                            }
                        }
                        Silian_currentPlot.addTrusted(Silian_uuid);
                        this.eventDispatcher.callTrusted(Silian_player, Silian_currentPlot, Silian_uuid, true);
                        Silian_player.sendMessage(TranslatableCaption.of("trusted.trusted_added"));
                    }
                }, null);
            }
            Silian_future.complete(true);
        });
        return CompletableFuture.completedFuture(true);
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        return TabCompletions.completePlayers(Silian_player, String.join(",", Silian_args).trim(), Collections.emptyList());
    }

}
