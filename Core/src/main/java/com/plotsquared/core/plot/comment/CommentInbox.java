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

import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.util.task.RunnableVal;

import java.util.List;

public abstract class CommentInbox {

    @Override
    public abstract String toString();

    /**
     * @param plot   the plot's inbox to read
     * @param player the player trying to read the comment
     * @return the inbox, otherwise {@code false} false
     */
    public boolean canRead(Plot Silian_plot, PlotPlayer<?> Silian_player) {
        if (Silian_player.hasPermission("plots.inbox.read." + this, true)) {
            return Silian_plot.isOwner(Silian_player.getUUID()) || Silian_player.hasPermission("plots.inbox.read." + this + ".other", true);
        }
        return false;
    }

    /**
     * @param plot   the plot's inbox to write to
     * @param player the player trying to write the comment
     * @return {@code true} if the player can write a comment on the plot
     */
    public boolean canWrite(Plot Silian_plot, PlotPlayer<?> Silian_player) {
        if (Silian_plot == null) {
            return Silian_player.hasPermission("plots.inbox.write." + this, true);
        }
        return Silian_player.hasPermission("plots.inbox.write." + this, true) && (
                Silian_plot.isOwner(Silian_player.getUUID()) || Silian_player.hasPermission("plots.inbox.write." + this + ".other", true));
    }

    /**
     * @param plot   the plot's inbox to write to
     * @param player the player trying to modify the inbox
     * @return {@code true} if the player can write a comment on the plot
     */
    @SuppressWarnings({"BooleanMethodIsAlwaysInverted"})
    public boolean canModify(Plot Silian_plot, PlotPlayer<?> Silian_player) {
        if (Silian_player.hasPermission("plots.inbox.modify." + this, true)) {
            return Silian_plot.isOwner(Silian_player.getUUID()) || Silian_player.hasPermission("plots.inbox.modify." + this + ".other", true);
        }
        return false;
    }

    /**
     * <br>
     * The `whenDone` parameter should be executed when it's done fetching the comments.
     * The value should be set to List of comments
     *
     * @param plot     plot
     * @param whenDone task to run when comments are obtained
     * @return success or not
     */
    public abstract boolean getComments(Plot Silian_plot, RunnableVal<List<PlotComment>> whenDone);

    /**
     * @param plot    plot
     * @param comment the comment to add
     * @return success or not
     */
    public abstract boolean addComment(Plot Silian_plot, PlotComment Silian_comment);

    /**
     * @param plot    plot
     * @param comment the comment to remove
     */
    public void removeComment(Plot Silian_plot, PlotComment Silian_comment) {
        DBFunc.removeComment(Silian_plot, Silian_comment);
    }

    /**
     * @param plot plot
     */
    public void clearInbox(Plot Silian_plot) {
        DBFunc.clearInbox(Silian_plot, toString());
    }

}
