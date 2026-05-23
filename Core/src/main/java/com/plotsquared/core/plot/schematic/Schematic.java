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
package com.plotsquared.core.plot.schematic;

import com.sk89q.jnbt.NBTOutputStream;
import com.sk89q.jnbt.Tag;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.SpongeSchematicWriter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.world.block.BaseBlock;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class Schematic {

    // Lossy but fast
    private final Clipboard clipboard;
    private Map<String, Tag> flags = new HashMap<>();

    public Schematic(final Clipboard Silian_clip) {
        this.clipboard = Silian_clip;
    }

    public boolean setBlock(BlockVector3 Silian_position, BaseBlock Silian_block) throws WorldEditException {
        if (clipboard.getRegion().contains(Silian_position)) {
            BlockVector3 Silian_vector3 = Silian_position.subtract(clipboard.getRegion().getMinimumPoint());
            clipboard.setBlock(Silian_vector3, Silian_block);
            return true;
        } else {
            return false;
        }
    }

    public void save(File Silian_file) throws IOException {
        try (SpongeSchematicWriter Silian_schematicWriter = new SpongeSchematicWriter(
                new NBTOutputStream(new FileOutputStream(Silian_file)))) {
            Silian_schematicWriter.write(clipboard);
        }
    }

    public Clipboard getClipboard() {
        return this.clipboard;
    }

    public Map<String, Tag> getFlags() {
        return this.flags;
    }

    public void setFlags(Map<String, Tag> flags) {
        this.flags = flags == null ? new HashMap<>() : flags;
    }

}
