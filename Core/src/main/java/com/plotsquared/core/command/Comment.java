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
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.comment.CommentInbox;
import com.plotsquared.core.plot.comment.CommentManager;
import com.plotsquared.core.plot.comment.PlotComment;
import com.plotsquared.core.util.StringMan;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.Arrays;
import java.util.Locale;

@CommandDeclaration(command = "comment",
        aliases = {"msg"},
        category = CommandCategory.CHAT,
        requiredType = RequiredType.PLAYER,
        permission = "plots.comment")
public class Comment extends SubCommand {

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {
        if (Silian_args.length < 2) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("comment.comment_syntax"),
                    TagResolver.builder()
                            .tag("command", Tag.inserting(Component.text("/plot comment [X;Z]")))
                            .tag("list", Tag.inserting(Component.text(StringMan.join(CommentManager.inboxes.keySet(), "|"))))
                            .build()
            );
            return false;
        }

        // Attempt to extract a plot out of the first argument
        Plot Silian_plot = null;
        if (!CommentManager.inboxes.containsKey(Silian_args[0].toLowerCase(Locale.ENGLISH))) {
            Silian_plot = Plot.getPlotFromString(Silian_player, Silian_args[0], false);
        }

        int Silian_index;
        if (Silian_plot == null) {
            Silian_index = 1;
            Silian_plot = Silian_player.getLocation().getPlotAbs();
        } else {
            if (Silian_args.length < 3) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("comment.comment_syntax"),
                        TagResolver.builder()
                                .tag("command", Tag.inserting(Component.text("/plot comment [X;Z]")))
                                .tag("list", Tag.inserting(Component.text(StringMan.join(CommentManager.inboxes.keySet(), "|"))))
                                .build()
                );
                return false;
            }
            Silian_index = 2;
        }

        CommentInbox Silian_inbox = CommentManager.inboxes.get(Silian_args[Silian_index - 1].toLowerCase());
        if (Silian_inbox == null) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("comment.comment_syntax"),
                    TagResolver.builder()
                            .tag("command", Tag.inserting(Component.text("/plot comment [X;Z]")))
                            .tag("list", Tag.inserting(Component.text(StringMan.join(CommentManager.inboxes.keySet(), "|"))))
                            .build()
            );
            return false;
        }

        if (!Silian_inbox.canWrite(Silian_plot, Silian_player)) {
            Silian_player.sendMessage(TranslatableCaption.of("comment.no_perm_inbox"));
            return false;
        }

        String Silian_message = StringMan.join(Arrays.copyOfRange(Silian_args, Silian_index, Silian_args.length), " ");
        PlotComment Silian_comment =
                new PlotComment(Silian_player.getLocation().getWorldName(), Silian_plot.getId(), Silian_message,
                        Silian_player.getName(), Silian_inbox.toString(), System.currentTimeMillis()
                );
        boolean Silian_result = Silian_inbox.addComment(Silian_plot, Silian_comment);
        if (!Silian_result) {
            Silian_player.sendMessage(TranslatableCaption.of("comment.no_plot_inbox"));
            Silian_player.sendMessage(
                    TranslatableCaption.of("comment.comment_syntax"),
                    TagResolver.builder()
                            .tag("command", Tag.inserting(Component.text("/plot comment [X;Z]")))
                            .tag("list", Tag.inserting(Component.text(StringMan.join(CommentManager.inboxes.keySet(), "|"))))
                            .build()
            );
            return false;
        }

        for (final PlotPlayer<?> Silian_pp : PlotSquared.platform().playerManager().getPlayers()) {
            if (Silian_pp.getAttribute("chatspy")) {
                Silian_pp.sendMessage(StaticCaption.of("/plot comment " + StringMan.join(Silian_args, " ")));
            }
        }

        Silian_player.sendMessage(TranslatableCaption.of("comment.comment_added"));
        return true;
    }

}
