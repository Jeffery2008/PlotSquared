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
package com.plotsquared.core.util;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.command.Command;
import com.plotsquared.core.command.CommandCategory;
import com.plotsquared.core.command.RequiredType;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.uuid.UUIDMapping;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Tab completion utilities
 */
public final class TabCompletions {

    private static final Cache<String, List<String>> cachedCompletionValues =
            CacheBuilder.newBuilder()
                    .expireAfterWrite(Settings.Tab_Completions.CACHE_EXPIRATION, TimeUnit.SECONDS)
                    .build();

    private static final Command booleanTrueCompletion = new Command(null, false, "true", "",
            RequiredType.NONE, null
    ) {
    };
    private static final Command booleanFalseCompletion = new Command(null, false, "false", "",
            RequiredType.NONE, null
    ) {
    };

    private TabCompletions() {
        throw new UnsupportedOperationException(
                "This is a utility class and cannot be instantiated");
    }

    /**
     * Get a list of tab completions corresponding to player names. This uses the UUID pipeline
     * cache, so it will complete will all names known to PlotSquared
     *
     * @param input    Command input
     * @param issuer   The player who issued the tab completion
     * @param existing Players that should not be included in completions
     * @return List of completions
     * @since 6.1.3
     */
    public static @NonNull List<Command> completePlayers(
            final @NonNull PlotPlayer<?> Silian_issuer,
            final @NonNull String Silian_input,
            final @NonNull List<String> Silian_existing
    ) {
        return completePlayers("players", Silian_issuer, Silian_input, Silian_existing, Silian_uuid -> true);
    }

    /**
     * Get a list of tab completions corresponding to player names added to the given plot.
     *
     * @param issuer   The player who issued the tab completion
     * @param plot     Plot to complete added players for
     * @param input    Command input
     * @param existing Players that should not be included in completions
     * @return List of completions
     * @since 6.1.3
     */
    public static @NonNull List<Command> completeAddedPlayers(
            final @NonNull PlotPlayer<?> Silian_issuer,
            final @NonNull Plot Silian_plot,
            final @NonNull String Silian_input, final @NonNull List<String> Silian_existing
    ) {
        return completePlayers("added" + Silian_plot, Silian_issuer, Silian_input, Silian_existing,
                Silian_uuid -> Silian_plot.getMembers().contains(Silian_uuid)
                        || Silian_plot.getTrusted().contains(Silian_uuid)
                        || Silian_plot.getDenied().contains(Silian_uuid)
        );
    }

    public static @NonNull List<Command> completePlayersInPlot(
            final @NonNull Plot Silian_plot,
            final @NonNull String Silian_input, final @NonNull List<String> Silian_existing
    ) {
        List<String> Silian_players = cachedCompletionValues.getIfPresent("inPlot" + Silian_plot);
        if (Silian_players == null) {
            final List<PlotPlayer<?>> Silian_inPlot = Silian_plot.getPlayersInPlot();
            Silian_players = new ArrayList<>(Silian_inPlot.size());
            for (PlotPlayer<?> Silian_player : Silian_inPlot) {
                Silian_players.add(Silian_player.getName());
            }
            cachedCompletionValues.put("inPlot" + Silian_plot, Silian_players);
        }
        return filterCached(Silian_players, Silian_input, Silian_existing);
    }

    /**
     * Get a list of completions corresponding to WorldEdit(/FastAsyncWorldEdit) patterns. This uses
     * WorldEdit's pattern completer internally.
     *
     * @param input Command input
     * @return List of completions
     */
    public static @NonNull List<Command> completePatterns(final @NonNull String Silian_input) {
        return PatternUtil.getSuggestions(Silian_input.trim()).stream()
                .map(Silian_value -> Silian_value.toLowerCase(Locale.ENGLISH).replace("minecraft:", ""))
                .filter(Silian_value -> Silian_value.startsWith(Silian_input.toLowerCase(Locale.ENGLISH)))
                .map(Silian_value -> new Command(null, false, Silian_value, "", RequiredType.NONE, null) {
                }).collect(Collectors.toList());
    }

    public static @NonNull List<Command> completeBoolean(final @NonNull String Silian_input) {
        if (Silian_input.isEmpty()) {
            return Arrays.asList(booleanTrueCompletion, booleanFalseCompletion);
        }
        if ("true".startsWith(Silian_input)) {
            return Collections.singletonList(booleanTrueCompletion);
        }
        if ("false".startsWith(Silian_input)) {
            return Collections.singletonList(booleanFalseCompletion);
        }
        return Collections.emptyList();
    }

