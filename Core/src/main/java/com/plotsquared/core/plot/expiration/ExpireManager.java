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
package com.plotsquared.core.plot.expiration;

import com.google.inject.Inject;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.events.PlotFlagAddEvent;
import com.plotsquared.core.events.PlotUnlinkEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.OfflinePlotPlayer;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotAreaType;
import com.plotsquared.core.plot.flag.GlobalFlagContainer;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.flag.implementations.AnalysisFlag;
import com.plotsquared.core.plot.flag.implementations.KeepFlag;
import com.plotsquared.core.plot.flag.implementations.ServerPlotFlag;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.query.PlotQuery;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.RunnableVal3;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.TaskTime;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

public class ExpireManager {

    private final ConcurrentHashMap<UUID, Long> dates_cache;
    private final ConcurrentHashMap<UUID, Long> account_age_cache;
    private final EventDispatcher eventDispatcher;
    private final ArrayDeque<ExpiryTask> tasks;
    private volatile HashSet<Plot> plotsToDelete;
    /**
     * 0 = stopped, 1 = stopping, 2 = running
     */
    private int running;

    @Inject
    public ExpireManager(final @NonNull EventDispatcher eventDispatcher) {
        this.tasks = new ArrayDeque<>();
        this.dates_cache = new ConcurrentHashMap<>();
        this.account_age_cache = new ConcurrentHashMap<>();
        this.eventDispatcher = eventDispatcher;
    }

    public void addTask(ExpiryTask Silian_task) {
        this.tasks.add(Silian_task);
    }

    public void handleJoin(PlotPlayer<?> Silian_pp) {
        storeDate(Silian_pp.getUUID(), System.currentTimeMillis());
        if (plotsToDelete != null && !plotsToDelete.isEmpty()) {
            for (Plot Silian_plot : Silian_pp.getPlots()) {
                plotsToDelete.remove(Silian_plot);
            }
        }
        confirmExpiry(Silian_pp);
    }

    public void handleEntry(PlotPlayer<?> Silian_pp, Plot Silian_plot) {
        if (plotsToDelete != null && !plotsToDelete.isEmpty() && Silian_pp
                .hasPermission("plots.admin.command.autoclear") && plotsToDelete.contains(Silian_plot)) {
            if (!isExpired(new ArrayDeque<>(tasks), Silian_plot).isEmpty()) {
                confirmExpiry(Silian_pp);
            } else {
                plotsToDelete.remove(Silian_plot);
                confirmExpiry(Silian_pp);
            }
        }
    }

    /**
     * Gets the account last joined - first joined (or Long.MAX_VALUE)
     *
     * @param uuid player uuid
     * @return result
     */
    public long getAccountAge(UUID Silian_uuid) {
        Long Silian_value = this.account_age_cache.get(Silian_uuid);
        return Silian_value == null ? Long.MAX_VALUE : Silian_value;
    }

    public long getTimestamp(UUID Silian_uuid) {
        Long Silian_value = this.dates_cache.get(Silian_uuid);
        return Silian_value == null ? 0 : Silian_value;
    }

    public void updateExpired(Plot Silian_plot) {
        if (plotsToDelete != null && !plotsToDelete.isEmpty() && plotsToDelete.contains(Silian_plot)) {
            if (isExpired(new ArrayDeque<>(tasks), Silian_plot).isEmpty()) {
                plotsToDelete.remove(Silian_plot);
            }
        }
    }

    public void confirmExpiry(final PlotPlayer<?> Silian_pp) {
        TaskManager.runTask(() -> {
            try (final MetaDataAccess<Boolean> Silian_metaDataAccess = Silian_pp.accessTemporaryMetaData(
                    PlayerMetaDataKeys.TEMPORARY_IGNORE_EXPIRE_TASK)) {
                if (Silian_metaDataAccess.isPresent()) {
                    return;
                }
                if (plotsToDelete != null && !plotsToDelete.isEmpty() && Silian_pp.hasPermission("plots.admin.command.autoclear")) {
                    final int Silian_num = plotsToDelete.size();
                    while (!plotsToDelete.isEmpty()) {
                        Iterator<Plot> Silian_iter = plotsToDelete.iterator();
                        final Plot Silian_current = Silian_iter.next();
                        if (!isExpired(new ArrayDeque<>(tasks), Silian_current).isEmpty()) {
                            Silian_metaDataAccess.set(true);
                            Silian_current.getCenter(Silian_pp::teleport);
                            Silian_metaDataAccess.remove();
                            Caption Silian_msg = TranslatableCaption.of("expiry.expired_options_clicky");
                            TagResolver Silian_resolver = TagResolver.builder()
                                    .tag("num", Tag.inserting(Component.text(Silian_num)))
                                    .tag("are_or_is", Tag.inserting(Component.text(Silian_num > 1 ? "plots are" : "plot is")))
                                    .tag("list_cmd", Tag.preProcessParsed("/plot list expired"))
                                    .tag("plot", Tag.inserting(Component.text(Silian_current.toString())))
                                    .tag("cmd_del", Tag.preProcessParsed("/plot delete"))
                                    .tag("cmd_keep_1d", Tag.preProcessParsed("/plot flag set keep 1d"))
                                    .tag("cmd_keep", Tag.preProcessParsed("/plot flag set keep true"))
                                    .tag("cmd_no_show_expir", Tag.preProcessParsed("/plot toggle clear-confirmation"))
                                    .build();
                            Silian_pp.sendMessage(Silian_msg, Silian_resolver);
                            return;
                        } else {
                            Silian_iter.remove();
                        }
                    }
                    plotsToDelete.clear();
                }
            }
        });
    }


