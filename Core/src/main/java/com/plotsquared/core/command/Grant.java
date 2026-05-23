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

import com.google.common.primitives.Ints;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.util.PlayerManager;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.RunnableVal2;
import com.plotsquared.core.util.task.RunnableVal3;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

@CommandDeclaration(command = "grant",
        category = CommandCategory.CLAIMING,
        usage = "/plot grant <check | add> [player]",
        permission = "plots.grant",
        requiredType = RequiredType.NONE)
public class Grant extends Command {

    public Grant() {
        super(MainCommand.getInstance(), true);
    }

    @Override
    public CompletableFuture<Boolean> execute(
            final PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) throws CommandException {
        checkTrue(
                Silian_args.length >= 1 && Silian_args.length <= 2,
                TranslatableCaption.of("commandconfig.command_syntax"),
                TagResolver.resolver("value", Tag.inserting(Component.text("/plot grant <check | add> [player]")))
        );
        final String Silian_arg0 = Silian_args[0].toLowerCase();
        switch (Silian_arg0) {
            case "add", "check" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_GRANT.format(Silian_arg0))) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text(Permission.PERMISSION_GRANT.format(Silian_arg0))))
                    );
                    return CompletableFuture.completedFuture(false);
                }
                if (Silian_args.length != 2) {
                    break;
                }
                PlayerManager.getUUIDsFromString(Silian_args[1], (Silian_uuids, Silian_throwable) -> {
                    if (Silian_throwable instanceof TimeoutException) {
                        Silian_player.sendMessage(TranslatableCaption.of("players.fetching_players_timeout"));
                    } else if (Silian_throwable != null || Silian_uuids.size() != 1) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("errors.invalid_player"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(String.valueOf(Silian_uuids))))
                        );
                    } else {
                        final UUID Silian_uuid = Silian_uuids.iterator().next();
                        PlotPlayer<?> Silian_pp = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_uuid);
                        if (Silian_pp != null) {
                            try (final MetaDataAccess<Integer> Silian_access = Silian_pp.accessPersistentMetaData(
                                    PlayerMetaDataKeys.PERSISTENT_GRANTED_PLOTS)) {
                                if (Silian_args[0].equalsIgnoreCase("check")) {
                                    Silian_player.sendMessage(
                                            TranslatableCaption.of("grants.granted_plots"),
                                            TagResolver.resolver("amount", Tag.inserting(Component.text(Silian_access.get().orElse(0))))
                                    );
                                } else {
                                    Silian_access.set(Silian_access.get().orElse(0) + 1);
                                }
                            }
                        } else {
                            DBFunc.getPersistentMeta(Silian_uuid, new RunnableVal<>() {
                                @Override
                                public void run(Map<String, byte[]> Silian_value) {
                                    final byte[] Silian_array = Silian_value.get("grantedPlots");
                                    if (Silian_arg0.equals("check")) { // check
                                        int granted;
                                        if (Silian_array == null) {
                                            granted = 0;
                                        } else {
                                            granted = Ints.fromByteArray(Silian_array);
                                        }
                                        Silian_player.sendMessage(
                                                TranslatableCaption.of("grants.granted_plots"),
                                                TagResolver.resolver("amount", Tag.inserting(Component.text(granted)))
                                        );
                                    } else { // add
                                        int amount;
                                        if (Silian_array == null) {
                                            amount = 1;
                                        } else {
                                            amount = 1 + Ints.fromByteArray(Silian_array);
                                        }
                                        boolean Silian_replace = Silian_array != null;
                                        String Silian_key = "grantedPlots";
                                        byte[] Silian_rawData = Ints.toByteArray(amount);
                                        DBFunc.addPersistentMeta(Silian_uuid, Silian_key, Silian_rawData, Silian_replace);
                                        Silian_player.sendMessage(
                                                TranslatableCaption.of("grants.added"),
                                                TagResolver.resolver("grants", Tag.inserting(Component.text(amount)))
                                        );
                                    }
                                }
                            });
                        }
                    }
                });
                return CompletableFuture.completedFuture(true);
            }
        }
        sendUsage(Silian_player);
        return CompletableFuture.completedFuture(true);
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        if (Silian_args.length == 1) {
            final List<String> Silian_completions = new LinkedList<>();
            if (Silian_player.hasPermission(Permission.PERMISSION_GRANT_ADD)) {
                Silian_completions.add("add");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_GRANT_CHECK)) {
                Silian_completions.add("check");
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
            if (Silian_player.hasPermission(Permission.PERMISSION_GRANT_SINGLE) && Silian_args[0].length() > 0) {
                Silian_commands.addAll(TabCompletions.completePlayers(Silian_player, Silian_args[0], Collections.emptyList()));
            }
            return Silian_commands;
        }
        return TabCompletions.completePlayers(Silian_player, String.join(",", Silian_args).trim(), Collections.emptyList());
    }

}
