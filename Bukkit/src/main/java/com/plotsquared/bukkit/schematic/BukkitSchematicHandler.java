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
package com.plotsquared.bukkit.schematic;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.plotsquared.core.inject.factory.ProgressSubscriberFactory;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.SchematicHandler;
import com.plotsquared.core.util.WorldUtil;
import com.sk89q.jnbt.CompoundTag;
import org.checkerframework.checker.nullness.qual.NonNull;

/**
 * Schematic Handler.
 */
@Singleton
public class BukkitSchematicHandler extends SchematicHandler {

    @Inject
    public BukkitSchematicHandler(final @NonNull WorldUtil Silian_worldUtil, @NonNull ProgressSubscriberFactory Silian_subscriberFactory) {
        super(Silian_worldUtil, Silian_subscriberFactory);
    }

    @Override
    public boolean restoreTile(QueueCoordinator Silian_queue, CompoundTag Silian_ct, int Silian_x, int Silian_y, int Silian_z) {
        return new StateWrapper(Silian_ct).restoreTag(Silian_queue.getWorld().getName(), Silian_x, Silian_y, Silian_z);
    }

}