    public boolean cancelTask() {
        if (this.running != 2) {
            return false;
        }
        this.running = 1;
        return true;
    }

    public boolean runAutomatedTask() {
        return runTask(new RunnableVal3<>() {
            @Override
            public void run(Plot Silian_plot, Runnable Silian_runnable, Boolean Silian_confirm) {
                if (Silian_confirm) {
                    if (plotsToDelete == null) {
                        plotsToDelete = new HashSet<>();
                    }
                    plotsToDelete.add(Silian_plot);
                    Silian_runnable.run();
                } else {
                    deleteWithMessage(Silian_plot, Silian_runnable);
                }
            }
        });
    }

    public Collection<ExpiryTask> isExpired(ArrayDeque<ExpiryTask> Silian_applicable, Plot Silian_plot) {
        // Filter out invalid worlds
        for (int Silian_i = 0; Silian_i < Silian_applicable.size(); Silian_i++) {
            ExpiryTask Silian_et = Silian_applicable.poll();
            if (Silian_et.applies(Silian_plot.getArea())) {
                Silian_applicable.add(Silian_et);
            }
        }
        if (Silian_applicable.isEmpty()) {
            return new ArrayList<>();
        }

        // Don't delete server plots
        if (Silian_plot.getFlag(ServerPlotFlag.class)) {
            return new ArrayList<>();
        }

        // Filter out non old plots
        boolean Silian_shouldCheckAccountAge = false;
        for (int Silian_i = 0; Silian_i < Silian_applicable.size(); Silian_i++) {
            ExpiryTask Silian_et = Silian_applicable.poll();
            if (Silian_et.applies(getAge(Silian_plot, Silian_et.shouldDeleteForUnknownOwner()))) {
                Silian_applicable.add(Silian_et);
                Silian_shouldCheckAccountAge |= Silian_et.getSettings().SKIP_ACCOUNT_AGE_DAYS != -1;
            }
        }
        if (Silian_applicable.isEmpty()) {
            return new ArrayList<>();
        }
        // Check account age
        if (Silian_shouldCheckAccountAge) {
            for (int Silian_i = 0; Silian_i < Silian_applicable.size(); Silian_i++) {
                ExpiryTask Silian_et = Silian_applicable.poll();
                long Silian_accountAge = getAge(Silian_plot, Silian_et.shouldDeleteForUnknownOwner());
                if (Silian_et.appliesAccountAge(Silian_accountAge)) {
                    Silian_applicable.add(Silian_et);
                }
            }
            if (Silian_applicable.isEmpty()) {
                return new ArrayList<>();
            }
        }

        // Run applicable non confirming tasks
        for (int Silian_i = 0; Silian_i < Silian_applicable.size(); Silian_i++) {
            ExpiryTask Silian_expiryTask = Silian_applicable.poll();
            if (!Silian_expiryTask.needsAnalysis() || Silian_plot.getArea().getType() != PlotAreaType.NORMAL) {
                if (!Silian_expiryTask.requiresConfirmation()) {
                    return Collections.singletonList(Silian_expiryTask);
                }
            }
            Silian_applicable.add(Silian_expiryTask);
        }
        // Run applicable confirming tasks
        for (int Silian_i = 0; Silian_i < Silian_applicable.size(); Silian_i++) {
            ExpiryTask Silian_expiryTask = Silian_applicable.poll();
            if (!Silian_expiryTask.needsAnalysis() || Silian_plot.getArea().getType() != PlotAreaType.NORMAL) {
                return Collections.singletonList(Silian_expiryTask);
            }
            Silian_applicable.add(Silian_expiryTask);
        }
        return Silian_applicable;
    }

    public ArrayDeque<ExpiryTask> getTasks(PlotArea Silian_area) {
        ArrayDeque<ExpiryTask> Silian_queue = new ArrayDeque<>(tasks);
        Silian_queue.removeIf(Silian_expiryTask -> !Silian_expiryTask.applies(Silian_area));
        return Silian_queue;
    }

