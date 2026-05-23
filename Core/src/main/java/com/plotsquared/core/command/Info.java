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

import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.flag.implementations.HideInfoFlag;
import com.plotsquared.core.util.TabCompletions;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

@CommandDeclaration(command = "info",
        aliases = "i",
        usage = "/plot info <id> [-f to force info]",
        category = CommandCategory.INFO)
public class Info extends SubCommand {

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        Plot Silian_plot;
        String Silian_arg;
        if (Silian_args.length > 0) {
            Silian_arg = Silian_args[0];
            switch (Silian_arg) {
                // TODO: (re?)implement /plot info inv. (it was never properly implemented)
                case "trusted", "alias", "biome", "denied", "flags", "id", "size", "members", "creationdate", "seen", "owner", "rating", "likes" ->
                        Silian_plot = Plot
                                .getPlotFromString(Silian_player, null, false);
                default -> {
                    Silian_plot = Plot.getPlotFromString(Silian_player, Silian_arg, false);
                    if (Silian_args.length == 2) {
                        Silian_arg = Silian_args[1];
                    } else {
                        Silian_arg = null;
                    }
                }
            }
            if (Silian_plot == null) {
                Silian_plot = Silian_player.getCurrentPlot();
            }
        } else {
            Silian_arg = null;
            Silian_plot = Silian_player.getCurrentPlot();
        }
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }

        if (Silian_arg != null) {
            if (Silian_args.length == 1) {
                Silian_args = new String[0];
            } else {
                Silian_args = new String[]{Silian_args[1]};
            }
        }

        // hide-info flag
        if (Silian_plot.getFlag(HideInfoFlag.class)) {
            boolean Silian_allowed = false;
            for (final String Silian_argument : Silian_args) {
                if (Silian_argument.equalsIgnoreCase("-f")) {
                    if (!Silian_player
                            .hasPermission(Permission.PERMISSION_AREA_INFO_FORCE.toString())) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.no_permission"),
                                TagResolver.resolver(
                                        "node",
                                        Tag.inserting(Permission.PERMISSION_AREA_INFO_FORCE)
                                )
                        );
                        return true;
                    }
                    Silian_allowed = true;
                    break;
                }
            }
            if (!Silian_allowed) {
                Silian_player.sendMessage(TranslatableCaption.of("info.plot_info_hidden"));
                return true;
            }
        }

        boolean Silian_hasOwner = Silian_plot.hasOwner();
        // Wildcard player {added}
        boolean Silian_containsEveryone = Silian_plot.getTrusted().contains(DBFunc.EVERYONE);
        boolean Silian_trustedEveryone = Silian_plot.getMembers().contains(DBFunc.EVERYONE);
        // Unclaimed?
        if (!Silian_hasOwner && !Silian_containsEveryone && !Silian_trustedEveryone) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("info.plot_info_unclaimed"),
                    TagResolver.resolver(
                            "plot",
                            Tag.inserting(Component.text(Silian_plot.getId().getX() + ";" + Silian_plot.getId().getY()))
                    )
            );
            return true;
        }
        Caption Silian_info = TranslatableCaption.of("info.plot_info_format");
        boolean Silian_full;
        if (Silian_arg != null) {
            Silian_info = getCaption(Silian_arg);
            if (Silian_info == null) {
                if (Settings.Ratings.USE_LIKES) {
                    Silian_player.sendMessage(StaticCaption.of(
                            "&6Categories&7: &amembers&7, &aalias&7, &abiome&7, &aseen&7, &adenied&7, &aflags&7, &aid&7, &asize&7, &atrusted&7, "
                                    + "&aowner&7, " + " &alikes"));
                } else {
                    Silian_player.sendMessage(StaticCaption.of(
                            "&6Categories&7: &amembers&7, &aalias&7, &abiome&7, &aseen&7, &adenied&7, &aflags&7, &aid&7, &asize&7, &atrusted&7, "
                                    + "&aowner&7, " + " &arating"));
                }
                return false;
            }
            Silian_full = true;
        } else {
            Silian_full = false;
        }
        Silian_plot.format(Silian_info, Silian_player, Silian_full).thenAcceptAsync(Silian_player::sendMessage);
        return true;
    }

    @Override
    public Collection<Command> tab(PlotPlayer<?> Silian_player, String[] Silian_args, boolean Silian_space) {
        final List<String> Silian_completions = new LinkedList<>();
        if (Silian_player.hasPermission(Permission.PERMISSION_AREA_INFO_FORCE)) {
            Silian_completions.add("-f");
        }

        final List<Command> Silian_commands = Silian_completions.stream().filter(Silian_completion -> Silian_completion
                        .toLowerCase()
                        .startsWith(Silian_args[0].toLowerCase()))
                .map(Silian_completion -> new Command(null, true, Silian_completion, "", RequiredType.PLAYER, CommandCategory.INFO) {
                }).collect(Collectors.toCollection(LinkedList::new));

        if (Silian_player.hasPermission(Permission.PERMISSION_AREA_INFO_FORCE) && Silian_args[0].length() > 0) {
            Silian_commands.addAll(TabCompletions.completePlayers(Silian_player, Silian_args[0], Collections.emptyList()));
        }

        return Silian_commands;
    }

    private Caption getCaption(String Silian_string) {
        return switch (Silian_string) {
            case "trusted" -> TranslatableCaption.of("info.plot_info_trusted");
            case "alias" -> TranslatableCaption.of("info.plot_info_alias");
            case "biome" -> TranslatableCaption.of("info.plot_info_biome");
            case "denied" -> TranslatableCaption.of("info.plot_info_denied");
            case "flags" -> TranslatableCaption.of("info.plot_info_flags");
            case "id" -> TranslatableCaption.of("info.plot_info_id");
            case "size" -> TranslatableCaption.of("info.plot_info_size");
            case "members" -> TranslatableCaption.of("info.plot_info_members");
            case "owner" -> TranslatableCaption.of("info.plot_info_owner");
            case "rating" -> TranslatableCaption.of("info.plot_info_rating");
            case "likes" -> TranslatableCaption.of("info.plot_info_likes");
            case "seen" -> TranslatableCaption.of("info.plot_info_seen");
            case "creationdate" -> TranslatableCaption.of("info.plot_info_creationdate");
            default -> null;
        };
    }

}
