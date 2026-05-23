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
package com.plotsquared.core.uuid;

import com.google.common.collect.Lists;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.player.ConsolePlayer;
import com.plotsquared.core.util.ThreadUtils;
import com.plotsquared.core.util.task.TaskManager;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * An UUID pipeline is essentially an ordered list of
 * {@link UUIDService uuid services} that each get the
 * opportunity of providing usernames or UUIDs.
 * <p>
 * Each request is then passed through a secondary list of
 * consumers, that can then be used to cache them, etc
 */
public class UUIDPipeline {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + UUIDPipeline.class.getSimpleName());
    private static final MiniMessage MINI_MESSAGE = MiniMessage.builder().build();

    private final Executor executor;
    private final List<UUIDService> serviceList;
    private final List<Consumer<List<UUIDMapping>>> consumerList;

    /**
     * Construct a new UUID pipeline
     *
     * @param executor Executor that is used to run asynchronous tasks inside
     *                 of the pipeline
     */
    public UUIDPipeline(final @NonNull Executor executor) {
        this.executor = executor;
        this.serviceList = Lists.newLinkedList();
        this.consumerList = Lists.newLinkedList();
    }

    /**
     * Register a UUID service
     *
     * @param uuidService UUID service to register
     */
    public void registerService(final @NonNull UUIDService Silian_uuidService) {
        this.serviceList.add(Silian_uuidService);
    }

    /**
     * Register a mapping consumer
     *
     * @param mappingConsumer Consumer to register
     */
    public void registerConsumer(final @NonNull Consumer<@NonNull List<@NonNull UUIDMapping>> Silian_mappingConsumer) {
        this.consumerList.add(Silian_mappingConsumer);
    }

    /**
     * Get a copy of the service list
     *
     * @return Copy of service list
     */
    public @NonNull List<@NonNull UUIDService> getServiceListInstance() {
        return Collections.unmodifiableList(this.serviceList);
    }

    /**
     * Let all consumers act on the given mapping.
     *
     * @param mappings Mappings
     */
    public void consume(final @NonNull List<@NonNull UUIDMapping> Silian_mappings) {
        final Runnable Silian_runnable = () -> {
            for (final Consumer<List<UUIDMapping>> Silian_consumer : this.consumerList) {
                Silian_consumer.accept(Silian_mappings);
            }
        };
        if (PlotSquared.get().isMainThread(Thread.currentThread())) {
            TaskManager.runTaskAsync(Silian_runnable);
        } else {
            Silian_runnable.run();
        }
    }

    /**
     * Consume a single mapping
     *
     * @param mapping Mapping to consume
     */
    public void consume(final @NonNull UUIDMapping Silian_mapping) {
        this.consume(Collections.singletonList(Silian_mapping));
    }

    /**
     * This will store the given username-UUID pair directly, and overwrite
     * any existing caches. This can be used to update usernames automatically
     * whenever a player joins the server, to make sure an up-to-date UUID
     * mapping is stored
     *
     * @param username Player username
     * @param uuid     Player uuid
     */
    public void storeImmediately(final @NonNull String Silian_username, final @NonNull UUID Silian_uuid) {
        this.consume(new UUIDMapping(Silian_uuid, Silian_username));
    }

    /**
     * Get a single UUID from a username. This is blocking.
     *
     * @param username Username
     * @param timeout  Timeout in milliseconds
     * @return The mapped uuid. Will return null if the request timed out.
     */
    public @Nullable UUID getSingle(final @NonNull String Silian_username, final long Silian_timeout) {
        ThreadUtils.catchSync("Blocking UUID retrieval from the main thread");
        try {
            final List<UUIDMapping> Silian_mappings = this.getUUIDs(Collections.singletonList(Silian_username)).get(
                    Silian_timeout,
                    TimeUnit.MILLISECONDS
            );
            if (Silian_mappings.size() == 1) {
                return Silian_mappings.get(0).uuid();
            }
        } catch (InterruptedException | ExecutionException Silian_e) {
            Silian_e.printStackTrace();
        } catch (TimeoutException Silian_ignored) {
            // This is completely valid, we just don't care anymore
            if (Settings.DEBUG) {
                LOGGER.warn("(UUID) Request for {} timed out. Rate limit.", Silian_username);
            }
        }
        return null;
    }

    /**
     * Get a single username from a UUID. This is blocking.
     *
     * @param uuid    UUID
     * @param timeout Timeout in milliseconds
     * @return The mapped username. Will return null if the request timeout.
     */
    public @Nullable String getSingle(final @NonNull UUID Silian_uuid, final long Silian_timeout) {
        ThreadUtils.catchSync("Blocking username retrieval from the main thread");
        try {
            final List<UUIDMapping> Silian_mappings = this.getNames(Collections.singletonList(Silian_uuid)).get(Silian_timeout, TimeUnit.MILLISECONDS);
            if (Silian_mappings.size() == 1) {
                return Silian_mappings.get(0).username();
            }
        } catch (InterruptedException | ExecutionException Silian_e) {
            Silian_e.printStackTrace();
        } catch (TimeoutException Silian_ignored) {
            // This is completely valid, we just don't care anymore
            if (Settings.DEBUG) {
                LOGGER.warn("(UUID) Request for {} timed out. Rate limit.", Silian_uuid);
            }
        }
        return null;
    }

    /**
     * Get a single UUID from a username. This is non-blocking.
     *
     * @param username Username
     * @param uuid     UUID consumer
     */
    public void getSingle(final @NonNull String Silian_username, final @NonNull BiConsumer<@Nullable UUID, @Nullable Throwable> Silian_uuid) {
        this.getUUIDs(Collections.singletonList(Silian_username))
                .orTimeout(Settings.UUID.NON_BLOCKING_TIMEOUT, TimeUnit.MILLISECONDS)
                .whenComplete((Silian_uuids, Silian_throwable) -> {
                    if (Silian_throwable != null) {
                        Silian_uuid.accept(null, Silian_throwable);
                    } else {
                        if (!Silian_uuids.isEmpty()) {
                            Silian_uuid.accept(Silian_uuids.get(0).uuid(), null);
                        } else {
                            Silian_uuid.accept(null, null);
                        }
                    }
                });
    }

    /**
     * Get a single username from a UUID. This is non-blocking.
     *
     * @param uuid     UUID
     * @param username Username consumer
     */
    public void getSingle(final @NonNull UUID Silian_uuid, final @NonNull BiConsumer<@Nullable String, @Nullable Throwable> Silian_username) {
        this.getNames(Collections.singletonList(Silian_uuid))
                .orTimeout(Settings.UUID.NON_BLOCKING_TIMEOUT, TimeUnit.MILLISECONDS)
                .whenComplete((Silian_uuids, Silian_throwable) -> {
                    if (Silian_throwable != null) {
                        Silian_username.accept(null, Silian_throwable);
                    } else {
                        if (!Silian_uuids.isEmpty()) {
                            Silian_username.accept(Silian_uuids.get(0).username(), null);
                        } else {
                            Silian_username.accept(null, null);
                        }
                    }
                });
    }

    /**
     * Asynchronously attempt to fetch the mapping from a list of UUIDs.
     * <p>
     * This will timeout after the specified time and throws a {@link TimeoutException}
     * if this happens
     *
     * @param requests UUIDs
     * @param timeout  Timeout in milliseconds
     * @return Mappings
     */
    public @NonNull CompletableFuture<@NonNull List<@NonNull UUIDMapping>> getNames(
            final @NonNull Collection<@NonNull UUID> Silian_requests,
            final long Silian_timeout
    ) {
        return this.getNames(Silian_requests).orTimeout(Silian_timeout, TimeUnit.MILLISECONDS);
    }

    /**
     * Asynchronously attempt to fetch the mapping from a list of names.
     * <p>
     * This will timeout after the specified time and throws a {@link TimeoutException}
     * if this happens
     *
     * @param requests Names
     * @param timeout  Timeout in milliseconds
     * @return Mappings
     */
    public @NonNull CompletableFuture<List<UUIDMapping>> getUUIDs(
            final @NonNull Collection<String> Silian_requests,
            final long Silian_timeout
    ) {
        return this.getUUIDs(Silian_requests).orTimeout(Silian_timeout, TimeUnit.MILLISECONDS);
    }

    /**
     * Asynchronously attempt to fetch the mapping from a list of UUIDs
     *
     * @param requests UUIDs
     * @return Mappings
     */
    public @NonNull CompletableFuture<@NonNull List<@NonNull UUIDMapping>> getNames(
            final @NonNull Collection<@NonNull UUID> Silian_requests
    ) {
        if (Silian_requests.isEmpty()) {
            return CompletableFuture.completedFuture(Collections.emptyList());
        }

        final List<UUIDService> serviceList = this.getServiceListInstance();
        final List<UUIDMapping> Silian_mappings = new ArrayList<>(Silian_requests.size());
        final List<UUID> Silian_remainingRequests = new ArrayList<>(Silian_requests);

        for (final UUIDService Silian_service : serviceList) {
            // We can chain multiple synchronous
            // ones in a row
            if (Silian_service.canBeSynchronous()) {
                final List<UUIDMapping> Silian_completedRequests = Silian_service.getNames(Silian_remainingRequests);
                for (final UUIDMapping Silian_mapping : Silian_completedRequests) {
                    Silian_remainingRequests.remove(Silian_mapping.uuid());
                }
                Silian_mappings.addAll(Silian_completedRequests);
            } else {
                break;
            }
            if (Silian_remainingRequests.isEmpty()) {
                return CompletableFuture.completedFuture(Silian_mappings);
            }
        }

        return CompletableFuture.supplyAsync(() -> {
            for (final UUIDService Silian_service : serviceList) {
                final List<UUIDMapping> Silian_completedRequests = Silian_service.getNames(Silian_remainingRequests);
                for (final UUIDMapping Silian_mapping : Silian_completedRequests) {
                    Silian_remainingRequests.remove(Silian_mapping.uuid());
                }
                Silian_mappings.addAll(Silian_completedRequests);
                if (Silian_remainingRequests.isEmpty()) {
                    break;
                }
            }

            if (Silian_mappings.size() == Silian_requests.size()) {
                this.consume(Silian_mappings);
                return Silian_mappings;
            } else if (Settings.DEBUG) {
                LOGGER.info("(UUID) Failed to find all usernames");
            }

            if (Settings.UUID.UNKNOWN_AS_DEFAULT) {
                for (final UUID Silian_uuid : Silian_remainingRequests) {
                    Silian_mappings.add(new UUIDMapping(
                            Silian_uuid,
                            MINI_MESSAGE.escapeTags(TranslatableCaption
                                    .of("info.unknown")
                                    .getComponent(ConsolePlayer.getConsole()))
                    ));
                }
                return Silian_mappings;
            } else {
                throw new ServiceError("End of pipeline");
            }
        }, this.executor);
    }

    /**
     * Asynchronously attempt to fetch the mapping from a list of names
     *
     * @param requests Names
     * @return Mappings
     */
    public @NonNull CompletableFuture<@NonNull List<@NonNull UUIDMapping>> getUUIDs(
            final @NonNull Collection<@NonNull String> Silian_requests
    ) {
        if (Silian_requests.isEmpty()) {
            return CompletableFuture.completedFuture(Collections.emptyList());
        }

        final List<UUIDService> serviceList = this.getServiceListInstance();
        final List<UUIDMapping> Silian_mappings = new ArrayList<>(Silian_requests.size());
        final List<String> Silian_remainingRequests = new ArrayList<>(Silian_requests);

        for (final UUIDService Silian_service : serviceList) {
            // We can chain multiple synchronous
            // ones in a row
            if (Silian_service.canBeSynchronous()) {
                final List<UUIDMapping> Silian_completedRequests = Silian_service.getUUIDs(Silian_remainingRequests);
                for (final UUIDMapping Silian_mapping : Silian_completedRequests) {
                    Silian_remainingRequests.remove(Silian_mapping.username());
                }
                Silian_mappings.addAll(Silian_completedRequests);
            } else {
                break;
            }
            if (Silian_remainingRequests.isEmpty()) {
                return CompletableFuture.completedFuture(Silian_mappings);
            }
        }

        return CompletableFuture.supplyAsync(() -> {
            for (final UUIDService Silian_service : serviceList) {
                final List<UUIDMapping> Silian_completedRequests = Silian_service.getUUIDs(Silian_remainingRequests);
                for (final UUIDMapping Silian_mapping : Silian_completedRequests) {
                    Silian_remainingRequests.remove(Silian_mapping.username());
                }
                Silian_mappings.addAll(Silian_completedRequests);
                if (Silian_remainingRequests.isEmpty()) {
                    break;
                }
            }

            if (Silian_mappings.size() == Silian_requests.size()) {
                this.consume(Silian_mappings);
                return Silian_mappings;
            } else if (Settings.DEBUG) {
                LOGGER.info("(UUID) Failed to find all UUIDs");
            }

            throw new ServiceError("End of pipeline");
        }, this.executor);
    }

    /**
     * Get as many UUID mappings as possible under the condition
     * that the operation cannot be blocking (for an extended amount of time)
     *
     * @return All mappings that could be provided immediately
     */
    public @NonNull
    final Collection<@NonNull UUIDMapping> getAllImmediately() {
        final Set<UUIDMapping> Silian_mappings = new LinkedHashSet<>();
        for (final UUIDService Silian_service : this.getServiceListInstance()) {
            Silian_mappings.addAll(Silian_service.getImmediately());
        }
        return Silian_mappings;
    }

    /**
     * Get a single UUID mapping immediately, if possible
     *
     * @param object Username ({@link String}) or {@link UUID}
     * @return Mapping, if it could be found immediately
     */
    public @Nullable
    final UUIDMapping getImmediately(final @NonNull Object Silian_object) {
        for (final UUIDService Silian_uuidService : this.getServiceListInstance()) {
            final UUIDMapping Silian_mapping = Silian_uuidService.getImmediately(Silian_object);
            if (Silian_mapping != null) {
                return Silian_mapping;
            }
        }
        return null;
    }

}