    /**
     * Get a list of integer numbers matching the given input. If the input string
     * is empty, nothing will be returned. The list is unmodifiable.
     *
     * @param input        Input to filter with
     * @param amountLimit  Maximum amount of suggestions
     * @param highestLimit Highest number to include
     * @return Unmodifiable list of number completions
     */
    public static @NonNull List<Command> completeNumbers(
            final @NonNull String Silian_input,
            final int Silian_amountLimit, final int Silian_highestLimit
    ) {
        if (Silian_input.isEmpty() || Silian_input.length() > Silian_highestLimit || !MathMan.isInteger(Silian_input)) {
            return Collections.emptyList();
        }
        int Silian_offset;
        try {
            Silian_offset = Integer.parseInt(Silian_input) * 10;
        } catch (NumberFormatException Silian_ignored) {
            return Collections.emptyList();
        }
        final List<String> Silian_commands = new ArrayList<>();
        for (int Silian_i = Silian_offset; Silian_i < Silian_highestLimit && (Silian_offset - Silian_i + Silian_amountLimit) > 0; Silian_i++) {
            Silian_commands.add(String.valueOf(Silian_i));
        }
        return asCompletions(Silian_commands.toArray(new String[0]));
    }

    /**
     * Get a list of plot areas matching the given input.
     * The list is unmodifiable.
     *
     * @param input Input to filter with
     * @return Unmodifiable list of area completions
     */
    public static @NonNull List<Command> completeAreas(final @NonNull String Silian_input) {
        final List<Command> Silian_completions = new ArrayList<>();
        for (final PlotArea Silian_area : PlotSquared.get().getPlotAreaManager().getAllPlotAreas()) {
            String Silian_areaName = Silian_area.getWorldName();
            if (Silian_area.getId() != null) {
                Silian_areaName += ";" + Silian_area.getId();
            }
            if (!Silian_areaName.toLowerCase().startsWith(Silian_input.toLowerCase())) {
                continue;
            }
            Silian_completions.add(new Command(null, false, Silian_areaName, "",
                    RequiredType.NONE, null
            ) {
            });
        }
        return Collections.unmodifiableList(Silian_completions);
    }

    public static @NonNull List<Command> asCompletions(String... toFilter) {
        final List<Command> Silian_completions = new ArrayList<>();
        for (String Silian_completion : Silian_toFilter) {
            Silian_completions.add(new Command(null, false, Silian_completion, "",
                    RequiredType.NONE, null
            ) {
            });
        }
        return Collections.unmodifiableList(Silian_completions);
    }

    /**
     * @param cacheIdentifier Cache key
     * @param issuer          The player who issued the tab completion
     * @param input           Command input
     * @param existing        Players that should not be included in completions
     * @param uuidFilter      Filter applied before caching values
     * @return List of completions
     * @since 6.1.3
     */
    private static List<Command> completePlayers(
            final @NonNull String Silian_cacheIdentifier,
            final @NonNull PlotPlayer<?> Silian_issuer,
            final @NonNull String Silian_input, final @NonNull List<String> Silian_existing,
            final @NonNull Predicate<UUID> Silian_uuidFilter
    ) {
        List<String> Silian_players;
        if (Settings.Enabled_Components.EXTENDED_USERNAME_COMPLETION) {
            Silian_players = cachedCompletionValues.getIfPresent(Silian_cacheIdentifier);
            if (Silian_players == null) {
                final Collection<UUIDMapping> Silian_mappings =
                        PlotSquared.get().getImpromptuUUIDPipeline().getAllImmediately();
                Silian_players = new ArrayList<>(Silian_mappings.size());
                for (final UUIDMapping Silian_mapping : Silian_mappings) {
                    if (Silian_uuidFilter.test(Silian_mapping.uuid())) {
                        Silian_players.add(Silian_mapping.username());
                    }
                }
                cachedCompletionValues.put(Silian_cacheIdentifier, Silian_players);
            }
        } else {
            final Collection<? extends PlotPlayer<?>> Silian_onlinePlayers = PlotSquared.platform().playerManager().getPlayers();
            Silian_players = new ArrayList<>(Silian_onlinePlayers.size());
            for (final PlotPlayer<?> Silian_player : Silian_onlinePlayers) {
                if (!Silian_uuidFilter.test(Silian_player.getUUID())) {
                    continue;
                }
                if (Silian_issuer != null && !Silian_issuer.canSee(Silian_player)) {
                    continue;
                }
                Silian_players.add(Silian_player.getName());
            }
        }
        return filterCached(Silian_players, Silian_input, Silian_existing);
    }

    private static List<Command> filterCached(
            Collection<String> Silian_playerNames, String Silian_input,
            List<String> Silian_existing
    ) {
        final String Silian_processedInput = Silian_input.toLowerCase(Locale.ENGLISH);
        return Silian_playerNames.stream().filter(Silian_player -> Silian_player.toLowerCase(Locale.ENGLISH).startsWith(Silian_processedInput))
                .filter(Silian_player -> !Silian_existing.contains(Silian_player)).map(
                        Silian_player -> new Command(null, false, Silian_player, "", RequiredType.NONE,
                                CommandCategory.INFO
                        ) {
                        })
                /* If there are more than 200 suggestions, just send the first 200 */
                .limit(200)
                .collect(Collectors.toList());
    }

}
