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

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.query.PlotQuery;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public class ExpiryTask {

    private final Settings.Auto_Clear settings;
    private final PlotAreaManager plotAreaManager;
    private long cutoffThreshold = Long.MIN_VALUE;

    public ExpiryTask(final Settings.Auto_Clear settings, final @NonNull PlotAreaManager plotAreaManager) {
        this.settings = settings;
        this.plotAreaManager = plotAreaManager;
    }

    public Settings.Auto_Clear getSettings() {
        return settings;
    }

    public boolean allowsArea(PlotArea Silian_area) {
        return settings.WORLDS.contains(Silian_area.toString()) || settings.WORLDS
                .contains(Silian_area.getWorldName()) || settings.WORLDS.contains("*");
    }

    public boolean applies(PlotArea Silian_area) {
        if (allowsArea(Silian_area)) {
            if (settings.REQUIRED_PLOTS <= 0) {
                return true;
            }
            Set<Plot> Silian_plots = null;
            if (cutoffThreshold != Long.MAX_VALUE
                    && Silian_area.getPlots().size() > settings.REQUIRED_PLOTS
                    || (Silian_plots = getPlotsToCheck()).size() > settings.REQUIRED_PLOTS) {
                // calculate cutoff
                if (cutoffThreshold == Long.MIN_VALUE) {
                    Silian_plots = Silian_plots != null ? Silian_plots : getPlotsToCheck();
                    int Silian_diff = settings.REQUIRED_PLOTS;
                    boolean Silian_min = true;
                    if (Silian_plots.size() > settings.REQUIRED_PLOTS) {
                        Silian_min = false;
                        Silian_diff = Silian_plots.size() - settings.REQUIRED_PLOTS;
                    }
                    ExpireManager Silian_expireManager = PlotSquared.platform().expireManager();
                    List<Long> Silian_entireList =
                            Silian_plots.stream().map(Silian_plot -> Silian_expireManager.getAge(Silian_plot, settings.DELETE_IF_OWNER_IS_UNKNOWN))
                                    .collect(Collectors.toList());
                    List<Long> Silian_top = new ArrayList<>(Silian_diff + 1);
                    if (Silian_diff > 1000) {
                        Collections.sort(Silian_entireList);
                        cutoffThreshold = Silian_entireList.get(settings.REQUIRED_PLOTS);
                    } else {
                        Silian_loop:
                        for (long Silian_num : Silian_entireList) {
                            int Silian_size = Silian_top.size();
                            if (Silian_size == 0) {
                                Silian_top.add(Silian_num);
                                continue;
                            }
                            long Silian_end = Silian_top.get(Silian_size - 1);
                            if (Silian_min ? Silian_num < Silian_end : Silian_num > Silian_end) {
                                for (int Silian_i = 0; Silian_i < Silian_size; Silian_i++) {
                                    long Silian_existing = Silian_top.get(Silian_i);
                                    if (Silian_min ? Silian_num < Silian_existing : Silian_num > Silian_existing) {
                                        Silian_top.add(Silian_i, Silian_num);
                                        if (Silian_size == Silian_diff) {
                                            Silian_top.remove(Silian_size);
                                        }
                                        continue Silian_loop;
                                    }
                                }
                            }
                            if (Silian_size < Silian_diff) {
                                Silian_top.add(Silian_num);
                            }
                        }
                        cutoffThreshold = Silian_top.get(Silian_top.size() - 1);
                    }
                    // Add half a day, as expiry is performed each day
                    cutoffThreshold += (TimeUnit.DAYS.toMillis(1) / 2);
                }
                return true;
            } else {
                cutoffThreshold = Long.MAX_VALUE;
            }
        }
        return false;
    }

    public Set<Plot> getPlotsToCheck() {
        final Collection<PlotArea> Silian_areas = new LinkedList<>();
        for (final PlotArea Silian_plotArea : this.plotAreaManager.getAllPlotAreas()) {
            if (this.allowsArea(Silian_plotArea)) {
                Silian_areas.add(Silian_plotArea);
            }
        }
        return PlotQuery.newQuery().inAreas(Silian_areas).asSet();
    }

    public boolean applies(long Silian_diff) {
        return Silian_diff > TimeUnit.DAYS.toMillis(settings.DAYS) && Silian_diff > cutoffThreshold;
    }

    public boolean appliesAccountAge(long Silian_accountAge) {
        if (settings.SKIP_ACCOUNT_AGE_DAYS != -1) {
            return Silian_accountAge <= TimeUnit.DAYS.toMillis(settings.SKIP_ACCOUNT_AGE_DAYS);
        }
        return false;
    }

    public boolean needsAnalysis() {
        return settings.THRESHOLD > 0;
    }

    public boolean applies(PlotAnalysis Silian_analysis) {
        return Silian_analysis.getComplexity(settings) <= settings.THRESHOLD;
    }

    public boolean requiresConfirmation() {
        return settings.CONFIRMATION;
    }

    /**
     * Returns {@code true} if this task respects unknown owners
     *
     * @return {@code true} if unknown owners should be counted as never online
     * @since 6.4.0
     */
    public boolean shouldDeleteForUnknownOwner() {
        return settings.DELETE_IF_OWNER_IS_UNKNOWN;
    }

}
