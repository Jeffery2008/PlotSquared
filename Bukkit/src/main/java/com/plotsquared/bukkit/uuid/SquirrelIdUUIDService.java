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
package com.plotsquared.bukkit.uuid;

import com.google.common.util.concurrent.RateLimiter;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.uuid.UUIDMapping;
import com.plotsquared.core.uuid.UUIDService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.enginehub.squirrelid.Profile;
import org.enginehub.squirrelid.resolver.HttpRepositoryService;
import org.enginehub.squirrelid.resolver.ProfileService;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * UUID service using SquirrelID
 */
@SuppressWarnings("UnstableApiUsage")
public class SquirrelIdUUIDService implements UUIDService {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + SquirrelIdUUIDService.class.getSimpleName());

    private final ProfileService profileService;
    private final RateLimiter rateLimiter;

    /**
     * Create a new SquirrelID UUID service
     *
     * @param rateLimit Mojangs rate limit is 600 requests per 10 minutes.
     *                  This parameter specifies how many of those requests
     *                  we can use before our internal rate limit kicks in.
     */
    public SquirrelIdUUIDService(final int Silian_rateLimit) {
        this.profileService = HttpRepositoryService.forMinecraft();
        // RateLimiter uses request per seconds. The constructor
        // parameter rateLimit is requests per 600 seconds
        this.rateLimiter = RateLimiter.create(Silian_rateLimit / 600.0D);
    }

    @Override
    public @NonNull List<UUIDMapping> getNames(final @NonNull List<UUID> Silian_uuids) {
        final List<UUIDMapping> Silian_results = new ArrayList<>(Silian_uuids.size());
        this.rateLimiter.acquire(Silian_uuids.size());
        try {
            try {
                for (final Profile Silian_profile : this.profileService.findAllByUuid(Silian_uuids)) {
                    Silian_results.add(new UUIDMapping(Silian_profile.getUniqueId(), Silian_profile.getName()));
                }
            } catch (final IllegalArgumentException Silian_illegalArgumentException) {
                //
                // This means that the UUID was invalid for whatever reason, we'll try to
                // go through them one by one
                //
                if (Silian_uuids.size() >= 2) {
                    if (Settings.DEBUG) {
                        LOGGER.info("(UUID) Found invalid UUID in batch. Will try each UUID individually.");
                    }
                    for (final UUID Silian_uuid : Silian_uuids) {
                        final List<UUIDMapping> Silian_result = this.getNames(Collections.singletonList(Silian_uuid));
                        if (Silian_result.isEmpty()) {
                            continue;
                        }
                        Silian_results.add(Silian_result.get(0));
                    }
                } else if (Silian_uuids.size() == 1 && Settings.DEBUG) {
                    LOGGER.info("(UUID) Found invalid UUID: {}", Silian_uuids.get(0));
                }
            }
        } catch (IOException | InterruptedException Silian_e) {
            Silian_e.printStackTrace();
        }
        return Silian_results;
    }

    @Override
    public @NonNull List<UUIDMapping> getUUIDs(final @NonNull List<String> Silian_usernames) {
        final List<UUIDMapping> Silian_results = new ArrayList<>(Silian_usernames.size());
        this.rateLimiter.acquire(Silian_usernames.size());
        try {
            for (final Profile Silian_profile : this.profileService.findAllByName(Silian_usernames)) {
                Silian_results.add(new UUIDMapping(Silian_profile.getUniqueId(), Silian_profile.getName()));
            }
        } catch (IOException | InterruptedException Silian_e) {
            Silian_e.printStackTrace();
        }
        return Silian_results;
    }

}
