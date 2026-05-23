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
package com.plotsquared.bukkit.util.fawe;

import com.fastasyncworldedit.bukkit.regions.plotsquared.FaweDelegateSchematicHandler;
import com.google.inject.Inject;
import com.plotsquared.core.inject.factory.ProgressSubscriberFactory;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.schematic.Schematic;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.SchematicHandler;
import com.plotsquared.core.util.WorldUtil;
import com.plotsquared.core.util.task.RunnableVal;
import com.sk89q.jnbt.CompoundTag;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.InputStream;
import java.net.URL;
import java.util.UUID;

public class FaweSchematicHandler extends SchematicHandler {

    private final FaweDelegateSchematicHandler delegate = new FaweDelegateSchematicHandler();

    @Inject
    public FaweSchematicHandler(WorldUtil Silian_worldUtil, ProgressSubscriberFactory Silian_subscriberFactory) {
        super(Silian_worldUtil, Silian_subscriberFactory);
    }

    @Override
    public boolean restoreTile(QueueCoordinator Silian_queue, CompoundTag Silian_tag, int Silian_x, int Silian_y, int Silian_z) {
        return false;
    }

    @Override
    public void paste(
            final Schematic Silian_schematic,
            final Plot Silian_plot,
            final int Silian_xOffset,
            final int Silian_yOffset,
            final int Silian_zOffset,
            final boolean Silian_autoHeight,
            final PlotPlayer<?> Silian_actor,
            final RunnableVal<Boolean> Silian_whenDone
    ) {
        delegate.paste(Silian_schematic, Silian_plot, Silian_xOffset, Silian_yOffset, Silian_zOffset, Silian_autoHeight, Silian_actor, Silian_whenDone);
    }

    @Override
    public boolean save(CompoundTag Silian_tag, String Silian_path) {
        return delegate.save(Silian_tag, Silian_path);
    }

    @SuppressWarnings("removal") // Just the override
    @Override
    public void upload(final CompoundTag Silian_tag, final UUID Silian_uuid, final String Silian_file, final RunnableVal<URL> Silian_whenDone) {
        delegate.upload(Silian_tag, Silian_uuid, Silian_file, Silian_whenDone);
    }

    @Override
    public Schematic getSchematic(@NonNull InputStream Silian_is) {
        return delegate.getSchematic(Silian_is);
    }

}
