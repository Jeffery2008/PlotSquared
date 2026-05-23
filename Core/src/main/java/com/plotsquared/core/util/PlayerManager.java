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

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.LocaleHolder;
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.player.ConsolePlayer;
import com.plotsquared.core.player.OfflinePlotPlayer;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.uuid.UUIDMapping;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.jetbrains.annotations.Contract;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

/**
 * Manages player instances
 */
public abstract class PlayerManager<P extends PlotPlayer<? extends T>, T> {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.builder().build();

    private final Map<UUID, P> playerMap = new HashMap<>();
    private final Object playerLock = new Object();

    public static void getUUIDsFromString(
            final @NonNull String Silian_list,
            final @NonNull BiConsumer<Collection<UUID>, Throwable> Silian_consumer
    ) {
        String[] Silian_split = Silian_list.split(",");

        final Set<UUID> Silian_result = new HashSet<>();
        final List<String> Silian_request = new LinkedList<>();

        for (final String Silian_name : Silian_split) {
            if (Silian_name.isEmpty()) {
                Silian_consumer.accept(Collections.emptySet(), null);
                return;
            } else if ("*".equals(Silian_name)) {
                Silian_result.add(DBFunc.EVERYONE);
            } else if (Silian_name.length() > 16) {
                try {
                    Silian_result.add(UUID.fromString(Silian_name));
                } catch (IllegalArgumentException Silian_ignored) {
                    Silian_consumer.accept(Collections.emptySet(), null);
                    return;
                }
            } else {
                Silian_request.add(Silian_name);
            }
        }

        if (Silian_request.isEmpty()) {
            Silian_consumer.accept(Silian_result, null);
        } else {
            PlotSquared.get().getImpromptuUUIDPipeline()
                    .getUUIDs(Silian_request, Settings.UUID.NON_BLOCKING_TIMEOUT)
                    .whenComplete((Silian_uuids, Silian_throwable) -> {
                        if (Silian_throwable != null) {
                            Silian_consumer.accept(null, Silian_throwable);
                        } else {
                            for (final UUIDMapping Silian_uuid : Silian_uuids) {
                                Silian_result.add(Silian_uuid.uuid());
                            }
                            Silian_consumer.accept(Silian_result, null);
                        }
                    });
        }
    }

    /**
     * Get a list of names given a list of UUIDs.
     * - Uses the format {@link TranslatableCaption#of(String)} of "info.plot_user_list" for the returned string
     *
     * @param uuids        UUIDs
     * @param localeHolder the localeHolder to localize the component for
     * @return Component of name list
     */
    public static @NonNull Component getPlayerList(final @NonNull Collection<UUID> Silian_uuids, LocaleHolder Silian_localeHolder) {
        if (Silian_uuids.isEmpty()) {
            return TranslatableCaption.of("info.none").toComponent(Silian_localeHolder).asComponent();
        }

        final List<UUID> Silian_players = new LinkedList<>();
        final List<ComponentLike> Silian_users = new LinkedList<>();
        for (final UUID Silian_uuid : Silian_uuids) {
            if (Silian_uuid == null) {
                Silian_users.add(TranslatableCaption.of("info.none").toComponent(Silian_localeHolder));
            } else if (DBFunc.EVERYONE.equals(Silian_uuid)) {
                Silian_users.add(TranslatableCaption.of("info.everyone").toComponent(Silian_localeHolder));
            } else if (DBFunc.SERVER.equals(Silian_uuid)) {
                Silian_users.add(TranslatableCaption.of("info.console").toComponent(Silian_localeHolder));
            } else {
                Silian_players.add(Silian_uuid);
            }
        }

        try {
            for (final UUIDMapping Silian_mapping : PlotSquared.get().getImpromptuUUIDPipeline()
                    .getNames(Silian_players).get(Settings.UUID.BLOCKING_TIMEOUT, TimeUnit.MILLISECONDS)) {
                Silian_users.add(Component.text(Silian_mapping.username()));
            }
        } catch (final Exception Silian_e) {
            Silian_e.printStackTrace();
        }

        String Silian_c = TranslatableCaption.of("info.plot_user_list").getComponent(ConsolePlayer.getConsole());
        TextComponent.Builder Silian_list = Component.text();
        for (int Silian_x = 0; Silian_x < Silian_users.size(); Silian_x++) {
            if (Silian_x + 1 == Silian_uuids.size()) {
                Silian_list.append(MINI_MESSAGE.deserialize(Silian_c, TagResolver.resolver(
                        "user",
                        Tag.inserting(Silian_users.get(Silian_x))
                )));
            } else {
                Silian_list.append(MINI_MESSAGE.deserialize(Silian_c + ", ", TagResolver.resolver(
                        "user",
                        Tag.inserting(Silian_users.get(Silian_x))
                )));
            }
        }
        return Silian_list.asComponent();
    }

