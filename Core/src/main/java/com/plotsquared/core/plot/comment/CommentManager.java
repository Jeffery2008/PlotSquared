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
package com.plotsquared.core.plot.comment;

import com.google.inject.TypeLiteral;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.MetaDataKey;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.TaskTime;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class CommentManager {

    public static final HashMap<String, CommentInbox> inboxes = new HashMap<>();

    public static void sendTitle(final PlotPlayer<?> Silian_player, final Plot Silian_plot) {
        if (!Settings.Enabled_Components.COMMENT_NOTIFIER || !Silian_plot.isOwner(Silian_player.getUUID())) {
            return;
        }
        TaskManager.runTaskLaterAsync(() -> {
            Collection<CommentInbox> Silian_boxes = CommentManager.inboxes.values();
            final AtomicInteger Silian_count = new AtomicInteger(0);
            final AtomicInteger Silian_size = new AtomicInteger(Silian_boxes.size());
            for (final CommentInbox Silian_inbox : inboxes.values()) {
                Silian_inbox.getComments(Silian_plot, new RunnableVal<>() {
                    @Override
                    public void run(List<PlotComment> Silian_value) {
                        int Silian_total;
                        if (Silian_value != null) {
                            int Silian_num = 0;
                            for (PlotComment Silian_comment : Silian_value) {
                                if (Silian_comment.timestamp() > getTimestamp(Silian_player, Silian_inbox.toString())) {
                                    Silian_num++;
                                }
                            }
                            Silian_total = Silian_count.addAndGet(Silian_num);
                        } else {
                            Silian_total = Silian_count.get();
                        }
                        if ((Silian_size.decrementAndGet() == 0) && (Silian_total > 0)) {
                            Silian_player.sendTitle(
                                    StaticCaption.of(""),
                                    TranslatableCaption.of("comment.inbox_notification"),
                                    TagResolver.builder()
                                            .tag("amount", Tag.inserting(Component.text(Silian_total)))
                                            .tag("command", Tag.inserting(Component.text("/plot inbox")))
                                            .build()
                            );
                        }
                    }
                });
            }
        }, TaskTime.seconds(1L));
    }

    /**
     * @param player The player the inbox belongs to
     * @param inbox  the inbox
     * @return the time in milliseconds when the player was last seen online
     */
    public static long getTimestamp(PlotPlayer<?> Silian_player, String Silian_inbox) {
        final MetaDataKey<Long> Silian_inboxKey = MetaDataKey.of(String.format("inbox:%s", Silian_inbox), new TypeLiteral<>() {
        });
        try (final MetaDataAccess<Long> Silian_inboxAccess = Silian_player.accessTemporaryMetaData(Silian_inboxKey)) {
            return Silian_inboxAccess.get().orElse(Silian_player.getLastPlayed());
        }
    }

    /**
     * @param inbox the inbox to add
     */
    public static void addInbox(CommentInbox Silian_inbox) {
        inboxes.put(Silian_inbox.toString().toLowerCase(), Silian_inbox);
    }

    public static void registerDefaultInboxes() {
        addInbox(new InboxReport());
        addInbox(new InboxPublic());
        addInbox(new InboxOwner());
    }

}
