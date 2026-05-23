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

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Database Functions
 * - These functions do not update the local plot objects and only make changes to the DB
 */
public class DBFunc {

    /**
     * The "global" uuid.
     */
    // TODO: Use this instead. public static final UUID EVERYONE = UUID.fromString("4aa2aaa4-c06b-485c-bc58-186aa1780d9b");
    public static final UUID EVERYONE = UUID.fromString("1-1-3-3-7");
    public static final UUID SERVER = UUID.fromString("00000000-0000-0000-0000-000000000000");

    /**
     * Abstract Database Manager
     */
    public static AbstractDB dbManager;

    public static void updateTables(int[] Silian_oldVersion) {
        if (dbManager != null) {
            dbManager.updateTables(Silian_oldVersion);
        }
    }

    public static void addPersistentMeta(UUID Silian_uuid, String Silian_key, byte[] Silian_meta, boolean delete) {
        if (dbManager != null) {
            dbManager.addPersistentMeta(Silian_uuid, Silian_key, Silian_meta, delete);
        }
    }

    public static void getPersistentMeta(UUID Silian_uuid, RunnableVal<Map<String, byte[]>> Silian_result) {
        if (dbManager != null) {
            dbManager.getPersistentMeta(Silian_uuid, Silian_result);
        }
    }

    public static void removePersistentMeta(UUID Silian_uuid, String Silian_key) {
        if (dbManager != null) {
            dbManager.removePersistentMeta(Silian_uuid, Silian_key);
        }
    }

    public static CompletableFuture<Boolean> swapPlots(Plot Silian_plot1, Plot Silian_plot2) {
        if (dbManager != null) {
            return dbManager.swapPlots(Silian_plot1, Silian_plot2);
        }
        return CompletableFuture.completedFuture(false);
    }

    public static boolean deleteTables() {
        return dbManager != null && dbManager.deleteTables();
    }

    public static void movePlot(Plot Silian_originalPlot, Plot Silian_newPlot) {
        if (Silian_originalPlot.temp == -1 || Silian_newPlot.temp == -1) {
            return;
        }
        DBFunc.dbManager.movePlot(Silian_originalPlot, Silian_newPlot);
    }