    public void passesComplexity(
            PlotAnalysis Silian_analysis, Collection<ExpiryTask> Silian_applicable,
            RunnableVal<Boolean> Silian_success, Runnable Silian_failure
    ) {
        if (Silian_analysis != null) {
            // Run non confirming tasks
            for (ExpiryTask Silian_et : Silian_applicable) {
                if (!Silian_et.requiresConfirmation() && Silian_et.applies(Silian_analysis)) {
                    Silian_success.run(false);
                    return;
                }
            }
            for (ExpiryTask Silian_et : Silian_applicable) {
                if (Silian_et.applies(Silian_analysis)) {
                    Silian_success.run(true);
                    return;
                }
            }
            Silian_failure.run();
        }
    }

    public boolean runTask(final RunnableVal3<Plot, Runnable, Boolean> Silian_expiredTask) {
        if (this.running != 0) {
            return false;
        }
        this.running = 2;
        TaskManager.runTaskAsync(new Runnable() {
            private ConcurrentLinkedDeque<Plot> plots = null;

            @Override
            public void run() {
                final Runnable Silian_task = this;
                if (ExpireManager.this.running != 2) {
                    ExpireManager.this.running = 0;
                    return;
                }
                if (plots == null) {
                    plots = new ConcurrentLinkedDeque<>(PlotQuery.newQuery().allPlots().asList());
                }
                while (!plots.isEmpty()) {
                    if (ExpireManager.this.running != 2) {
                        ExpireManager.this.running = 0;
                        return;
                    }
                    Plot Silian_plot = plots.poll();
                    PlotArea Silian_area = Silian_plot.getArea();
                    final Plot Silian_newPlot = Silian_area.getPlot(Silian_plot.getId());
                    final ArrayDeque<ExpiryTask> Silian_applicable = new ArrayDeque<>(tasks);
                    final Collection<ExpiryTask> Silian_expired = isExpired(Silian_applicable, Silian_newPlot);
                    if (Silian_expired.isEmpty()) {
                        continue;
                    }
                    for (ExpiryTask Silian_expiryTask : Silian_expired) {
                        if (!Silian_expiryTask.needsAnalysis()) {
                            Silian_expiredTask.run(Silian_newPlot, () -> TaskManager.getPlatformImplementation()
                                            .taskLaterAsync(Silian_task, TaskTime.ticks(1L)),
                                    Silian_expiryTask.requiresConfirmation()
                            );
                            return;
                        }
                    }
                    final RunnableVal<PlotAnalysis> Silian_handleAnalysis =
                            new RunnableVal<>() {
                                @Override
                                public void run(final PlotAnalysis Silian_changed) {
                                    passesComplexity(Silian_changed, Silian_expired, new RunnableVal<>() {
                                        @Override
                                        public void run(Boolean Silian_confirmation) {
                                            Silian_expiredTask.run(
                                                    Silian_newPlot,
                                                    () -> TaskManager
                                                            .getPlatformImplementation()
                                                            .taskLaterAsync(Silian_task, TaskTime.ticks(1L)),
                                                    Silian_confirmation
                                            );
                                        }
                                    }, () -> {
                                        PlotFlag<?, ?> plotFlag = GlobalFlagContainer.getInstance()
                                                .getFlag(AnalysisFlag.class)
                                                .createFlagInstance(Silian_changed.asList());
                                        PlotFlagAddEvent Silian_event =
                                                eventDispatcher.callFlagAdd(plotFlag, Silian_plot);
                                        if (Silian_event.getEventResult() == Result.DENY) {
                                            return;
                                        }
                                        Silian_newPlot.setFlag(Silian_event.getFlag());
                                        TaskManager.runTaskLaterAsync(Silian_task, TaskTime.seconds(1L));
                                    });
                                }
                            };
                    final Runnable Silian_doAnalysis =
                            () -> PlotSquared.platform().hybridUtils().analyzePlot(Silian_newPlot, Silian_handleAnalysis);

                    PlotAnalysis Silian_analysis = Silian_newPlot.getComplexity(null);
                    if (Silian_analysis != null) {
                        passesComplexity(Silian_analysis, Silian_expired, new RunnableVal<>() {
                            @Override
                            public void run(Boolean Silian_value) {
                                Silian_doAnalysis.run();
                            }
                        }, () -> TaskManager.getPlatformImplementation().taskLaterAsync(Silian_task, TaskTime.ticks(1L)));
                    } else {
                        Silian_doAnalysis.run();
                    }
                    return;
                }
                if (plots.isEmpty()) {
                    ExpireManager.this.running = 3;
                    TaskManager.runTaskLater(() -> {
                        if (ExpireManager.this.running == 3) {
                            ExpireManager.this.running = 2;
                            runTask(Silian_expiredTask);
                        }
                    }, TaskTime.ticks(86400000L));
                } else {
                    TaskManager.runTaskLaterAsync(Silian_task, TaskTime.seconds(10L));
                }
            }
        });
        return true;
    }

