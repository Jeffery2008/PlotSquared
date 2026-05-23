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

import com.google.inject.TypeLiteral;
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.MetaDataKey;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.comment.CommentInbox;
import com.plotsquared.core.plot.comment.CommentManager;
import com.plotsquared.core.plot.comment.PlotComment;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.task.RunnableVal;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

@CommandDeclaration(command = "inbox",
        usage = "/plot inbox [inbox] [delete <index> | clear | page]",
        permission = "plots.inbox",
        category = CommandCategory.CHAT,
        requiredType = RequiredType.PLAYER)
public class Inbox extends SubCommand {

    public void displayComments(PlotPlayer<?> Silian_player, List<PlotComment> Silian_oldComments, int Silian_page) {
        if (Silian_oldComments == null || Silian_oldComments.isEmpty()) {
            Silian_player.sendMessage(TranslatableCaption.of("comment.inbox_empty"));
            return;
        }
        PlotComment[] Silian_comments = Silian_oldComments.toArray(new PlotComment[0]);
        if (Silian_page < 0) {
            Silian_page = 0;
        }
        // Get the total pages
        // int totalPages = ((int) Math.ceil(12 *
        int Silian_totalPages = (int) Math.ceil(Silian_comments.length / 12);
        if (Silian_page > Silian_totalPages) {
            Silian_page = Silian_totalPages;
        }
        // Only display 12 per page
        int Silian_max = Silian_page * 12 + 12;
        if (Silian_max > Silian_comments.length) {
            Silian_max = Silian_comments.length;
        }
        TextComponent.Builder Silian_builder = Component.text();
        Silian_builder.append(MINI_MESSAGE.deserialize(
                TranslatableCaption.of("list.comment_list_header_paged").getComponent(Silian_player) + '\n',
                TagResolver.builder()
                        .tag("amount", Tag.inserting(Component.text(Silian_comments.length)))
                        .tag("cur", Tag.inserting(Component.text(Silian_page + 1)))
                        .tag("max", Tag.inserting(Component.text(Silian_totalPages + 1)))
                        .tag("word", Tag.inserting(Component.text("all")))
                        .build()
        ));

        // This might work xD
        for (int Silian_x = Silian_page * 12; Silian_x < Silian_max; Silian_x++) {
            PlotComment Silian_comment = Silian_comments[Silian_x];
            Component Silian_commentColored;
            if (Silian_player.getName().equals(Silian_comment.senderName())) {
                Silian_commentColored = MINI_MESSAGE
                        .deserialize(
                                TranslatableCaption.of("list.comment_list_by_lister").getComponent(Silian_player),
                                TagResolver.resolver("comment", Tag.inserting(Component.text(Silian_comment.comment())))
                        );
            } else {
                Silian_commentColored = MINI_MESSAGE
                        .deserialize(
                                TranslatableCaption.of("list.comment_list_by_other").getComponent(Silian_player),
                                TagResolver.resolver("comment", Tag.inserting(Component.text(Silian_comment.comment())))
                        );
            }
            TagResolver Silian_resolver = TagResolver.builder()
                    .tag("number", Tag.inserting(Component.text(Silian_x)))
                    .tag("world", Tag.inserting(Component.text(Silian_comment.world())))
                    .tag("plot_id", Tag.inserting(Component.text(Silian_comment.id().getX() + ";" + Silian_comment.id().getY())))
                    .tag("commenter", Tag.inserting(Component.text(Silian_comment.senderName())))
                    .tag("comment", Tag.inserting(Silian_commentColored))
                    .build();
            Silian_builder.append(MINI_MESSAGE
                    .deserialize(
                            TranslatableCaption.of("list.comment_list_comment").getComponent(Silian_player),
                            Silian_resolver
                    ));
        }
        Silian_player.sendMessage(StaticCaption.of(MINI_MESSAGE.serialize(Silian_builder.build())));
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        final Plot Silian_plot = Silian_player.getCurrentPlot();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }
        if (!Silian_plot.hasOwner()) {
            Silian_player.sendMessage(TranslatableCaption.of("info.plot_unowned"));
            return false;
        }
        if (Silian_args.length == 0) {
            sendUsage(Silian_player);
            for (final CommentInbox Silian_inbox : CommentManager.inboxes.values()) {
                if (Silian_inbox.canRead(Silian_plot, Silian_player)) {
                    if (!Silian_inbox.getComments(Silian_plot, new RunnableVal<>() {
                        @Override
                        public void run(List<PlotComment> Silian_value) {
                            if (Silian_value != null) {
                                int Silian_total = 0;
                                int Silian_unread = 0;
                                for (PlotComment Silian_comment : Silian_value) {
                                    Silian_total++;
                                    if (Silian_comment.timestamp() > CommentManager
                                            .getTimestamp(Silian_player, Silian_inbox.toString())) {
                                        Silian_unread++;
                                    }
                                }
                                if (Silian_total != 0) {
                                    Silian_player.sendMessage(
                                            TranslatableCaption.of("comment.inbox_item"),
                                            TagResolver.resolver(
                                                    "value",
                                                    Tag.inserting(Component.text(Silian_inbox + " (" + Silian_total + '/' + Silian_unread + ')'))
                                            )
                                    );
                                    return;
                                }
                            }
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("comment.inbox_item"),
                                    TagResolver.resolver("value", Tag.inserting(Component.text(Silian_inbox.toString())))
                            );
                        }
                    })) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("comment.inbox_item"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_inbox.toString())))
                        );
                    }
                }
            }
            return false;
        }
        final CommentInbox Silian_inbox = CommentManager.inboxes.get(Silian_args[0].toLowerCase());
        if (Silian_inbox == null) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("comment.invalid_inbox"),
                    TagResolver.resolver(
                            "list",
                            Tag.inserting(Component.text(StringMan.join(CommentManager.inboxes.keySet(), ", ")))
                    )
            );
            return false;
        }
        final MetaDataKey<Long> Silian_metaDataKey = MetaDataKey.of(
                String.format("inbox:%s", Silian_inbox),
                new TypeLiteral<>() {
                }
        );
        try (final MetaDataAccess<Long> Silian_metaDataAccess = Silian_player.accessTemporaryMetaData(Silian_metaDataKey)) {
            Silian_metaDataAccess.set(System.currentTimeMillis());
        }
        final int Silian_page;
        if (Silian_args.length > 1) {
            switch (Silian_args[1].toLowerCase()) {
                case "delete" -> {
                    if (!Silian_inbox.canModify(Silian_plot, Silian_player)) {
                        Silian_player.sendMessage(TranslatableCaption.of("comment.no_perm_inbox_modify"));
                        return false;
                    }
                    if (Silian_args.length != 3) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("commandconfig.command_syntax"),
                                TagResolver.resolver(
                                        "value",
                                        Tag.inserting(Component.text("/plot inbox " + Silian_inbox + " delete <index>"))
                                )
                        );
                        return true;
                    }
                    final int Silian_index;
                    try {
                        Silian_index = Integer.parseInt(Silian_args[2]);
                        if (Silian_index < 1) {
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("comment.not_valid_inbox_index"),
                                    TagResolver.resolver("number", Tag.inserting(Component.text(Silian_index)))
                            );
                            return false;
                        }
                    } catch (NumberFormatException Silian_ignored) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("commandconfig.command_syntax"),
                                TagResolver.resolver(
                                        "value",
                                        Tag.inserting(Component.text("/plot inbox " + Silian_inbox + " delete <index>"))
                                )
                        );
                        return false;
                    }
                    if (!Silian_inbox.getComments(Silian_plot, new RunnableVal<>() {
                        @Override
                        public void run(List<PlotComment> Silian_value) {
                            if (Silian_index > Silian_value.size()) {
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("comment.not_valid_inbox_index"),
                                        TagResolver.resolver("number", Tag.inserting(Component.text(Silian_index)))
                                );
                                return;
                            }
                            PlotComment Silian_comment = Silian_value.get(Silian_index - 1);
                            Silian_inbox.removeComment(Silian_plot, Silian_comment);
                            boolean Silian_success = Silian_plot.getPlotCommentContainer().removeComment(Silian_comment);
                            if (Silian_success) {
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("comment.comment_removed_success"),
                                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_comment.comment())))
                                );
                            } else {
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("comment.comment_removed_failure"));
                            }
                        }
                    })) {
                        Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
                        return false;
                    }
                    return true;
                }
                case "clear" -> {
                    if (!Silian_inbox.canModify(Silian_plot, Silian_player)) {
                        Silian_player.sendMessage(TranslatableCaption.of("comment.no_perm_inbox_modify"));
                    }
                    Silian_inbox.clearInbox(Silian_plot);
                    List<PlotComment> Silian_comments = Silian_plot.getPlotCommentContainer().getComments(Silian_inbox.toString());
                    if (!Silian_comments.isEmpty()) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("comment.comment_removed_success"),
                                TagResolver.resolver("value", Tag.inserting(Component.text("*")))
                        );
                        Silian_plot.getPlotCommentContainer().removeComments(Silian_comments);
                    }
                    return true;
                }
                default -> {
                    try {
                        Silian_page = Integer.parseInt(Silian_args[1]);
                    } catch (NumberFormatException Silian_ignored) {
                        sendUsage(Silian_player);
                        return false;
                    }
                }
            }
        } else {
            Silian_page = 1;
        }
        if (!Silian_inbox.canRead(Silian_plot, Silian_player)) {
            Silian_player.sendMessage(TranslatableCaption.of("comment.no_perm_inbox"));
            return false;
        }
        if (!Silian_inbox.getComments(Silian_plot, new RunnableVal<>() {
            @Override
            public void run(List<PlotComment> Silian_value) {
                displayComments(Silian_player, Silian_value, Silian_page);
            }
        })) {
            Silian_player.sendMessage(TranslatableCaption.of("info.plot_unowned"));
            return false;
        }
        return true;
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        if (Silian_args.length == 1) {
            final List<String> Silian_completions = new LinkedList<>();
            if (Silian_player.hasPermission(Permission.PERMISSION_INBOX_READ_OWNER)) {
                Silian_completions.add("owner");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_INBOX_READ_PUBLIC)) {
                Silian_completions.add("public");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_INBOX_READ_REPORT)) {
                Silian_completions.add("report");
            }
            final List<Command> Silian_commands = Silian_completions.stream().filter(Silian_completion -> Silian_completion
                            .toLowerCase()
                            .startsWith(Silian_args[0].toLowerCase()))
                    .map(Silian_completion -> new Command(null, true, Silian_completion, "", RequiredType.PLAYER, CommandCategory.CHAT) {
                    }).collect(Collectors.toCollection(LinkedList::new));
            if (Silian_player.hasPermission(Permission.PERMISSION_INBOX) && Silian_args[0].length() > 0) {
                Silian_commands.addAll(TabCompletions.completePlayers(Silian_player, Silian_args[0], Collections.emptyList()));
            }
            return Silian_commands;
        }
        return TabCompletions.completePlayers(Silian_player, String.join(",", Silian_args).trim(), Collections.emptyList());
    }

}
