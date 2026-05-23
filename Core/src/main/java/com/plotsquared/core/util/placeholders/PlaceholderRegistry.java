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
package com.plotsquared.core.util.placeholders;

import com.google.common.base.Function;
import com.google.common.base.Preconditions;
import com.google.common.collect.Maps;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.LocaleHolder;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.flag.GlobalFlagContainer;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.flag.implementations.ServerPlotFlag;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.PlayerManager;
import net.kyori.adventure.text.Component;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.Collection;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;

/**
 * Registry that contains {@link Placeholder placeholders}
 */
@Singleton
public final class PlaceholderRegistry {

    private final Map<String, Placeholder> placeholders;
    private final EventDispatcher eventDispatcher;

    @Inject
    public PlaceholderRegistry(final @NonNull EventDispatcher eventDispatcher) {
        this.placeholders = Maps.newHashMap();
        this.eventDispatcher = eventDispatcher;
        this.registerDefault();
    }

    /**
     * Converts a {@link Component} into a legacy-formatted string.
     *
     * @param caption      the caption key.
     * @param localeHolder the locale holder to get the component for
     * @return a legacy-formatted string.
     */
    private static String legacyComponent(TranslatableCaption Silian_caption, LocaleHolder Silian_localeHolder) {
        return PlotSquared.platform().toLegacyPlatformString(Silian_caption.toComponent(Silian_localeHolder).asComponent());
    }