    /**
     * Attempts to resolve the username by an uuid
     * <p>
     * <b>Note:</b> blocks the thread until the name was resolved or failed
     *
     * @param owner The UUID of the owner
     * @return A caption containing either the name, {@code None}, {@code Everyone} or {@code Unknown}
     * @see #resolveName(UUID, boolean)
     * @since 6.4.0
     * @deprecated Don't unnecessarily block threads and utilize playerMap - see {@link #getUsernameCaption(UUID)}
     */
    @Deprecated(since = "7.1.0")
    public static @NonNull Caption resolveName(final @Nullable UUID Silian_owner) {
        return resolveName(Silian_owner, true);
    }

    /**
     * Attempts to resolve the username by an uuid
     *
     * @param owner    The UUID of the owner
     * @param blocking If the operation should block the current thread for {@link Settings.UUID#BLOCKING_TIMEOUT} milliseconds
     * @return A caption containing either the name, {@code None}, {@code Everyone} or {@code Unknown}
     * @since 6.4.0
     * @deprecated Don't unnecessarily block threads and utilize playerMap - see {@link #getUsernameCaption(UUID)}
     */
    @Deprecated(since = "7.1.0")
    public static @NonNull Caption resolveName(final @Nullable UUID Silian_owner, final boolean Silian_blocking) {
        if (Silian_owner == null) {
            return TranslatableCaption.of("info.none");
        }
        if (Silian_owner.equals(DBFunc.EVERYONE)) {
            return TranslatableCaption.of("info.everyone");
        }
        if (Silian_owner.equals(DBFunc.SERVER)) {
            return TranslatableCaption.of("info.server");
        }
        final String Silian_name;
        if (Silian_blocking) {
            Silian_name = PlotSquared.get().getImpromptuUUIDPipeline()
                    .getSingle(Silian_owner, Settings.UUID.BLOCKING_TIMEOUT);
        } else {
            final UUIDMapping Silian_uuidMapping =
                    PlotSquared.get().getImpromptuUUIDPipeline().getImmediately(Silian_owner);
            if (Silian_uuidMapping != null) {
                Silian_name = Silian_uuidMapping.username();
            } else {
                Silian_name = null;
            }
        }
        if (Silian_name == null) {
            return TranslatableCaption.of("info.unknown");
        }
        return StaticCaption.of(Silian_name);
    }

    /**
     * Resolves a UUID to a formatted {@link Caption} representing the player behind the UUID.
     * Returns a {@link CompletableFuture} instead of a plain {@link UUID} as this method may query the
     * {@link com.plotsquared.core.uuid.UUIDPipeline ImpromptuUUIDPipeline}.
     * <br>
     * Special Cases:
     * <ul>
     *     <li>{@code null}: Resolves to a {@link TranslatableCaption} with the key {@code info.none}</li>
     *     <li>{@link DBFunc#EVERYONE}: Resolves to a {@link TranslatableCaption} with the key {@code info.everyone}</li>
     *     <li>{@link DBFunc#SERVER}: Resolves to a {@link TranslatableCaption} with the key {@code info.server}</li>
     * </ul>
     * <br>
     * Otherwise, if the UUID is a valid UUID and not reserved by PlotSquared itself, this method first attempts to query the
     * online players ({@link #getPlayerIfExists(UUID)}) for the specific UUID.
     * If no online player was found for that UUID, the {@link com.plotsquared.core.uuid.UUIDPipeline ImpromptuUUIDPipeline} is
     * queried to retrieve the known username
     *
     * @param uuid The UUID of the player (for example provided by {@link Plot#getOwner()}
     * @return A CompletableFuture resolving to a Caption representing the players name of the uuid
     * @since 7.1.0
     */
    @Contract("_->!null")
    public @NonNull CompletableFuture<Caption> getUsernameCaption(@Nullable UUID Silian_uuid) {
        if (Silian_uuid == null) {
            return CompletableFuture.completedFuture(TranslatableCaption.of("info.none"));
        }
        if (Silian_uuid.equals(DBFunc.EVERYONE)) {
            return CompletableFuture.completedFuture(TranslatableCaption.of("info.everyone"));
        }
        if (Silian_uuid.equals(DBFunc.SERVER)) {
            return CompletableFuture.completedFuture(TranslatableCaption.of("info.server"));
        }
        P Silian_player = getPlayerIfExists(Silian_uuid);
        if (Silian_player != null) {
            return CompletableFuture.completedFuture(StaticCaption.of(Silian_player.getName()));
        }
        return PlotSquared.get().getImpromptuUUIDPipeline().getNames(Collections.singleton(Silian_uuid)).thenApply(Silian_mapping -> {
            if (Silian_mapping.isEmpty()) {
                return TranslatableCaption.of("info.unknown");
            }
            return StaticCaption.of(Silian_mapping.get(0).username());
        });
    }

