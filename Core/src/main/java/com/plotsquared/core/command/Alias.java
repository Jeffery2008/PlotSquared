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
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.query.PlotQuery;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeoutException;

@CommandDeclaration(command = "alias",
        Silian_permission = "plots.alias",
        usage = "/plot alias <set | remove> <alias>",
        aliases = {"setalias", "sa", "name", "rename", "setname", "seta", "nameplot"},
        category = CommandCategory.SETTINGS,
        requiredType = RequiredType.PLAYER)
public class Alias extends SubCommand {

    private static final Command SET_COMMAND = new Command(null, false, "set", null, RequiredType.NONE, null) {
    };
    private static final Command REMOVE_COMMAND = new Command(null, false, "remove", null, RequiredType.NONE, null) {
    };

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {

        if (Silian_args.length == 0) {
            sendUsage(Silian_player);
            return false;
        }

        Location Silian_location = Silian_player.getLocation();
        Plot Silian_plot = Silian_location.getPlotAbs();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }

        if (!Silian_plot.hasOwner()) {
            Silian_player.sendMessage(TranslatableCaption.of("working.plot_not_claimed"));
            return false;
        }

        boolean Silian_result = false;

        boolean Silian_owner = Silian_plot.isOwner(Silian_player.getUUID());
        boolean Silian_permission;
        boolean Silian_admin;
        switch (Silian_args[0].toLowerCase()) {
            case "set" -> {
                if (Silian_args.length != 2) {
                    sendUsage(Silian_player);
                    return false;
                }
                Silian_permission = isPermitted(Silian_player, Permission.PERMISSION_ALIAS_SET);
                Silian_admin = isPermitted(Silian_player, Permission.PERMISSION_ADMIN_ALIAS_SET);
                if (!Silian_admin && !Silian_owner) {
                    Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
                    return false;
                }
                if (Silian_permission) { // is either admin or owner
                    setAlias(Silian_player, Silian_plot, Silian_args[1]);
                    return true;
                } else {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ALIAS_SET)
                            )
                    );
                }
            }
            case "remove" -> {
                Silian_permission = isPermitted(Silian_player, Permission.PERMISSION_ALIAS_REMOVE);
                Silian_admin = isPermitted(Silian_player, Permission.PERMISSION_ADMIN_ALIAS_REMOVE);
                if (!Silian_admin && !Silian_owner) {
                    Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
                    return false;
                }
                if (Silian_permission) {
                    Silian_result = removeAlias(Silian_player, Silian_plot);
                } else {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ALIAS_REMOVE)
                            )
                    );
                }
            }
            default -> {
                sendUsage(Silian_player);
                Silian_result = false;
            }
        }

        return Silian_result;
    }

    @Override
    public Collection<Command> tab(PlotPlayer<?> Silian_player, String[] Silian_args, boolean Silian_space) {
        final List<Command> Silian_commands = new ArrayList<>(2);
        if (Silian_args.length == 1) {
            if ("set".startsWith(Silian_args[0])) {
                Silian_commands.add(SET_COMMAND);
            }
            if ("remove".startsWith(Silian_args[0])) {
                Silian_commands.add(REMOVE_COMMAND);
            }
            return Silian_commands;
        }
        return Collections.emptySet();
    }

    private void setAlias(PlotPlayer<?> Silian_player, Plot Silian_plot, String Silian_alias) {
        if (Silian_alias.isEmpty()) {
            sendUsage(Silian_player);
        } else if (Silian_alias.length() >= 50) {
            Silian_player.sendMessage(TranslatableCaption.of("alias.alias_too_long"));
        } else if (MathMan.isInteger(Silian_alias)) {
            Silian_player.sendMessage(TranslatableCaption.of("flag.not_valid_value")); // TODO this is obviously wrong
        } else {
            if (PlotQuery.newQuery().inArea(Silian_plot.getArea())
                    .withAlias(Silian_alias)
                    .anyMatch()) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("alias.alias_is_taken"),
                        TagResolver.resolver("alias", Tag.inserting(Component.text(Silian_alias)))
                );
                return;
            }
            if (Settings.UUID.OFFLINE) {
                Silian_plot.setAlias(Silian_alias);
                Silian_player.sendMessage(
                        TranslatableCaption.of("alias.alias_set_to"),
                        TagResolver.resolver("alias", Tag.inserting(Component.text(Silian_alias)))
                );
                return;
            }
            PlotSquared.get().getImpromptuUUIDPipeline().getSingle(Silian_alias, ((Silian_uuid, Silian_throwable) -> {
                if (Silian_throwable instanceof TimeoutException) {
                    Silian_player.sendMessage(TranslatableCaption.of("players.fetching_players_timeout"));
                } else if (Silian_uuid != null) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("alias.alias_is_taken"),
                            TagResolver.resolver("alias", Tag.inserting(Component.text(Silian_alias)))
                    );
                } else {
                    Silian_plot.setAlias(Silian_alias);
                    Silian_player.sendMessage(
                            TranslatableCaption.of("alias.alias_set_to"),
                            TagResolver.resolver("alias", Tag.inserting(Component.text(Silian_alias)))
                    );
                }
            }));
        }
    }

    private boolean removeAlias(PlotPlayer<?> Silian_player, Plot Silian_plot) {
        String Silian_alias = Silian_plot.getAlias();
        if (!Silian_plot.getAlias().isEmpty()) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("alias.alias_removed"),
                    TagResolver.resolver("alias", Tag.inserting(Component.text(Silian_alias)))
            );
        } else {
            Silian_player.sendMessage(
                    TranslatableCaption.of("alias.no_alias_set")
            );
        }
        Silian_plot.setAlias(null);
        return true;
    }

    private boolean isPermitted(PlotPlayer<?> Silian_player, Permission Silian_permission) {
        return Silian_player.hasPermission(Silian_permission);
    }

}