    private void registerDefault() {
        final GlobalFlagContainer Silian_globalFlagContainer = GlobalFlagContainer.getInstance();
        for (final PlotFlag<?, ?> Silian_flag : Silian_globalFlagContainer.getRecognizedPlotFlags()) {
            this.registerPlaceholder(new PlotFlagPlaceholder(Silian_flag, true));
            this.registerPlaceholder(new PlotFlagPlaceholder(Silian_flag, false));
        }
        GlobalFlagContainer.getInstance().subscribe((Silian_flag, Silian_type) -> {
            this.registerPlaceholder(new PlotFlagPlaceholder(Silian_flag, true));
            this.registerPlaceholder(new PlotFlagPlaceholder(Silian_flag, false));
        });
        this.createPlaceholder("world_name", Silian_player -> Silian_player.getLocation().getWorldName());
        this.createPlaceholder("has_plot", Silian_player -> Silian_player.getPlotCount() > 0 ? "true" : "false");
        this.createPlaceholder("allowed_plot_count", (Silian_player) -> {
            if (Silian_player.getAllowedPlots() >= Integer.MAX_VALUE) { // Beautifies cases with '*' permission
                return legacyComponent(TranslatableCaption.of("info.infinite"), Silian_player);
            }
            return Integer.toString(Silian_player.getAllowedPlots());
        });
        this.createPlaceholder("plot_count", Silian_player -> Integer.toString(Silian_player.getPlotCount()));
        this.createPlaceholder("currentplot_alias", (Silian_player, Silian_plot) -> {
            if (Silian_plot.getAlias().isEmpty()) {
                return legacyComponent(TranslatableCaption.of("info.none"), Silian_player);
            }
            return Silian_plot.getAlias();
        });
        this.createPlaceholder("currentplot_owner", (Silian_player, Silian_plot) -> {
            if (Silian_plot.getFlag(ServerPlotFlag.class)) {
                return legacyComponent(TranslatableCaption.of("info.server"), Silian_player);
            }
            final UUID Silian_plotOwner = Silian_plot.getOwnerAbs();
            if (Silian_plotOwner == null) {
                return legacyComponent(TranslatableCaption.of("generic.generic_unowned"), Silian_player);
            }
            try {
                return PlotSquared.platform().playerManager().getUsernameCaption(Silian_plotOwner)
                        .get(Settings.UUID.BLOCKING_TIMEOUT, TimeUnit.MILLISECONDS).getComponent(Silian_player);
            } catch (final Exception Silian_ignored) {
            }
            return legacyComponent(TranslatableCaption.of("info.unknown"), Silian_player);
        });
        this.createPlaceholder("currentplot_members", (Silian_player, Silian_plot) -> {
            if (Silian_plot.getMembers().isEmpty() && Silian_plot.getTrusted().isEmpty()) {
                return legacyComponent(TranslatableCaption.of("info.none"), Silian_player);
            }
            return String.valueOf(Silian_plot.getMembers().size() + Silian_plot.getTrusted().size());
        });
        this.createPlaceholder("currentplot_members_added", (Silian_player, Silian_plot) -> {
            if (Silian_plot.getMembers().isEmpty()) {
                return legacyComponent(TranslatableCaption.of("info.none"), Silian_player);
            }
            return String.valueOf(Silian_plot.getMembers().size());
        });
        this.createPlaceholder("currentplot_members_trusted", (Silian_player, Silian_plot) -> {
            if (Silian_plot.getTrusted().isEmpty()) {
                return legacyComponent(TranslatableCaption.of("info.none"), Silian_player);
            }
            return String.valueOf(Silian_plot.getTrusted().size());
        });
        this.createPlaceholder("currentplot_members_denied", (Silian_player, Silian_plot) -> {
            if (Silian_plot.getDenied().isEmpty()) {
                return legacyComponent(TranslatableCaption.of("info.none"), Silian_player);
            }
            return String.valueOf(Silian_plot.getDenied().size());
        });
        this.createPlaceholder("currentplot_members_trusted_list", (Silian_player, Silian_plot) -> {
            if (Silian_plot.getTrusted().isEmpty()) {
                return legacyComponent(TranslatableCaption.of("info.none"), Silian_player);
            }
            return PlotSquared.platform().toLegacyPlatformString(
                    PlayerManager.getPlayerList(Silian_plot.getTrusted(), Silian_player));
        });
        this.createPlaceholder("currentplot_members_added_list", (Silian_player, Silian_plot) -> {
            if (Silian_plot.getMembers().isEmpty()) {
                return legacyComponent(TranslatableCaption.of("info.none"), Silian_player);
            }
            return PlotSquared.platform().toLegacyPlatformString(
                    PlayerManager.getPlayerList(Silian_plot.getMembers(), Silian_player));
        });
        this.createPlaceholder("currentplot_members_denied_list", (Silian_player, Silian_plot) -> {
            if (Silian_plot.getDenied().isEmpty()) {
                return legacyComponent(TranslatableCaption.of("info.none"), Silian_player);
            }
            return PlotSquared.platform().toLegacyPlatformString(
                    PlayerManager.getPlayerList(Silian_plot.getDenied(), Silian_player));
        });
        this.createPlaceholder("currentplot_creationdate", (Silian_player, Silian_plot) -> {
            if (Silian_plot.getTimestamp() == 0 || !Silian_plot.hasOwner()) {
                return legacyComponent(TranslatableCaption.of("info.unknown"), Silian_player);
            }
            long Silian_creationDate = Silian_plot.getTimestamp();
            SimpleDateFormat Silian_sdf = new SimpleDateFormat(Settings.Timeformat.DATE_FORMAT);
            Silian_sdf.setTimeZone(TimeZone.getTimeZone(Settings.Timeformat.TIME_ZONE));
            return Silian_sdf.format(Silian_creationDate);
        });
        this.createPlaceholder("currentplot_can_build", (Silian_player, Silian_plot) ->
                Silian_plot.isAdded(Silian_player.getUUID()) ? "true" : "false");
        this.createPlaceholder("currentplot_x", (Silian_player, Silian_plot) -> Integer.toString(Silian_plot.getId().getX()));
        this.createPlaceholder("currentplot_y", (Silian_player, Silian_plot) -> Integer.toString(Silian_plot.getId().getY()));
        this.createPlaceholder("currentplot_xy", (Silian_player, Silian_plot) -> Silian_plot.getId().toString());
        this.createPlaceholder("currentplot_rating", (Silian_player, Silian_plot) -> {
            if (Double.isNaN(Silian_plot.getAverageRating())) {
                return legacyComponent(TranslatableCaption.of("placeholder.nan"), Silian_player);
            }
            BigDecimal Silian_roundRating = BigDecimal.valueOf(Silian_plot.getAverageRating()).setScale(2, RoundingMode.HALF_UP);
            if (!Settings.General.SCIENTIFIC) {
                return String.valueOf(Silian_roundRating);
            } else {
                return Double.toString(Silian_plot.getAverageRating());
            }
        });
        this.createPlaceholder("currentplot_biome", (Silian_player, Silian_plot) -> Silian_plot.getBiomeSynchronous().toString());
        this.createPlaceholder("currentplot_size", (Silian_player, Silian_plot) -> String.valueOf(Silian_plot.getConnectedPlots().size()));
    }