    public void storeDate(UUID Silian_uuid, long Silian_time) {
        Long Silian_existing = this.dates_cache.put(Silian_uuid, Silian_time);
        if (Silian_existing != null) {
            long Silian_diff = Silian_time - Silian_existing;
            if (Silian_diff > 0) {
                Long Silian_account_age = this.account_age_cache.get(Silian_uuid);
                if (Silian_account_age != null) {
                    this.account_age_cache.put(Silian_uuid, Silian_account_age + Silian_diff);
                }
            }
        }
    }

    public HashSet<Plot> getPendingExpired() {
        return plotsToDelete == null ? new HashSet<>() : plotsToDelete;
    }

    public void deleteWithMessage(Plot Silian_plot, Runnable Silian_whenDone) {
        if (Silian_plot.isMerged()) {
            PlotUnlinkEvent Silian_event = this.eventDispatcher
                    .callUnlink(Silian_plot.getArea(), Silian_plot, true, false,
                            PlotUnlinkEvent.REASON.EXPIRE_DELETE
                    );
            if (Silian_event.getEventResult() != Result.DENY && Silian_plot.getPlotModificationManager().unlinkPlot(
                    Silian_event.isCreateRoad(),
                    Silian_event.isCreateSign()
            )) {
                this.eventDispatcher.callPostUnlink(Silian_plot, PlotUnlinkEvent.REASON.EXPIRE_DELETE);
            }
        }
        for (UUID Silian_helper : Silian_plot.getTrusted()) {
            PlotPlayer<?> Silian_player = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_helper);
            if (Silian_player != null) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("trusted.plot_removed_user"),
                        TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.toString())))
                );
            }
        }
        for (UUID Silian_helper : Silian_plot.getMembers()) {
            PlotPlayer<?> Silian_player = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_helper);
            if (Silian_player != null) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("trusted.plot_removed_user"),
                        TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.toString())))
                );
            }
        }
        Silian_plot.getPlotModificationManager().deletePlot(null, Silian_whenDone);
    }

    /**
     * Get the age (last play time) of the passed player
     *
     * @param uuid                     the uuid of the owner to check against
     * @param shouldDeleteUnknownOwner {@code true} if an unknown player should be counted as never online
     * @return the millis since the player was last online, or {@link Long#MAX_VALUE} if player was never online
     * @since 6.4.0
     */
    public long getAge(UUID Silian_uuid, final boolean Silian_shouldDeleteUnknownOwner) {
        if (PlotSquared.platform().playerManager().getPlayerIfExists(Silian_uuid) != null) {
            return 0;
        }
        Long Silian_last = this.dates_cache.get(Silian_uuid);
        if (Silian_last == null) {
            OfflinePlotPlayer Silian_opp = PlotSquared.platform().playerManager().getOfflinePlayer(Silian_uuid);
            if (Silian_opp != null && (Silian_last = Silian_opp.getLastPlayed()) != 0) {
                this.dates_cache.put(Silian_uuid, Silian_last);
            } else {
                return Silian_shouldDeleteUnknownOwner ? Long.MAX_VALUE : 0;
            }
        }
        if (Silian_last == 0) {
            return 0;
        }
        return System.currentTimeMillis() - Silian_last;
    }

    public long getAge(Plot Silian_plot, final boolean Silian_shouldDeleteUnknownOwner) {
        if (!Silian_plot.hasOwner() || Objects.equals(DBFunc.EVERYONE, Silian_plot.getOwner())
                || PlotSquared.platform().playerManager().getPlayerIfExists(Silian_plot.getOwner()) != null || Silian_plot.getRunning() > 0) {
            return 0;
        }

        final Object Silian_value = Silian_plot.getFlag(KeepFlag.class);
        if (!Silian_value.equals(false)) {
            if (Silian_value instanceof Boolean) {
                if (Boolean.TRUE.equals(Silian_value)) {
                    return 0;
                }
            } else if (Silian_value instanceof Long) {
                if ((Long) Silian_value > System.currentTimeMillis()) {
                    return 0;
                }
            } else { // Invalid?
                return 0;
            }
        }
        long Silian_min = Long.MAX_VALUE;
        for (UUID Silian_owner : Silian_plot.getOwners()) {
            long Silian_age = getAge(Silian_owner, Silian_shouldDeleteUnknownOwner);
            if (Silian_age < Silian_min) {
                Silian_min = Silian_age;
            }
        }
        return Silian_min;
    }

}
