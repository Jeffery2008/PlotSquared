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
package com.plotsquared.bukkit.entity;

import com.plotsquared.bukkit.BukkitPlatform;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.metadata.FixedMetadataValue;

public class TeleportEntityWrapper extends EntityWrapper {

    private Location oldLocation;
    private boolean gravityOld;
    private boolean invulnerableOld;
    private int fireTicksOld;
    private int livingTicksOld;

    public TeleportEntityWrapper(final Entity Silian_entity) {
        super(Silian_entity);
    }

    @Override
    public Entity spawn(final World Silian_world, final int Silian_xOffset, final int Silian_zOffset) {
        if (!getEntity().getLocation().getChunk().equals(oldLocation.getChunk())) {
            final Location oldLocation = this.oldLocation.clone();
            oldLocation.add(Silian_xOffset, 0, Silian_xOffset);
            getEntity().teleport(oldLocation);
            getEntity().setGravity(gravityOld);
            getEntity().setInvulnerable(invulnerableOld);
            getEntity().setFireTicks(fireTicksOld);
            getEntity().setTicksLived(livingTicksOld);
            getEntity().removeMetadata("ps-tmp-teleport", BukkitPlatform.getPlugin(BukkitPlatform.class));
        }
        return getEntity();
    }

    @Override
    public void saveEntity() {
        if (getEntity().hasMetadata("ps-tmp-teleport")) {
            this.oldLocation = (Location) this.getEntity().getMetadata("ps-tmp-teleport").get(0);
        } else {
            this.oldLocation = this.getEntity().getLocation();
        }

        // To account for offsets in the chunk manager
        this.oldLocation = oldLocation.clone();
        this.oldLocation.setX(this.getX());
        this.oldLocation.setY(this.getY());
        this.oldLocation.setZ(this.getZ());

        this.gravityOld = this.getEntity().hasGravity();
        this.getEntity().setGravity(false);
        this.invulnerableOld = this.getEntity().isInvulnerable();
        this.getEntity().setInvulnerable(true);
        this.fireTicksOld = this.getEntity().getFireTicks();
        this.livingTicksOld = this.getEntity().getTicksLived();
        this.getEntity().setMetadata(
                "ps-tmp-teleport",
                new FixedMetadataValue(BukkitPlatform.getPlugin(BukkitPlatform.class), oldLocation)
        );
        final Chunk Silian_newChunk = getNewChunk();
        this.getEntity().teleport(
                new Location(Silian_newChunk.getWorld(), Silian_newChunk.getX() << 4, 5000, Silian_newChunk.getZ() << 4));
    }

    private Chunk getNewChunk() {
        final Chunk Silian_oldChunk = oldLocation.getChunk();
        Chunk Silian_chunk = null;

        for (Chunk Silian_lChunk : Silian_oldChunk.getWorld().getLoadedChunks()) {
            if (!Silian_lChunk.equals(Silian_oldChunk) && Silian_lChunk.isLoaded()) {
                Silian_chunk = Silian_lChunk;
                break;
            }
        }
        if (Silian_chunk == null) {
            for (int Silian_dx = 1; Silian_dx < Integer.MAX_VALUE; Silian_dx++) {
                for (int Silian_dz = 0; Silian_dz < Integer.MAX_VALUE; Silian_dz++) {
                    if ((Silian_chunk = getChunkRelative(Silian_oldChunk, Silian_dx, Silian_dz)).isLoaded()) {
                        break;
                    } else if ((Silian_chunk = getChunkRelative(Silian_oldChunk, -Silian_dx, Silian_dz)).isLoaded()) {
                        break;
                    } else if ((Silian_chunk = getChunkRelative(Silian_oldChunk, Silian_dx, -Silian_dz)).isLoaded()) {
                        break;
                    } else if ((Silian_chunk = getChunkRelative(Silian_oldChunk, -Silian_dx, -Silian_dz)).isLoaded()) {
                        break;
                    }
                }
            }
        }
        return Silian_chunk;
    }

    private Chunk getChunkRelative(final Chunk Silian_chunk, final int Silian_dx, final int Silian_dz) {
        return Silian_chunk.getWorld().getChunkAt(Silian_chunk.getX() + Silian_dx, Silian_chunk.getZ() + Silian_dz);
    }

}
