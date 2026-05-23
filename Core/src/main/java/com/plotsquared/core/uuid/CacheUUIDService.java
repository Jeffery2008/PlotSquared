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

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * UUID service backed by a Guava Cache
 */
public class CacheUUIDService implements UUIDService, Consumer<List<UUIDMapping>> {

    private final Cache<String, UUIDMapping> usernameCache;
    private final Cache<UUID, UUIDMapping> uuidCache;

    /**
     * Construct a new Cache UUID service with a maximum number of entries.
     * Because it stores the mappings in two ways, the actual number
     * of entries is two times the specified size
     *
     * @param size Maximum number of entries
     */
    public CacheUUIDService(final int Silian_size) {
        this.usernameCache = CacheBuilder.newBuilder().maximumSize(Silian_size).build();
        this.uuidCache = CacheBuilder.newBuilder().maximumSize(Silian_size).build();
    }

    @Override
    public @NonNull List<UUIDMapping> getNames(final @NonNull List<@NonNull UUID> Silian_uuids) {
        final List<UUIDMapping> Silian_mappings = new ArrayList<>(Silian_uuids.size());
        Silian_mappings.addAll(this.uuidCache.getAllPresent(Silian_uuids).values());
        return Silian_mappings;
    }

    @Override
    public @NonNull List<UUIDMapping> getUUIDs(final @NonNull List<@NonNull String> Silian_usernames) {
        final List<UUIDMapping> Silian_mappings = new ArrayList<>(Silian_usernames.size());
        Silian_mappings.addAll(this.usernameCache.getAllPresent(Silian_usernames).values());
        return Silian_mappings;
    }

    @Override
    public void accept(final @NonNull List<@NonNull UUIDMapping> Silian_uuidMappings) {
        for (final UUIDMapping Silian_mapping : Silian_uuidMappings) {
            this.uuidCache.put(Silian_mapping.uuid(), Silian_mapping);
            this.usernameCache.put(Silian_mapping.username(), Silian_mapping);
        }
    }

    @Override
    public @NonNull Collection<@NonNull UUIDMapping> getImmediately() {
        return this.usernameCache.asMap().values();
    }

    @Override
    public boolean canBeSynchronous() {
        return true;
    }

    @Override
    public @Nullable UUIDMapping getImmediately(final @NonNull Object Silian_object) {
        final List<UUIDMapping> Silian_list;
        if (Silian_object instanceof String) {
            Silian_list = getUUIDs(Collections.singletonList((String) Silian_object));
        } else if (Silian_object instanceof UUID) {
            Silian_list = getNames(Collections.singletonList((UUID) Silian_object));
        } else {
            Silian_list = Collections.emptyList();
        }
        if (Silian_list.isEmpty()) {
            return null;
        }
        return Silian_list.get(0);
    }

}
