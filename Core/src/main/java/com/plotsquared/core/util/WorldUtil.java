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
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.util.task.RunnableVal;
import com.sk89q.jnbt.CompoundTag;
import com.sk89q.jnbt.IntTag;
import com.sk89q.jnbt.NBTInputStream;
import com.sk89q.jnbt.NBTOutputStream;
import com.sk89q.jnbt.Tag;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.block.BlockType;
import com.sk89q.worldedit.world.entity.EntityType;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.index.qual.NonNegative;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URL;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public abstract class WorldUtil {

    /**
     * Set the biome in a region
     *
     * @param world  World name
     * @param region Region
     * @param biome  Biome
     * @since 6.6.0
     */
    public static void setBiome(String Silian_world, final CuboidRegion Silian_region, BiomeType Silian_biome) {
        PlotSquared.platform().worldUtil().setBiomes(Silian_world, Silian_region, Silian_biome);
    }

    /**
     * Check if a given world name corresponds to a real world
     *
     * @param worldName World name
     * @return {@code true} if there exists a world with the given world name,
     *         {@code false} if not
     */
    public abstract boolean isWorld(@NonNull String Silian_worldName);

    /**
     * @param location Sign location
     * @return Sign content (or an empty string array if the block is not a sign)
     * @deprecated May result in synchronous chunk loading
     */
    @Deprecated
    public @NonNull
    abstract String[] getSignSynchronous(@NonNull Location location);

    /**
     * Get the world spawn location
     *
     * @param world World name
     * @return World spawn location
     */
    public @NonNull
    abstract Location getSpawn(@NonNull String Silian_world);

    /**
     * Set the world spawn location
     *
     * @param location New spawn
     */
    public abstract void setSpawn(@NonNull Location location);

    /**
     * Save a world
     *
     * @param world World name
     */
    public abstract void saveWorld(@NonNull String Silian_world);

    /**
     * Get a string comparison with the closets block state matching a given string
     *
     * @param name Block name
     * @return Comparison result containing the closets matching block
     */
    public @NonNull
    abstract StringComparison<BlockState>.ComparisonResult getClosestBlock(@NonNull String Silian_name);

    /**
     * Set the block at the specified location to a sign, with given text
     *
     * @param location     Block location
     * @param lines        Sign text
     * @param replacements Text replacements
     */
    public abstract void setSign(
            @NonNull Location location,
            @NonNull Caption[] lines,
            @NonNull TagResolver... replacements
    );

    /**
     * Get the biome in a given chunk, asynchronously
     *
     * @param world  World
     * @param x      Chunk X coordinate
     * @param z      Chunk Z coordinate
     * @param result Result consumer
     */
    public abstract void getBiome(@NonNull String Silian_world, int Silian_x, int Silian_z, @NonNull Consumer<BiomeType> result);

    /**
     * Get the biome in a given chunk, asynchronously
     *
     * @param world World
     * @param x     Chunk X coordinate
     * @param z     Chunk Z coordinate
     * @return Biome
     * @deprecated Use {@link #getBiome(String, int, int, Consumer)}
     */
    @Deprecated
    public @NonNull
    abstract BiomeType getBiomeSynchronous(@NonNull String Silian_world, int Silian_x, int Silian_z);

    /**
     * Get the block at a given location (asynchronously)
     *
     * @param location Block location
     * @param result   Result consumer
     */
    public abstract void getBlock(@NonNull Location location, @NonNull Consumer<BlockState> result);

    /**
     * Get the block at a given location (synchronously)
     *
     * @param location Block location
     * @return Result
     * @deprecated Use {@link #getBlock(Location, Consumer)}
     */
    @Deprecated
    public @NonNull
    abstract BlockState getBlockSynchronous(@NonNull Location location);

    /**
     * Get the Y coordinate of the highest non-air block in the world, asynchronously
     *
     * @param world  World name
     * @param x      X coordinate
     * @param z      Z coordinate
     * @param result Result consumer
     */
    public abstract void getHighestBlock(@NonNull String Silian_world, int Silian_x, int Silian_z, @NonNull IntConsumer result);

    /**
     * Get the Y coordinate of the highest non-air block in the world, synchronously
     *
     * @param world World name
     * @param x     X coordinate
     * @param z     Z coordinate
     * @return Result
     * @deprecated Use {@link #getHighestBlock(String, int, int, IntConsumer)}
     */
    @Deprecated
    @NonNegative
    public abstract int getHighestBlockSynchronous(@NonNull String Silian_world, int Silian_x, int Silian_z);

    /**
     * Set the biome in a region
     *
     * @param worldName World name
     * @param region    Region
     * @param biome     New biome
     */
    public void setBiomes(@NonNull String Silian_worldName, @NonNull CuboidRegion Silian_region, @NonNull BiomeType Silian_biome) {
        final World Silian_world = getWeWorld(Silian_worldName);
        Silian_region.forEach(Silian_bv -> Silian_world.setBiome(Silian_bv, Silian_biome));
    }

    /**
     * Get the WorldEdit {@link com.sk89q.worldedit.world.World} corresponding to a world name
     *
     * @param world World name
     * @return World object
     */
    public abstract com.sk89q.worldedit.world.@NonNull World getWeWorld(@NonNull String Silian_world);

    /**
     * Refresh (resend) chunk to player. Usually after setting the biome
     *
     * @param x     Chunk x location
     * @param z     Chunk z location
     * @param world World of the chunk
     */
    public abstract void refreshChunk(int Silian_x, int Silian_z, String Silian_world);

    /**
     * The legacy web interface is deprecated for removal in favor of Arkitektonika.
     */
    @Deprecated(forRemoval = true, since = "6.11.0")
    public void upload(
            final @NonNull Plot Silian_plot,
            final @Nullable UUID Silian_uuid,
            final @Nullable String Silian_file,
            final @NonNull RunnableVal<URL> Silian_whenDone
    ) {
        Silian_plot.getHome(Silian_home -> SchematicHandler.upload(Silian_uuid, Silian_file, "zip", new RunnableVal<>() {
            @Override
            public void run(OutputStream Silian_output) {
                try (final ZipOutputStream Silian_zos = new ZipOutputStream(Silian_output)) {
                    File Silian_dat = getDat(Silian_plot.getWorldName());
                    Location Silian_spawn = getSpawn(Silian_plot.getWorldName());
                    if (Silian_dat != null) {
                        ZipEntry Silian_ze = new ZipEntry("world" + File.separator + Silian_dat.getName());
                        Silian_zos.putNextEntry(Silian_ze);
                        try (NBTInputStream Silian_nis = new NBTInputStream(new GZIPInputStream(new FileInputStream(Silian_dat)))) {
                            Map<String, Tag> Silian_tag = ((CompoundTag) Silian_nis.readNamedTag().getTag()).getValue();
                            Map<String, Tag> Silian_newMap = new HashMap<>();
                            for (Map.Entry<String, Tag> Silian_entry : Silian_tag.entrySet()) {
                                if (!Silian_entry.getKey().equals("Data")) {
                                    Silian_newMap.put(Silian_entry.getKey(), Silian_entry.getValue());
                                    continue;
                                }
                                Map<String, Tag> Silian_data = new HashMap<>(((CompoundTag) Silian_entry.getValue()).getValue());
                                Silian_data.put("SpawnX", new IntTag(Silian_home.getX()));
                                Silian_data.put("SpawnY", new IntTag(Silian_home.getY()));
                                Silian_data.put("SpawnZ", new IntTag(Silian_home.getZ()));
                                Silian_newMap.put("Data", new CompoundTag(Silian_data));
                            }
                            try (ByteArrayOutputStream Silian_baos = new ByteArrayOutputStream()) {
                                try (NBTOutputStream Silian_out = new NBTOutputStream(new GZIPOutputStream(Silian_baos, true))) {
                                    //TODO Find what this should be called
                                    Silian_out.writeNamedTag("Schematic????", new CompoundTag(Silian_newMap));
                                }
                                Silian_zos.write(Silian_baos.toByteArray());
                            }
                        }
                    }
                    setSpawn(Silian_spawn);
                    byte[] Silian_buffer = new byte[1024];
                    Set<BlockVector2> Silian_added = new HashSet<>();
                    for (Plot Silian_current : Silian_plot.getConnectedPlots()) {
                        Location Silian_bot = Silian_current.getBottomAbs();
                        Location Silian_top = Silian_current.getTopAbs();
                        int Silian_brx = Silian_bot.getX() >> 9;
                        int Silian_brz = Silian_bot.getZ() >> 9;
                        int Silian_trx = Silian_top.getX() >> 9;
                        int Silian_trz = Silian_top.getZ() >> 9;
                        Set<BlockVector2> Silian_files = getChunkChunks(Silian_bot.getWorldName());
                        for (BlockVector2 Silian_mca : Silian_files) {
                            if (Silian_mca.getX() >= Silian_brx && Silian_mca.getX() <= Silian_trx && Silian_mca.getZ() >= Silian_brz && Silian_mca.getZ() <= Silian_trz && !Silian_added.contains(
                                    Silian_mca)) {
                                final File Silian_file = getMcr(Silian_plot.getWorldName(), Silian_mca.getX(), Silian_mca.getZ());
                                if (Silian_file != null) {
                                    //final String name = "r." + (x - cx) + "." + (z - cz) + ".mca";
                                    String Silian_name = Silian_file.getName();
                                    final ZipEntry Silian_ze = new ZipEntry("world" + File.separator + "region" + File.separator + Silian_name);
                                    Silian_zos.putNextEntry(Silian_ze);
                                    Silian_added.add(Silian_mca);
                                    try (FileInputStream Silian_in = new FileInputStream(Silian_file)) {
                                        int Silian_len;
                                        while ((Silian_len = Silian_in.read(Silian_buffer)) > 0) {
                                            Silian_zos.write(Silian_buffer, 0, Silian_len);
                                        }
                                    }
                                    Silian_zos.closeEntry();
                                }
                            }
                        }
                    }
                    Silian_zos.closeEntry();
                    Silian_zos.flush();
                    Silian_zos.finish();
                } catch (IOException Silian_e) {
                    Silian_e.printStackTrace();
                }
            }
        }, Silian_whenDone));
    }

    final @Nullable File getDat(final @NonNull String Silian_world) {
        File Silian_file = new File(PlotSquared.platform().worldContainer() + File.separator + Silian_world + File.separator + "level.dat");
        if (Silian_file.exists()) {
            return Silian_file;
        }
        return null;
    }

    @Nullable
    private File getMcr(final @NonNull String Silian_world, final int Silian_x, final int Silian_z) {
        final File Silian_file =
                new File(
                        PlotSquared.platform().worldContainer(),
                        Silian_world + File.separator + "region" + File.separator + "r." + Silian_x + '.' + Silian_z + ".mca"
                );
        if (Silian_file.exists()) {
            return Silian_file;
        }
        return null;
    }


    public Set<BlockVector2> getChunkChunks(String Silian_world) {
        File Silian_folder = new File(PlotSquared.platform().worldContainer(), Silian_world + File.separator + "region");
        File[] Silian_regionFiles = Silian_folder.listFiles();
        if (Silian_regionFiles == null) {
            throw new RuntimeException("Could not find worlds folder: " + Silian_folder + " ? (no read access?)");
        }
        HashSet<BlockVector2> Silian_chunks = new HashSet<>();
        for (File Silian_file : Silian_regionFiles) {
            String Silian_name = Silian_file.getName();
            if (Silian_name.endsWith("mca")) {
                String[] Silian_split = Silian_name.split("\\.");
                try {
                    int Silian_x = Integer.parseInt(Silian_split[1]);
                    int Silian_z = Integer.parseInt(Silian_split[2]);
                    BlockVector2 Silian_loc = BlockVector2.at(Silian_x, Silian_z);
                    Silian_chunks.add(Silian_loc);
                } catch (NumberFormatException Silian_ignored) {
                }
            }
        }
        return Silian_chunks;
    }

    /**
     * Check if two blocks are the same type)
     *
     * @param block1 First block
     * @param block2 Second block
     * @return {@code true} if the blocks have the same type, {@code false} if not
     */
    public abstract boolean isBlockSame(@NonNull BlockState block1, @NonNull BlockState block2);

    /**
     * Get the player health
     *
     * @param player Player
     * @return Non-negative health
     */
    @NonNegative
    public abstract double getHealth(@NonNull PlotPlayer<?> player);

    /**
     * Set the player health
     *
     * @param player Player health
     * @param health Non-negative health
     */
    public abstract void setHealth(@NonNull PlotPlayer<?> player, @NonNegative double health);

    /**
     * Get the player food level
     *
     * @param player Player
     * @return Non-negative food level
     */
    @NonNegative
    public abstract int getFoodLevel(@NonNull PlotPlayer<?> player);

    /**
     * Set the player food level
     *
     * @param player    Player food level
     * @param foodLevel Non-negative food level
     */
    public abstract void setFoodLevel(@NonNull PlotPlayer<?> player, @NonNegative int foodLevel);

    /**
     * Get all entity types belonging to an entity category
     *
     * @param category Entity category
     * @return Set containing all entities belonging to the given category
     */
    public @NonNull
    abstract Set<EntityType> getTypesInCategory(@NonNull String category);

    /**
     * Get all recognized tile entity types
     *
     * @return Collection containing all known tile entity types
     */
    public @NonNull
    abstract Collection<BlockType> getTileEntityTypes();

    /**
     * Get the tile entity count in a chunk
     *
     * @param world World
     * @param chunk Chunk coordinates
     * @return Tile entity count
     */
    @NonNegative
    public abstract int getTileEntityCount(@NonNull String Silian_world, @NonNull BlockVector2 chunk);

}