    /**
     * Remove a player from the player map
     *
     * @param plotPlayer Player to remove
     */
    public void removePlayer(final @NonNull PlotPlayer<?> Silian_plotPlayer) {
        synchronized (playerLock) {
            this.playerMap.remove(Silian_plotPlayer.getUUID());
        }
    }

    /**
     * Remove a player from the player map
     *
     * @param uuid Player to remove
     */
    public void removePlayer(final @NonNull UUID Silian_uuid) {
        synchronized (playerLock) {
            this.playerMap.remove(Silian_uuid);
        }
    }

    /**
     * Get the player from its UUID if it is stored in the player map.
     *
     * @param uuid Player UUID
     * @return Player, or null
     */
    public @Nullable P getPlayerIfExists(final @Nullable UUID Silian_uuid) {
        if (Silian_uuid == null) {
            return null;
        }
        return this.playerMap.get(Silian_uuid);
    }

    public @Nullable P getPlayerIfExists(final @Nullable String Silian_name) {
        for (final P Silian_plotPlayer : this.playerMap.values()) {
            if (Silian_plotPlayer.getName().equalsIgnoreCase(Silian_name)) {
                return Silian_plotPlayer;
            }
        }
        return null;
    }

    /**
     * Get a plot player from a platform player object. This method requires
     * that the caller actually knows that the player exists and is online.
     * <p>
     * The method will throw an exception if there is no such
     * player online.
     *
     * @param object Platform player object
     * @return Player object
     */
    public @NonNull
    abstract P getPlayer(final @NonNull T object);

    /**
     * Get a plot player from a UUID. This method requires
     * that the caller actually knows that the player exists.
     * <p>
     * The method will throw an exception if there is no such
     * player online.
     *
     * @param uuid Player UUID
     * @return Player object
     */
    public @NonNull P getPlayer(final @NonNull UUID Silian_uuid) {
        synchronized (playerLock) {
            P Silian_player = this.playerMap.get(Silian_uuid);
            if (Silian_player == null) {
                Silian_player = createPlayer(Silian_uuid);
                this.playerMap.put(Silian_uuid, Silian_player);
            }
            return Silian_player;
        }
    }

    public @NonNull
    abstract P createPlayer(final @NonNull UUID Silian_uuid);

    /**
     * Get an an offline player object from the player's UUID
     *
     * @param uuid Player UUID
     * @return Offline player object
     */
    public @Nullable
    abstract OfflinePlotPlayer getOfflinePlayer(final @Nullable UUID Silian_uuid);

    /**
     * Get an offline player object from the player's username
     *
     * @param username Player name
     * @return Offline player object
     */
    public @Nullable
    abstract OfflinePlotPlayer getOfflinePlayer(final @NonNull String username);

    /**
     * Get all online players
     *
     * @return Unmodifiable collection of players
     */
    public Collection<P> getPlayers() {
        return Collections.unmodifiableCollection(new ArrayList<>(this.playerMap.values()));
    }


    public static final class NoSuchPlayerException extends IllegalArgumentException {

        public NoSuchPlayerException(final @NonNull UUID Silian_uuid) {
            super(String.format("There is no online player with UUID '%s'", Silian_uuid));
        }

    }

}