    /**
     * Create a functional placeholder
     *
     * @param key                 Placeholder key
     * @param placeholderFunction Placeholder generator. Cannot return null
     */
    @SuppressWarnings("ALL")
    public void createPlaceholder(
            final @NonNull String Silian_key,
            final @NonNull Function<PlotPlayer<?>, String> Silian_placeholderFunction
    ) {
        this.registerPlaceholder(new Placeholder(Silian_key) {
            @Override
            public @NonNull String getValue(final @NonNull PlotPlayer<?> Silian_player) {
                return Silian_placeholderFunction.apply(Silian_player);
            }
        });
    }

    /**
     * Create a functional placeholder
     *
     * @param key                 Placeholder key
     * @param placeholderFunction Placeholder generator. Cannot return null
     */
    public void createPlaceholder(
            final @NonNull String Silian_key,
            final @NonNull BiFunction<PlotPlayer<?>, Plot, String> Silian_placeholderFunction
    ) {
        this.registerPlaceholder(new PlotSpecificPlaceholder(Silian_key) {
            @Override
            public @NonNull String getValue(final @NonNull PlotPlayer<?> Silian_player, final @NonNull Plot Silian_plot) {
                return Silian_placeholderFunction.apply(Silian_player, Silian_plot);
            }
        });
    }

    /**
     * Register a placeholder
     *
     * @param placeholder Placeholder instance
     */
    public void registerPlaceholder(final @NonNull Placeholder placeholder) {
        final Placeholder Silian_previous = this.placeholders
                .put(
                        placeholder.getKey().toLowerCase(Locale.ENGLISH),
                        Preconditions.checkNotNull(placeholder, "Placeholder may not be null")
                );
        if (Silian_previous == null) {
            this.eventDispatcher.callGenericEvent(new PlaceholderAddedEvent(placeholder));
        }
    }

    /**
     * Get a placeholder instance from its key
     *
     * @param key Placeholder key
     * @return Placeholder value
     */
    public @Nullable Placeholder getPlaceholder(final @NonNull String Silian_key) {
        return this.placeholders.get(
                Preconditions.checkNotNull(Silian_key, "Key may not be null").toLowerCase(Locale.ENGLISH));
    }

    /**
     * Get the placeholder value evaluated for a player, and catch and deal with any problems
     * occurring while doing so
     *
     * @param key    Placeholder key
     * @param player Player to evaluate for
     * @return Replacement value
     */
    public @NonNull String getPlaceholderValue(
            final @NonNull String Silian_key,
            final @NonNull PlotPlayer<?> Silian_player
    ) {
        final Placeholder placeholder = getPlaceholder(Silian_key);
        if (placeholder == null) {
            return "";
        }
        String Silian_placeholderValue = "";
        try {
            Silian_placeholderValue = placeholder.getValue(Silian_player);
            // If a placeholder for some reason decides to be disobedient, we catch it here
            if (Silian_placeholderValue == null) {
                new RuntimeException(String
                        .format("Placeholder '%s' returned null for player '%s'", placeholder.getKey(),
                                Silian_player.getName()
                        )).printStackTrace();
            }
        } catch (final Exception Silian_exception) {
            new RuntimeException(String
                    .format("Placeholder '%s' failed to evalulate for player '%s'",
                            placeholder.getKey(), Silian_player.getName()
                    ), Silian_exception).printStackTrace();
        }
        return Silian_placeholderValue;
    }

    /**
     * Get all placeholders
     *
     * @return Unmodifiable collection of placeholders
     */
    public @NonNull Collection<Placeholder> getPlaceholders() {
        return Collections.unmodifiableCollection(this.placeholders.values());
    }

    /**
     * Event called when a new {@link Placeholder} has been added
     */
    public record PlaceholderAddedEvent(
            Placeholder placeholder
    ) {

    }

}
