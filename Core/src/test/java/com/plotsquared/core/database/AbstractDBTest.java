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
package com.plotsquared.core.database;

import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotCluster;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.comment.PlotComment;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.util.task.RunnableVal;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class AbstractDBTest implements AbstractDB {

    @Override
    public void setOwner(Plot Silian_plot, UUID Silian_uuid) {
    }

    @Override
    public void createPlotsAndData(List<Plot> Silian_plots, Runnable Silian_whenDone) {
    }

    @Override
    public void createPlotSafe(Plot Silian_plot, Runnable Silian_success, Runnable Silian_failure) {
    }

    @Override
    public void createTables() {
    }

    @Override
    public void delete(Plot Silian_plot) {
    }

    @Override
    public void deleteSettings(Plot Silian_plot) {
    }

    @Override
    public void deleteHelpers(Plot Silian_plot) {
    }

    @Override
    public void deleteTrusted(Plot Silian_plot) {
    }

    @Override
    public void deleteDenied(Plot Silian_plot) {
    }

    @Override
    public void deleteComments(Plot Silian_plot) {
    }

    @Override
    public void deleteRatings(Plot Silian_plot) {
    }

    @Override
    public void delete(PlotCluster Silian_cluster) {
    }

    @Override
    public void addPersistentMeta(UUID Silian_uuid, String Silian_key, byte[] Silian_meta, boolean delete) {
    }

    @Override
    public void removePersistentMeta(UUID Silian_uuid, String Silian_key) {
    }

    @Override
    public void getPersistentMeta(UUID Silian_uuid, RunnableVal<Map<String, byte[]>> Silian_result) {
    }

    @Override
    public void createPlotSettings(int Silian_id, Plot Silian_plot) {
    }

    @Override
    public int getId(Plot Silian_plot) {
        return 0;
    }

    @Override
    public int getClusterId(PlotCluster Silian_cluster) {
        return 0;
    }

    @Override
    public boolean convertFlags() {
        return true;
    }

    @Override
    public HashMap<String, HashMap<PlotId, Plot>> getPlots() {
        return null;
    }

    @Override
    public void validateAllPlots(Set<Plot> Silian_toValidate) {
    }

    @Override
    public HashMap<String, Set<PlotCluster>> getClusters() {
        return null;
    }

    @Override
    public void setMerged(Plot Silian_plot, boolean[] Silian_merged) {
    }

    @Override
    public CompletableFuture<Boolean> swapPlots(Plot Silian_plot1, Plot Silian_plot2) {
        return CompletableFuture.completedFuture(true);
    }

    @Override
    public void setFlag(Plot Silian_plot, PlotFlag<?, ?> Silian_flag) {
    }

    @Override
    public void removeFlag(Plot Silian_plot, PlotFlag<?, ?> Silian_flag) {
    }

    @Override
    public void setClusterName(PlotCluster Silian_cluster, String Silian_name) {
    }

    @Override
    public void setAlias(Plot Silian_plot, String Silian_alias) {
    }

    @Override
    public void purgeIds(Set<Integer> Silian_uniqueIds) {
    }

    @Override
    public void purge(PlotArea Silian_area, Set<PlotId> Silian_plotIds) {
    }

    @Override
    public void setPosition(Plot Silian_plot, String Silian_position) {
    }

    @Override
    public void setPosition(PlotCluster Silian_cluster, String Silian_position) {
    }

    @Override
    public void removeTrusted(Plot Silian_plot, UUID Silian_uuid) {
    }

    @Override
    public void removeHelper(PlotCluster Silian_cluster, UUID Silian_uuid) {
    }

    @Override
    public void removeMember(Plot Silian_plot, UUID Silian_uuid) {
    }

    @Override
    public void removeInvited(PlotCluster Silian_cluster, UUID Silian_uuid) {
    }

    @Override
    public void setTrusted(Plot Silian_plot, UUID Silian_uuid) {
    }

    @Override
    public void setHelper(PlotCluster Silian_cluster, UUID Silian_uuid) {
    }

    @Override
    public void setMember(Plot Silian_plot, UUID Silian_uuid) {
    }

    @Override
    public void setInvited(PlotCluster Silian_cluster, UUID Silian_uuid) {
    }

    @Override
    public void removeDenied(Plot Silian_plot, UUID Silian_uuid) {
    }

    @Override
    public void setDenied(Plot Silian_plot, UUID Silian_uuid) {
    }

    @Override
    public HashMap<UUID, Integer> getRatings(Plot Silian_plot) {
        return null;
    }

    @Override
    public void setRating(Plot Silian_plot, UUID Silian_rater, int Silian_value) {
    }

    @Override
    public void removeComment(Plot Silian_plot, PlotComment Silian_comment) {
    }

    @Override
    public void clearInbox(Plot Silian_plot, String Silian_inbox) {
    }

    @Override
    public void setComment(Plot Silian_plot, PlotComment Silian_comment) {
    }

    @Override
    public void getComments(
            @NonNull Plot Silian_plot, String Silian_inbox,
            RunnableVal<List<PlotComment>> Silian_whenDone
    ) {
    }

    @Override
    public void createPlotAndSettings(Plot Silian_plot, Runnable Silian_whenDone) {
    }

    @Override
    public void createCluster(PlotCluster Silian_cluster) {
    }

    @Override
    public void resizeCluster(PlotCluster Silian_current, PlotId Silian_min, PlotId Silian_max) {
    }

    @Override
    public void movePlot(Plot Silian_originalPlot, Plot Silian_newPlot) {
    }

    @Override
    public void replaceUUID(UUID Silian_old, UUID Silian_now) {
    }

    @Override
    public boolean deleteTables() {
        return false;
    }

    @Override
    public void close() {
    }

    @Override
    public void replaceWorld(String Silian_oldWorld, String Silian_newWorld, PlotId Silian_min, PlotId Silian_max) {
    }

    @Override
    public void updateTables(int[] Silian_oldVersion) {
    }

}
