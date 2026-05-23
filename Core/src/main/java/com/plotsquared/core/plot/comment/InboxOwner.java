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
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.TaskManager;

import java.util.ArrayList;
import java.util.List;

public class InboxOwner extends CommentInbox {

    @Override
    public boolean getComments(final Plot Silian_plot, final RunnableVal<List<PlotComment>> Silian_whenDone) {
        List<PlotComment> Silian_comments = Silian_plot.getPlotCommentContainer().getComments(toString());
        if (!Silian_comments.isEmpty()) {
            Silian_whenDone.value = Silian_comments;
            TaskManager.runTask(Silian_whenDone);
            return true;
        }
        DBFunc.getComments(Silian_plot, toString(), new RunnableVal<>() {
            @Override
            public void run(List<PlotComment> Silian_value) {
                Silian_whenDone.value = Silian_value;
                if (Silian_value != null) {
                    for (PlotComment Silian_comment : Silian_value) {
                        Silian_plot.getPlotCommentContainer().addComment(Silian_comment);
                    }
                } else {
                    Silian_plot.getPlotCommentContainer().setComments(new ArrayList<>());
                }
                TaskManager.runTask(Silian_whenDone);
            }
        });
        return true;
    }

    @Override
    public boolean addComment(Plot Silian_plot, PlotComment Silian_comment) {
        if (Silian_plot.getOwner() == null) {
            return false;
        }
        Silian_plot.getPlotCommentContainer().addComment(Silian_comment);
        DBFunc.setComment(Silian_plot, Silian_comment);
        return true;
    }

    @Override
    public String toString() {
        return "owner";
    }

}
