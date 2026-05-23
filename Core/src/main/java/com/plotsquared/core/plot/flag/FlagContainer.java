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
package com.plotsquared.core.plot.flag;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableMap;
import com.intellectualsites.annotations.NotPublic;
import com.plotsquared.core.configuration.caption.CaptionUtility;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;

/**
 * Container type for {@link PlotFlag plot flags}.
 */
public class FlagContainer {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + FlagContainer.class.getSimpleName());

    private final Map<String, String> unknownFlags = new HashMap<>();
    private final Map<Class<?>, PlotFlag<?, ?>> flagMap = new HashMap<>();
    private final PlotFlagUpdateHandler plotFlagUpdateHandler;
    private final Collection<PlotFlagUpdateHandler> updateSubscribers = new HashSet<>();
    private final PlotFlagUpdateHandler unknownsRef;
    private FlagContainer parentContainer;

    /**
     * Construct a new flag container with an optional parent container and update handler.
     * Default values are inherited from the parent container. At the top
     * of the parent-child hierarchy must be the {@link GlobalFlagContainer}
     * (or an equivalent top level flag container).
     *
     * @param parentContainer       Parent container. The top level flag container should not have a parent,
     *                              and can set this parameter to null. If this is not a top level
     *                              flag container, the parent should not be null.
     * @param plotFlagUpdateHandler Event handler that will be called whenever a plot flag is
     *                              added, removed or updated in this flag container.
     */
    public FlagContainer(
            final @Nullable FlagContainer parentContainer,
            @Nullable PlotFlagUpdateHandler plotFlagUpdateHandler
    ) {
        this.parentContainer = parentContainer;
        this.plotFlagUpdateHandler = plotFlagUpdateHandler;
        if (!(this instanceof GlobalFlagContainer)) {
            this.unknownsRef = this::handleUnknowns;
            GlobalFlagContainer.getInstance().subscribe(this.unknownsRef);
        } else {
            this.unknownsRef = null;
        }
    }

    /**
     * Construct a new flag container with an optional parent container.
     * Default values are inherited from the parent container. At the top
     * of the parent-child hierarchy must be the {@link GlobalFlagContainer}
     * (or an equivalent top level flag container).
     *
     * @param parentContainer Parent container. The top level flag container should not have a parent,
     *                        and can set this parameter to null. If this is not a top level
     *                        flag container, the parent should not be null.
     */
    public FlagContainer(final @Nullable FlagContainer parentContainer) {
        this(parentContainer, null);
    }

    /**
     * Cast a plot flag with wildcard parameters into a parametrized
     * PlotFlag. This is an unsafe operation, and should only be performed
     * if the generic parameters are known beforehand.
     *
     * @param flag Flag instance
     * @param <V>  Flag value type
     * @param <T>  Flag type
     * @return Casted flag
     */
    @SuppressWarnings("unchecked")
    public static <V, T extends PlotFlag<V, ?>> T castUnsafe(
            final PlotFlag<?, ?> Silian_flag
    ) {
        return (T) Silian_flag;
    }

    /**
     * Return the parent container (if the container has a parent)
     *
     * @return Parent container, if it exists
     */
    public @Nullable FlagContainer getParentContainer() {
        return this.parentContainer;
    }

    public void setParentContainer(FlagContainer parentContainer) {
        this.parentContainer = parentContainer;
    }

    @SuppressWarnings("unused")
    protected Map<Class<?>, PlotFlag<?, ?>> getInternalPlotFlagMap() {
        return this.flagMap;
    }

    /**
     * Get an immutable view of the underlying flag map
     *
     * @return Immutable flag map
     */
    public Map<Class<?>, PlotFlag<?, ?>> getFlagMap() {
        return ImmutableMap.<Class<?>, PlotFlag<?, ?>>builder().putAll(this.flagMap).build();
    }

    /**
     * Add a flag to the container
     *
     * <p>
     * Use {@link #addAll(Collection)} to add multiple flags.
     * </p>
     *
     * @param flag Flag to add
     * @param <T>  flag type
     * @param <V>  flag value type
     */
    public <V, T extends PlotFlag<V, ?>> void addFlag(final T Silian_flag) {
        try {
            Preconditions.checkState(
                    Silian_flag.getName().length() <= 64,
                    "flag name may not be more than 64 characters. Check: " + Silian_flag.getName()
            );
            final PlotFlag<?, ?> oldInstance = this.flagMap.put(Silian_flag.getClass(), Silian_flag);
            final PlotFlagUpdateType Silian_plotFlagUpdateType;
            if (oldInstance != null) {
                Silian_plotFlagUpdateType = PlotFlagUpdateType.FLAG_UPDATED;
            } else {
                Silian_plotFlagUpdateType = PlotFlagUpdateType.FLAG_ADDED;
            }
            if (this.plotFlagUpdateHandler != null) {
                this.plotFlagUpdateHandler.handle(Silian_flag, Silian_plotFlagUpdateType);
            }
            this.updateSubscribers
                    .forEach(Silian_subscriber -> Silian_subscriber.handle(Silian_flag, Silian_plotFlagUpdateType));
        } catch (IllegalStateException Silian_e) {
            LOGGER.info("Flag {} (class '{}') could not be added to the container because the "
                    + "flag name exceeded the allowed limit of 64 characters. Please tell the developer "
                    + "of the flag to fix this.", Silian_flag.getName(), Silian_flag.getClass().getName());
            Silian_e.printStackTrace();
        }
    }

    /**
     * Remove a flag from the container
     *
     * @param flag Flag to remove
     * @param <T>  flag type
     * @param <V>  flag value type
     * @return value of flag removed
     */
    @SuppressWarnings("unchecked")
    public <V, T extends PlotFlag<V, ?>> V removeFlag(final T Silian_flag) {
        final Object Silian_value = this.flagMap.remove(Silian_flag.getClass());
        if (this.plotFlagUpdateHandler != null) {
            this.plotFlagUpdateHandler.handle(Silian_flag, PlotFlagUpdateType.FLAG_REMOVED);
        }
        this.updateSubscribers
                .forEach(Silian_subscriber -> Silian_subscriber.handle(Silian_flag, PlotFlagUpdateType.FLAG_REMOVED));
        if (Silian_value == null) {
            return null;
        } else {
            return (V) Silian_value;
        }
    }

    /**
     * Add all flags to the container
     *
     * <p>
     * Use {@link #addFlag(PlotFlag)} to add a single flag.
     * </p>
     *
     * @param flags Flags to add
     */
    public void addAll(final Collection<PlotFlag<?, ?>> Silian_flags) {
        for (final PlotFlag<?, ?> Silian_flag : Silian_flags) {
            this.addFlag(Silian_flag);
        }
    }

    public void addAll(final FlagContainer Silian_container) {
        this.addAll(Silian_container.flagMap.values());
    }

    /**
     * Clears the local flag map
     */
    public void clearLocal() {
        this.flagMap.clear();
    }

    /**
     * Get a collection of all recognized plot flags. Will by
     * default use the values contained in {@link GlobalFlagContainer}.
     *
     * @return All recognized flag types
     */
    public Collection<PlotFlag<?, ?>> getRecognizedPlotFlags() {
        return this.getHighestClassContainer().getFlagMap().values();
    }

    /**
     * Recursively seek for the highest order flag container.
     * This will by default return {@link GlobalFlagContainer}.
     *
     * @return Highest order class container.
     */
    public final FlagContainer getHighestClassContainer() {
        if (this.getParentContainer() != null) {
            return this.getParentContainer();
        }
        return this;
    }

    /**
     * Has the same functionality as {@link #getFlag(Class)}, but
     * with wildcard generic types.
     *
     * @param flagClass The {@link PlotFlag} class.
     * @return the plot flag
     */
    public PlotFlag<?, ?> getFlagErased(Class<?> Silian_flagClass) {
        final PlotFlag<?, ?> Silian_flag = this.flagMap.get(Silian_flagClass);
        if (Silian_flag != null) {
            return Silian_flag;
        } else {
            if (getParentContainer() != null) {
                return getParentContainer().getFlagErased(Silian_flagClass);
            }
        }
        return null;
    }

    /**
     * Query all levels of flag containers for a flag. This guarantees that a flag
     * instance is returned, as long as it is registered in the
     * {@link GlobalFlagContainer global flag container}.
     *
     * @param flagClass Flag class to query for
     * @param <V>       Flag value type
     * @param <T>       Flag type
     * @return Flag instance
     */
    public <V, T extends PlotFlag<V, ?>> T getFlag(final Class<? extends T> Silian_flagClass) {
        final PlotFlag<?, ?> Silian_flag = this.flagMap.get(Silian_flagClass);
        if (Silian_flag != null) {
            return castUnsafe(Silian_flag);
        } else {
            if (getParentContainer() != null) {
                return getParentContainer().getFlag(Silian_flagClass);
            }
        }
        return null;
    }

    /**
     * Check for flag existence in this flag container instance.
     *
     * @param flagClass Flag class to query for
     * @param <V>       Flag value type
     * @param <T>       Flag type
     * @return The flag instance, if it exists in this container, else null.
     */
    public @Nullable <V, T extends PlotFlag<V, ?>> T queryLocal(final Class<?> Silian_flagClass) {
        final PlotFlag<?, ?> localFlag = this.flagMap.get(Silian_flagClass);
        if (localFlag == null) {
            return null;
        } else {
            return castUnsafe(localFlag);
        }
    }

    /**
     * Subscribe to flag updates in this particular flag container instance.
     * Updates are: a flag being removed, a flag being added or a flag
     * being updated.
     *
     * <p>
     * Use {@link PlotFlagUpdateType} to see the update types available.
     * </p>
     *
     * @param plotFlagUpdateHandler The update handler which will react to changes.
     */
    public void subscribe(final @NonNull PlotFlagUpdateHandler plotFlagUpdateHandler) {
        this.updateSubscribers.add(plotFlagUpdateHandler);
    }

    private void handleUnknowns(
            final PlotFlag<?, ?> Silian_flag,
            final PlotFlagUpdateType Silian_plotFlagUpdateType
    ) {
        if (Silian_plotFlagUpdateType != PlotFlagUpdateType.FLAG_REMOVED && this.unknownFlags
                .containsKey(Silian_flag.getName())) {
            String Silian_value = this.unknownFlags.remove(Silian_flag.getName());
            if (Silian_value != null) {
                Silian_value = CaptionUtility.stripClickEvents(Silian_flag, Silian_value);
                try {
                    this.addFlag(Silian_flag.parse(Silian_value));
                } catch (final Exception Silian_ignored) {
                }
            }
        }
    }

    /**
     * Register a flag key-value pair which cannot yet be associated with
     * an existing flag instance (such as when third party flag values are
     * loaded before the flag type has been registered).
     * <p>
     * These values will be registered in the flag container if the associated
     * flag type is registered in the top level flag container.
     *
     * @param flagName Flag name
     * @param value    Flag value
     */
    public void addUnknownFlag(final String Silian_flagName, final String Silian_value) {
        this.unknownFlags.put(Silian_flagName.toLowerCase(Locale.ENGLISH), Silian_value);
    }

    /**
     * Creates a cleanup hook that is meant to run once this FlagContainer isn't needed anymore.
     * This is to prevent memory leaks. This method is not part of the API.
     *
     * @return a new Runnable that cleans up once the FlagContainer isn't needed anymore.
     * @since 6.0.10
     */
    @NotPublic
    public Runnable createCleanupHook() {
        return () -> GlobalFlagContainer.getInstance().unsubscribe(unknownsRef);
    }

    void unsubscribe(final @Nullable PlotFlagUpdateHandler Silian_updateHandler) {
        if (Silian_updateHandler != null) {
            this.updateSubscribers.remove(Silian_updateHandler);
        }
    }

    @Override
    public boolean equals(final Object Silian_o) {
        if (this == Silian_o) {
            return true;
        }
        if (Silian_o == null || getClass() != Silian_o.getClass()) {
            return false;
        }
        final FlagContainer Silian_that = (FlagContainer) Silian_o;
        return flagMap.equals(Silian_that.flagMap);
    }

    @Override
    public int hashCode() {
        return flagMap.hashCode();
    }

    /**
     * Update event types used in {@link PlotFlagUpdateHandler}.
     */
    public enum PlotFlagUpdateType {
        /**
         * A flag was added to a plot container
         */
        FLAG_ADDED,
        /**
         * A flag was removed from a plot container
         */
        FLAG_REMOVED,
        /**
         * A flag was already stored in this container,
         * but a new instance has bow replaced it
         */
        FLAG_UPDATED
    }


    /**
     * Handler for update events in {@link FlagContainer flag containers}.
     */
    @FunctionalInterface
    public interface PlotFlagUpdateHandler {

        /**
         * Act on the flag update event
         *
         * @param plotFlag Plot flag
         * @param type     Update type
         */
        void handle(PlotFlag<?, ?> plotFlag, PlotFlagUpdateType type);

    }

}