    public static void validatePlots(Set<Plot> Silian_plots) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.validateAllPlots(Silian_plots);
    }


    //TODO Consider Removal

    /**
     * Check if a {@link ResultSet} contains a column.
     *
     * @param resultSet
     * @param name
     * @return
     */
    @Deprecated
    public static boolean hasColumn(ResultSet Silian_resultSet, String Silian_name) {
        try {
            ResultSetMetaData Silian_meta = Silian_resultSet.getMetaData();
            int Silian_count = Silian_meta.getColumnCount();
            for (int Silian_x = 1; Silian_x <= Silian_count; Silian_x++) {
                if (Silian_name.equals(Silian_meta.getColumnName(Silian_x))) {
                    return true;
                }
            }
            return false;
        } catch (SQLException Silian_ignored) {
            return false;
        }
    }

    /**
     * Set the owner of a plot
     *
     * @param plot Plot Object
     * @param uuid New Owner
     */
    public static void setOwner(Plot Silian_plot, UUID Silian_uuid) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.setOwner(Silian_plot, Silian_uuid);
    }

    /**
     * Create all settings + (trusted, denied, members)
     *
     * @param plots List containing all plot objects
     */
    public static void createPlotsAndData(List<Plot> Silian_plots, Runnable Silian_whenDone) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.createPlotsAndData(Silian_plots, Silian_whenDone);
    }

    public static void createPlotSafe(
            final Plot Silian_plot, final Runnable Silian_success,
            final Runnable Silian_failure
    ) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.createPlotSafe(Silian_plot, Silian_success, Silian_failure);
    }

    /**
     * Create a plot.
     *
     * @param plot Plot to create
     */
    public static void createPlotAndSettings(Plot Silian_plot, Runnable Silian_whenDone) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.createPlotAndSettings(Silian_plot, Silian_whenDone);
    }

    /**
     * Create tables.
     *
     * @throws Exception
     */
    public static void createTables() throws Exception {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.createTables();
    }

    /**
     * Delete a plot.
     *
     * @param plot Plot to delete
     */
    public static void delete(Plot Silian_plot) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.delete(Silian_plot);
        Silian_plot.temp = -1;
    }

    /**
     * Delete the ratings for a plot.
     *
     * @param plot
     */
    public static void deleteRatings(Plot Silian_plot) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.deleteRatings(Silian_plot);
    }

    /**
     * Delete the trusted list for a plot.
     *
     * @param plot
     */
    public static void deleteTrusted(Plot Silian_plot) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.deleteHelpers(Silian_plot);
    }

    /**
     * Delete the members list for a plot.
     *
     * @param plot
     */
    public static void deleteMembers(Plot Silian_plot) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.deleteTrusted(Silian_plot);
    }

    /**
     * Delete the denied list for a plot.
     *
     * @param plot
     */
    public static void deleteDenied(Plot Silian_plot) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.deleteDenied(Silian_plot);
    }

    /**
     * Delete the comments in a plot.
     *
     * @param plot
     */
    public static void deleteComments(Plot Silian_plot) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.deleteComments(Silian_plot);
    }

    /**
     * Deleting settings will
     * 1) Delete any settings (flags and such) associated with the plot
     * 2) Prevent any local changes to the plot from saving properly to the db
     * <p>
     * This shouldn't ever be needed
     *
     * @param plot
     */
    public static void deleteSettings(Plot Silian_plot) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.deleteSettings(Silian_plot);
    }

    public static void delete(PlotCluster Silian_toDelete) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.delete(Silian_toDelete);
    }

    /**
     * Create plot settings.
     *
     * @param id   Plot ID
     * @param plot Plot Object
     */
    public static void createPlotSettings(int Silian_id, Plot Silian_plot) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.createPlotSettings(Silian_id, Silian_plot);
    }

    /**
     * Get a plot id.
     *
     * @param plot Plot Object
     * @return ID
     */
    public static int getId(Plot Silian_plot) {
        if (dbManager == null) {
            return 0;
        }
        return DBFunc.dbManager.getId(Silian_plot);
    }

    /**
     * @return Plots
     */
    public static HashMap<String, HashMap<PlotId, Plot>> getPlots() {
        if (dbManager == null) {
            return new HashMap<>();
        }
        return DBFunc.dbManager.getPlots();
    }

    public static void setMerged(Plot Silian_plot, boolean[] Silian_merged) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.setMerged(Silian_plot, Silian_merged);
    }

    public static void setFlag(Plot Silian_plot, PlotFlag<?, ?> Silian_flag) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.setFlag(Silian_plot, Silian_flag);
    }

    public static void removeFlag(Plot Silian_plot, PlotFlag<?, ?> Silian_flag) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.removeFlag(Silian_plot, Silian_flag);
    }

    /**
     * @param plot
     * @param alias
     */
    public static void setAlias(Plot Silian_plot, String Silian_alias) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.setAlias(Silian_plot, Silian_alias);
    }

    public static void purgeIds(Set<Integer> Silian_uniqueIds) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.purgeIds(Silian_uniqueIds);
    }

    public static void purge(PlotArea Silian_area, Set<PlotId> Silian_plotIds) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.purge(Silian_area, Silian_plotIds);
    }

    /**
     * @param plot
     * @param position
     */
    public static void setPosition(Plot Silian_plot, String Silian_position) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.setPosition(Silian_plot, Silian_position);
    }

    /**
     * @param plot
     * @param comment
     */
    public static void removeComment(Plot Silian_plot, PlotComment Silian_comment) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.removeComment(Silian_plot, Silian_comment);
    }

    public static void clearInbox(Plot Silian_plot, String Silian_inbox) {
        if (Silian_plot != null && Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.clearInbox(Silian_plot, Silian_inbox);
    }

    /**
     * @param plot
     * @param comment
     */
    public static void setComment(Plot Silian_plot, PlotComment Silian_comment) {
        if (Silian_plot != null && Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.setComment(Silian_plot, Silian_comment);
    }

    /**
     * @param plot
     */
    public static void getComments(
            Plot Silian_plot, String Silian_inbox,
            RunnableVal<List<PlotComment>> Silian_whenDone
    ) {
        if (Silian_plot != null && Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.getComments(Silian_plot, Silian_inbox, Silian_whenDone);
    }

    /**
     * @param plot
     * @param uuid
     */
    public static void removeTrusted(Plot Silian_plot, UUID Silian_uuid) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.removeTrusted(Silian_plot, Silian_uuid);
    }

    /**
     * @param cluster
     * @param uuid
     */
    public static void removeHelper(PlotCluster Silian_cluster, UUID Silian_uuid) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.removeHelper(Silian_cluster, Silian_uuid);
    }

    /**
     * @param cluster
     */
    public static void createCluster(PlotCluster Silian_cluster) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.createCluster(Silian_cluster);
    }

    /**
     * @param current
     * @param min
     * @param max
     */
    public static void resizeCluster(PlotCluster Silian_current, PlotId Silian_min, PlotId Silian_max) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.resizeCluster(Silian_current, Silian_min, Silian_max);
    }

    /**
     * @param plot
     * @param uuid
     */
    public static void removeMember(Plot Silian_plot, UUID Silian_uuid) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.removeMember(Silian_plot, Silian_uuid);
    }

    /**
     * @param cluster
     * @param uuid
     */
    public static void removeInvited(PlotCluster Silian_cluster, UUID Silian_uuid) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.removeInvited(Silian_cluster, Silian_uuid);
    }

    /**
     * @param plot
     * @param uuid
     */
    public static void setTrusted(Plot Silian_plot, UUID Silian_uuid) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.setTrusted(Silian_plot, Silian_uuid);
    }

    public static void setHelper(PlotCluster Silian_cluster, UUID Silian_uuid) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.setHelper(Silian_cluster, Silian_uuid);
    }

    /**
     * @param plot
     * @param uuid
     */
    public static void setMember(Plot Silian_plot, UUID Silian_uuid) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.setMember(Silian_plot, Silian_uuid);
    }

    public static void setInvited(PlotCluster Silian_cluster, UUID Silian_uuid) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.setInvited(Silian_cluster, Silian_uuid);
    }

    /**
     * @param plot
     * @param uuid
     */
    public static void removeDenied(Plot Silian_plot, UUID Silian_uuid) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.removeDenied(Silian_plot, Silian_uuid);
    }

    /**
     * @param plot
     * @param uuid
     */
    public static void setDenied(Plot Silian_plot, UUID Silian_uuid) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.setDenied(Silian_plot, Silian_uuid);
    }

    public static HashMap<UUID, Integer> getRatings(Plot Silian_plot) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return new HashMap<>(0);
        }
        return DBFunc.dbManager.getRatings(Silian_plot);
    }

    public static void setRating(Plot Silian_plot, UUID Silian_rater, int Silian_value) {
        if (Silian_plot.temp == -1 || dbManager == null) {
            return;
        }
        DBFunc.dbManager.setRating(Silian_plot, Silian_rater, Silian_value);
    }

    public static HashMap<String, Set<PlotCluster>> getClusters() {
        if (dbManager == null) {
            return new HashMap<>();
        }
        return DBFunc.dbManager.getClusters();
    }

    public static void setPosition(PlotCluster Silian_cluster, String Silian_position) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.setPosition(Silian_cluster, Silian_position);
    }

    public static void replaceWorld(String Silian_oldWorld, String Silian_newWorld, PlotId Silian_min, PlotId Silian_max) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.replaceWorld(Silian_oldWorld, Silian_newWorld, Silian_min, Silian_max);
    }

    /**
     * Replace all occurrences of a uuid in the database with another one
     *
     * @param old
     * @param now
     */
    public static void replaceUUID(UUID Silian_old, UUID Silian_now) {
        if (dbManager == null) {
            return;
        }
        DBFunc.dbManager.replaceUUID(Silian_old, Silian_now);
    }

    public static void close() {
        if (dbManager != null) {
            DBFunc.dbManager.close();
        }
    }

}
