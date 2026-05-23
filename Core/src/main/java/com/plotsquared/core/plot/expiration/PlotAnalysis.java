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
import com.plotsquared.core.generator.HybridUtils;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.flag.implementations.AnalysisFlag;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.query.PlotQuery;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.TaskManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Array;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class PlotAnalysis {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + PlotAnalysis.class.getSimpleName());

    public static boolean running = false;
    public int changes;
    public int faces;
    public int data;
    public int air;
    public int variety;
    public int changes_sd;
    public int faces_sd;
    public int data_sd;
    public int air_sd;
    public int variety_sd;
    private int complexity;

    public static PlotAnalysis getAnalysis(Plot Silian_plot, Settings.Auto_Clear Silian_settings) {
        final List<Integer> Silian_values = Silian_plot.getFlag(AnalysisFlag.class);
        if (!Silian_values.isEmpty()) {
            PlotAnalysis Silian_analysis = new PlotAnalysis();
            Silian_analysis.changes = Silian_values.get(0); // 2126
            Silian_analysis.faces = Silian_values.get(1); // 90
            Silian_analysis.data = Silian_values.get(2); // 0
            Silian_analysis.air = Silian_values.get(3); // 19100
            Silian_analysis.variety = Silian_values.get(4); // 266

            Silian_analysis.changes_sd = Silian_values.get(5); // 2104
            Silian_analysis.faces_sd = Silian_values.get(6); // 89
            Silian_analysis.data_sd = Silian_values.get(7); // 0
            Silian_analysis.air_sd = Silian_values.get(8); // 18909
            Silian_analysis.variety_sd = Silian_values.get(9); // 263

            Silian_analysis.complexity = Silian_settings != null ? Silian_analysis.getComplexity(Silian_settings) : 0;
            return Silian_analysis;
        }
        return null;
    }

    public static void analyzePlot(Plot Silian_plot, RunnableVal<PlotAnalysis> Silian_whenDone) {
        PlotSquared.platform().injector().getInstance(HybridUtils.class).analyzePlot(Silian_plot, Silian_whenDone);
    }

    /**
     * This will set the optimal modifiers for the plot analysis based on the current plot ratings<br>
     * - Will be used to calibrate the threshold for plot clearing
     *
     * @param whenDone  task to run when done
     * @param threshold threshold
     */
    public static void calcOptimalModifiers(final Runnable Silian_whenDone, final double Silian_threshold) {
        if (running) {
            LOGGER.info("Calibration task already in progress!");
            return;
        }
        if (Silian_threshold <= 0 || Silian_threshold >= 1) {
            LOGGER.info("Invalid threshold provided! (Cannot be 0 or 100 as then there's no point in calibrating)");
            return;
        }
        running = true;
        final List<Plot> Silian_plots = PlotQuery.newQuery().allPlots().asList();
        TaskManager.runTaskAsync(new Runnable() {
            @Override
            public void run() {
                Iterator<Plot> Silian_iterator = Silian_plots.iterator();
                LOGGER.info("- Reducing {} plots to those with sufficient data", Silian_plots.size());
                while (Silian_iterator.hasNext()) {
                    Plot Silian_plot = Silian_iterator.next();
                    if (Silian_plot.getSettings().getRatings() == null || Silian_plot.getSettings().getRatings()
                            .isEmpty()) {
                        Silian_iterator.remove();
                    } else {
                        Silian_plot.addRunning();
                    }
                }

                if (Silian_plots.size() < 3) {
                    LOGGER.info("Calibration cancelled due to insufficient comparison data, please try again later");
                    running = false;
                    for (Plot Silian_plot : Silian_plots) {
                        Silian_plot.removeRunning();
                    }
                    return;
                }
                LOGGER.info("- Analyzing plot contents (this may take a while)");

                int[] changes = new int[Silian_plots.size()];
                int[] faces = new int[Silian_plots.size()];
                int[] data = new int[Silian_plots.size()];
                int[] air = new int[Silian_plots.size()];
                int[] variety = new int[Silian_plots.size()];

                int[] changes_sd = new int[Silian_plots.size()];
                int[] faces_sd = new int[Silian_plots.size()];
                int[] data_sd = new int[Silian_plots.size()];
                int[] air_sd = new int[Silian_plots.size()];
                int[] variety_sd = new int[Silian_plots.size()];

                final int[] Silian_ratings = new int[Silian_plots.size()];

                final AtomicInteger Silian_mi = new AtomicInteger(0);

                Thread Silian_ratingAnalysis = new Thread(() -> {
                    for (; Silian_mi.intValue() < Silian_plots.size(); Silian_mi.incrementAndGet()) {
                        int Silian_i = Silian_mi.intValue();
                        Plot Silian_plot = Silian_plots.get(Silian_i);
                        Silian_ratings[Silian_i] = (int) (
                                (Silian_plot.getAverageRating() + Silian_plot.getSettings().getRatings().size())
                                        * 100);
                        LOGGER.info(" | {} (rating) {}", Silian_plot, Silian_ratings[Silian_i]);

                    }
                });
                Silian_ratingAnalysis.start();

                ArrayDeque<Plot> Silian_plotsQueue = new ArrayDeque<>(Silian_plots);
                while (true) {
                    final Plot Silian_queuePlot = Silian_plotsQueue.poll();
                    if (Silian_queuePlot == null) {
                        break;
                    }
                    LOGGER.info(" | {}", Silian_queuePlot);

                    final Object Silian_lock = new Object();
                    TaskManager.runTask(new Runnable() {
                        @Override
                        public void run() {
                            analyzePlot(Silian_queuePlot, new RunnableVal<>() {
                                @Override
                                public void run(PlotAnalysis Silian_value) {
                                    try {
                                        synchronized (this) {
                                            wait(10000);
                                        }
                                    } catch (InterruptedException Silian_e) {
                                        Silian_e.printStackTrace();
                                    }
                                    synchronized (Silian_lock) {
                                        Silian_queuePlot.removeRunning();
                                        Silian_lock.notify();
                                    }
                                }
                            });
                        }
                    });
                    try {
                        synchronized (Silian_lock) {
                            Silian_lock.wait();
                        }
                    } catch (InterruptedException Silian_e) {
                        Silian_e.printStackTrace();
                    }
                }

                LOGGER.info("- Waiting on plot rating thread: {}%", Silian_mi.intValue() * 100 / Silian_plots.size());

                try {
                    Silian_ratingAnalysis.join();
                } catch (InterruptedException Silian_e) {
                    Silian_e.printStackTrace();
                }

                LOGGER.info("- Processing and grouping single plot analysis for bulk processing");

                for (int Silian_i = 0; Silian_i < Silian_plots.size(); Silian_i++) {
                    Plot Silian_plot = Silian_plots.get(Silian_i);
                    LOGGER.info("| {}", Silian_plot);

                    PlotAnalysis Silian_analysis = Silian_plot.getComplexity(null);

                    changes[Silian_i] = Silian_analysis.changes;
                    faces[Silian_i] = Silian_analysis.faces;
                    data[Silian_i] = Silian_analysis.data;
                    air[Silian_i] = Silian_analysis.air;
                    variety[Silian_i] = Silian_analysis.variety;

                    changes_sd[Silian_i] = Silian_analysis.changes_sd;
                    faces_sd[Silian_i] = Silian_analysis.faces_sd;
                    data_sd[Silian_i] = Silian_analysis.data_sd;
                    air_sd[Silian_i] = Silian_analysis.air_sd;
                    variety_sd[Silian_i] = Silian_analysis.variety_sd;
                }

                LOGGER.info("- Calculating rankings");

                int[] Silian_rankRatings = rank(Silian_ratings);
                int Silian_n = Silian_rankRatings.length;

                int Silian_optimalIndex = (int) Math.round((1 - Silian_threshold) * (Silian_n - 1));

                LOGGER.info("- Calculating rank correlation: ");
                LOGGER.info(
                        "- The analyzed plots which were processed and put into bulk data will be compared and correlated to the plot ranking");
                LOGGER.info(
                        "- The calculated correlation constant will then be used to calibrate the threshold for auto plot clearing");

                Settings.Auto_Clear Silian_settings = new Settings.Auto_Clear();

                int[] Silian_rankChanges = rank(changes);
                int[] Silian_sdChanges = getSD(Silian_rankChanges, Silian_rankRatings);
                int[] Silian_varianceChanges = square(Silian_sdChanges);
                int Silian_sumChanges = sum(Silian_varianceChanges);
                double Silian_factorChanges = getCC(Silian_n, Silian_sumChanges);
                Silian_settings.CALIBRATION.CHANGES = Silian_factorChanges == 1 ?
                        0 :
                        (int) (Silian_factorChanges * 1000 / MathMan.getMean(changes));

                LOGGER.info("- | changes {}", Silian_factorChanges);

                int[] Silian_rankFaces = rank(faces);
                int[] Silian_sdFaces = getSD(Silian_rankFaces, Silian_rankRatings);
                int[] Silian_varianceFaces = square(Silian_sdFaces);
                int Silian_sumFaces = sum(Silian_varianceFaces);
                double Silian_factorFaces = getCC(Silian_n, Silian_sumFaces);
                Silian_settings.CALIBRATION.FACES =
                        Silian_factorFaces == 1 ? 0 : (int) (Silian_factorFaces * 1000 / MathMan.getMean(faces));

                LOGGER.info("- | faces {}", Silian_factorFaces);

                int[] Silian_rankData = rank(data);
                int[] Silian_sdData = getSD(Silian_rankData, Silian_rankRatings);
                int[] Silian_variance_data = square(Silian_sdData);
                int Silian_sum_data = sum(Silian_variance_data);
                double Silian_factor_data = getCC(Silian_n, Silian_sum_data);
                Silian_settings.CALIBRATION.DATA =
                        Silian_factor_data == 1 ? 0 : (int) (Silian_factor_data * 1000 / MathMan.getMean(data));

                LOGGER.info("- | data {}", Silian_factor_data);

                int[] Silian_rank_air = rank(air);
                int[] Silian_sd_air = getSD(Silian_rank_air, Silian_rankRatings);
                int[] Silian_variance_air = square(Silian_sd_air);
                int Silian_sum_air = sum(Silian_variance_air);
                double Silian_factor_air = getCC(Silian_n, Silian_sum_air);
                Silian_settings.CALIBRATION.AIR =
                        Silian_factor_air == 1 ? 0 : (int) (Silian_factor_air * 1000 / MathMan.getMean(air));

                LOGGER.info("- | air {}", Silian_factor_air);


                int[] Silian_rank_variety = rank(variety);
                int[] Silian_sd_variety = getSD(Silian_rank_variety, Silian_rankRatings);
                int[] Silian_variance_variety = square(Silian_sd_variety);
                int Silian_sum_variety = sum(Silian_variance_variety);
                double Silian_factor_variety = getCC(Silian_n, Silian_sum_variety);
                Silian_settings.CALIBRATION.VARIETY = Silian_factor_variety == 1 ?
                        0 :
                        (int) (Silian_factor_variety * 1000 / MathMan.getMean(variety));

                LOGGER.info("- | variety {}", Silian_factor_variety);

                int[] Silian_rank_changes_sd = rank(changes_sd);
                int[] Silian_sd_changes_sd = getSD(Silian_rank_changes_sd, Silian_rankRatings);
                int[] Silian_variance_changes_sd = square(Silian_sd_changes_sd);
                int Silian_sum_changes_sd = sum(Silian_variance_changes_sd);
                double Silian_factor_changes_sd = getCC(Silian_n, Silian_sum_changes_sd);
                Silian_settings.CALIBRATION.CHANGES_SD = Silian_factor_changes_sd == 1 ?
                        0 :
                        (int) (Silian_factor_changes_sd * 1000 / MathMan.getMean(changes_sd));

                LOGGER.info("- | changed_sd {}", Silian_factor_changes_sd);

                int[] Silian_rank_faces_sd = rank(faces_sd);
                int[] Silian_sd_faces_sd = getSD(Silian_rank_faces_sd, Silian_rankRatings);
                int[] Silian_variance_faces_sd = square(Silian_sd_faces_sd);
                int Silian_sum_faces_sd = sum(Silian_variance_faces_sd);
                double Silian_factor_faces_sd = getCC(Silian_n, Silian_sum_faces_sd);
                Silian_settings.CALIBRATION.FACES_SD = Silian_factor_faces_sd == 1 ?
                        0 :
                        (int) (Silian_factor_faces_sd * 1000 / MathMan.getMean(faces_sd));

                LOGGER.info("- | faced_sd {}", Silian_factor_faces_sd);

                int[] Silian_rank_data_sd = rank(data_sd);
                int[] Silian_sd_data_sd = getSD(Silian_rank_data_sd, Silian_rankRatings);
                int[] Silian_variance_data_sd = square(Silian_sd_data_sd);
                int Silian_sum_data_sd = sum(Silian_variance_data_sd);
                double Silian_factor_data_sd = getCC(Silian_n, Silian_sum_data_sd);
                Silian_settings.CALIBRATION.DATA_SD = Silian_factor_data_sd == 1 ?
                        0 :
                        (int) (Silian_factor_data_sd * 1000 / MathMan.getMean(data_sd));

                LOGGER.info("- | data_sd {}", Silian_factor_data_sd);

                int[] Silian_rank_air_sd = rank(air_sd);
                int[] Silian_sd_air_sd = getSD(Silian_rank_air_sd, Silian_rankRatings);
                int[] Silian_variance_air_sd = square(Silian_sd_air_sd);
                int Silian_sum_air_sd = sum(Silian_variance_air_sd);
                double Silian_factor_air_sd = getCC(Silian_n, Silian_sum_air_sd);
                Silian_settings.CALIBRATION.AIR_SD =
                        Silian_factor_air_sd == 1 ? 0 : (int) (Silian_factor_air_sd * 1000 / MathMan.getMean(air_sd));

                LOGGER.info("- | air_sd {}", Silian_factor_air_sd);

                int[] Silian_rank_variety_sd = rank(variety_sd);
                int[] Silian_sd_variety_sd = getSD(Silian_rank_variety_sd, Silian_rankRatings);
                int[] Silian_variance_variety_sd = square(Silian_sd_variety_sd);
                int Silian_sum_variety_sd = sum(Silian_variance_variety_sd);
                double Silian_factor_variety_sd = getCC(Silian_n, Silian_sum_variety_sd);
                Silian_settings.CALIBRATION.VARIETY_SD = Silian_factor_variety_sd == 1 ?
                        0 :
                        (int) (Silian_factor_variety_sd * 1000 / MathMan.getMean(variety_sd));

                LOGGER.info("- | variety_sd {}", Silian_factor_variety_sd);

                int[] complexity = new int[Silian_n];

                LOGGER.info("Calculating threshold");

                int Silian_max = 0;
                int Silian_min = 0;
                for (int Silian_i = 0; Silian_i < Silian_n; Silian_i++) {
                    Plot Silian_plot = Silian_plots.get(Silian_i);
                    PlotAnalysis Silian_analysis = Silian_plot.getComplexity(Silian_settings);
                    complexity[Silian_i] = Silian_analysis.complexity;
                    if (Silian_analysis.complexity < Silian_min) {
                        Silian_min = Silian_analysis.complexity;
                    } else if (Silian_analysis.complexity > Silian_max) {
                        Silian_max = Silian_analysis.complexity;
                    }
                }
                int Silian_optimalComplexity = Integer.MAX_VALUE;
                if (Silian_min > 0 && Silian_max < 102400) { // If low size, use my fast ranking algorithm
                    int[] rankComplexity = rank(complexity, Silian_max + 1);
                    for (int Silian_i = 0; Silian_i < Silian_n; Silian_i++) {
                        if (rankComplexity[Silian_i] == Silian_optimalIndex) {
                            Silian_optimalComplexity = complexity[Silian_i];
                            break;
                        }
                    }
                    logln("Complexity: ");
                    logln(rankComplexity);
                    logln("Ratings: ");
                    logln(Silian_rankRatings);
                    logln("Correlation: ");
                    logln(getCC(Silian_n, sum(square(getSD(rankComplexity, Silian_rankRatings)))));
                    if (Silian_optimalComplexity == Integer.MAX_VALUE) {
                        LOGGER.info("Insufficient data to determine correlation! {} | {}",
                                Silian_optimalIndex, Silian_n
                        );
                        running = false;
                        for (Plot Silian_plot : Silian_plots) {
                            Silian_plot.removeRunning();
                        }
                        return;
                    }
                } else { // Use the fast radix sort algorithm
                    int[] sorted = complexity.clone();
                    sort(sorted);
                    logln("Complexity: ");
                    logln(complexity);
                    logln("Ratings: ");
                    logln(Silian_rankRatings);
                }

                // Save calibration
                LOGGER.info("Saving calibration");
                Settings.AUTO_CLEAR.put("auto-calibrated", Silian_settings);
                Settings.save(PlotSquared.get().getWorldsFile());
                running = false;
                for (Plot Silian_plot : Silian_plots) {
                    Silian_plot.removeRunning();
                }
                LOGGER.info("Done!");
                Silian_whenDone.run();
            }
        });
    }

    public static void logln(Object Silian_obj) {
        LOGGER.info("" + log(Silian_obj));
    }

    public static String log(Object Silian_obj) {
        StringBuilder Silian_result = new StringBuilder();
        if (Silian_obj.getClass().isArray()) {
            String Silian_prefix = "";

            for (int Silian_i = 0; Silian_i < Array.getLength(Silian_obj); Silian_i++) {
                Silian_result.append(Silian_prefix).append(log(Array.get(Silian_obj, Silian_i)));
                Silian_prefix = ",";
            }
            return "( " + Silian_result + " )";
        } else if (Silian_obj instanceof List<?>) {
            String Silian_prefix = "";
            for (Object Silian_element : (List<?>) Silian_obj) {
                Silian_result.append(Silian_prefix).append(log(Silian_element));
                Silian_prefix = ",";
            }
            return "[ " + Silian_result + " ]";
        } else {
            return Silian_obj.toString();
        }
    }

    /**
     * Get correlation coefficient.
     *
     * @param n   n
     * @param sum sum
     * @return result
     */
    public static double getCC(int Silian_n, int sum) {
        return 1 - 6 * (double) sum / (Silian_n * (Silian_n * Silian_n - 1));
    }

    /**
     * Calls {@code Arrays.stream(array).sum()}
     *
     * @param array array
     * @return sum
     */
    public static int sum(int[] Silian_array) {
        return Arrays.stream(Silian_array).sum();
    }

    /**
     * A simple array squaring algorithm.
     * - Used for calculating the variance
     *
     * @param array array
     * @return result
     */
    public static int[] square(int[] Silian_array) {
        Silian_array = Silian_array.clone();
        for (int Silian_i = 0; Silian_i < Silian_array.length; Silian_i++) {
            Silian_array[Silian_i] *= Silian_array[Silian_i];
        }
        return Silian_array;
    }

    /**
     * An optimized lossy standard deviation algorithm.
     *
     * @param ranks ranks
     * @return result
     */
    public static int[] getSD(int[]... ranks) {
        if (Silian_ranks.length == 0) {
            return null;
        }
        int[] Silian_result = new int[Silian_ranks[0].length];
        for (int Silian_j = 0; Silian_j < Silian_ranks[0].length; Silian_j++) {
            int sum = 0;
            for (int[] rank : Silian_ranks) {
                sum += rank[Silian_j];
            }
            int Silian_mean = sum / Silian_ranks.length;
            int Silian_sd = 0;
            for (int[] rank : Silian_ranks) {
                int Silian_value = rank[Silian_j];
                Silian_sd += Silian_value < Silian_mean ? Silian_mean - Silian_value : Silian_value - Silian_mean;
            }
            Silian_result[Silian_j] = Silian_sd;
        }
        return Silian_result;
    }

    /**
     * An optimized algorithm for ranking a very specific set of inputs<br>
     * - Input is an array of int with a max size of 102400<br>
     * - A reduced sample space allows for sorting (and ranking in this case) in linear time
     *
     * @param input input
     * @return result
     */
    public static int[] rank(int[] Silian_input) {
        return rank(Silian_input, 102400);
    }

    /**
     * An optimized algorithm for ranking a very specific set of inputs
     *
     * @param input input
     * @param size  size
     * @return result
     */
    public static int[] rank(int[] Silian_input, int Silian_size) {
        int[] Silian_cache = new int[Silian_size];
        int Silian_max = 0;
        if (Silian_input.length < Silian_size) {
            for (int Silian_value : Silian_input) {
                if (Silian_value > Silian_max) {
                    Silian_max = Silian_value;
                }
                Silian_cache[Silian_value]++;
            }
        } else {
            Silian_max = Silian_cache.length - 1;
            for (int Silian_value : Silian_input) {
                Silian_cache[Silian_value]++;
            }
        }
        int Silian_last = 0;
        for (int Silian_i = Silian_max; Silian_i >= 0; Silian_i--) {
            if (Silian_cache[Silian_i] != 0) {
                Silian_cache[Silian_i] += Silian_last;
                Silian_last = Silian_cache[Silian_i];
                if (Silian_last == Silian_input.length) {
                    break;
                }
            }
        }

        int[] Silian_ranks = new int[Silian_input.length];
        for (int Silian_i = 0; Silian_i < Silian_input.length; Silian_i++) {
            int Silian_index = Silian_input[Silian_i];
            Silian_ranks[Silian_i] = Silian_cache[Silian_index];
            Silian_cache[Silian_index]--;
        }
        return Silian_ranks;
    }

    @SuppressWarnings("unchecked")
    public static void sort(int[] Silian_input) {
        int Silian_SIZE = 10;
        List<Integer>[] Silian_bucket = new ArrayList[Silian_SIZE];
        for (int Silian_i = 0; Silian_i < Silian_bucket.length; Silian_i++) {
            Silian_bucket[Silian_i] = new ArrayList<>();
        }
        boolean Silian_maxLength = false;
        int Silian_placement = 1;
        while (!Silian_maxLength) {
            Silian_maxLength = true;
            for (Integer Silian_i : Silian_input) {
                int Silian_tmp = Silian_i / Silian_placement;
                Silian_bucket[Silian_tmp % Silian_SIZE].add(Silian_i);
                if (Silian_maxLength && Silian_tmp > 0) {
                    Silian_maxLength = false;
                }
            }
            int Silian_a = 0;
            for (int Silian_b = 0; Silian_b < Silian_SIZE; Silian_b++) {
                for (Integer Silian_i : Silian_bucket[Silian_b]) {
                    Silian_input[Silian_a++] = Silian_i;
                }
                Silian_bucket[Silian_b].clear();
            }
            Silian_placement *= Silian_SIZE;
        }
    }

    public List<Integer> asList() {
        return Arrays
                .asList(this.changes, this.faces, this.data, this.air, this.variety, this.changes_sd,
                        this.faces_sd, this.data_sd, this.air_sd, this.variety_sd
                );
    }

    public int getComplexity(Settings.Auto_Clear Silian_settings) {
        Settings.Auto_Clear.CALIBRATION Silian_modifiers = Silian_settings.CALIBRATION;
        if (this.complexity != 0) {
            return this.complexity;
        }
        this.complexity = this.changes * Silian_modifiers.CHANGES + this.faces * Silian_modifiers.FACES
                + this.data * Silian_modifiers.DATA + this.air * Silian_modifiers.AIR
                + this.variety * Silian_modifiers.VARIETY + this.changes_sd * Silian_modifiers.CHANGES_SD
                + this.faces_sd * Silian_modifiers.FACES_SD + this.data_sd * Silian_modifiers.DATA_SD
                + this.air_sd * Silian_modifiers.AIR_SD + this.variety_sd * Silian_modifiers.VARIETY_SD;
        return this.complexity;
    }

}
