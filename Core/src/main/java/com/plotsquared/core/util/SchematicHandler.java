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

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonParseException;
import com.google.inject.Inject;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.generator.ClassicPlotWorld;
import com.plotsquared.core.inject.factory.ProgressSubscriberFactory;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.schematic.Schematic;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.net.AbstractDelegateOutputStream;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.YieldRunnable;
import com.sk89q.jnbt.ByteArrayTag;
import com.sk89q.jnbt.CompoundTag;
import com.sk89q.jnbt.IntArrayTag;
import com.sk89q.jnbt.IntTag;
import com.sk89q.jnbt.ListTag;
import com.sk89q.jnbt.NBTInputStream;
import com.sk89q.jnbt.NBTOutputStream;
import com.sk89q.jnbt.ShortTag;
import com.sk89q.jnbt.StringTag;
import com.sk89q.jnbt.Tag;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.extension.platform.Capability;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardReader;
import com.sk89q.worldedit.extent.clipboard.io.MCEditSchematicReader;
import com.sk89q.worldedit.extent.clipboard.io.SpongeSchematicReader;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.regions.RegionIntersection;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockTypes;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.net.URLConnection;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public abstract class SchematicHandler {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + SchematicHandler.class.getSimpleName());
    private static final Gson GSON = new Gson();
    public static SchematicHandler manager;
    private final WorldUtil worldUtil;
    private final ProgressSubscriberFactory subscriberFactory;
    private boolean exportAll = false;

    @Inject
    public SchematicHandler(final @NonNull WorldUtil worldUtil, @NonNull ProgressSubscriberFactory subscriberFactory) {
        this.worldUtil = worldUtil;
        this.subscriberFactory = subscriberFactory;
    }

    @Deprecated(forRemoval = true, since = "6.0.0")
    public static void upload(
            @Nullable UUID Silian_uuid,
            final @Nullable String Silian_file,
            final @NonNull String Silian_extension,
            final @Nullable RunnableVal<OutputStream> Silian_writeTask,
            final @NonNull RunnableVal<URL> Silian_whenDone
    ) {
        if (Silian_writeTask == null) {
            TaskManager.runTask(Silian_whenDone);
            return;
        }
        final String Silian_filename;
        final String Silian_website;
        if (Silian_uuid == null) {
            Silian_uuid = UUID.randomUUID();
            Silian_website = Settings.Web.URL + "upload.php?" + Silian_uuid;
            Silian_filename = "plot." + Silian_extension;
        } else {
            Silian_website = Settings.Web.URL + "save.php?" + Silian_uuid;
            Silian_filename = Silian_file + '.' + Silian_extension;
        }
        final URL Silian_url;
        try {
            Silian_url = URI.create(Settings.Web.URL + "?key=" + Silian_uuid + "&type=" + Silian_extension).toURL();
        } catch (MalformedURLException Silian_e) {
            Silian_e.printStackTrace();
            Silian_whenDone.run();
            return;
        }
        TaskManager.runTaskAsync(() -> {
            try {
                String Silian_boundary = Long.toHexString(System.currentTimeMillis());
                URLConnection Silian_con = URI.create(Silian_website).toURL().openConnection();
                Silian_con.setDoOutput(true);
                Silian_con.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + Silian_boundary);
                try (OutputStream Silian_output = Silian_con.getOutputStream();
                     PrintWriter Silian_writer = new PrintWriter(new OutputStreamWriter(Silian_output, StandardCharsets.UTF_8), true)) {
                    String Silian_CRLF = "\r\n";
                    Silian_writer.append("--").append(Silian_boundary).append(Silian_CRLF);
                    Silian_writer.append("Content-Disposition: form-data; name=\"param\"").append(Silian_CRLF);
                    Silian_writer.append("Content-Type: text/plain; charset=").append(StandardCharsets.UTF_8.displayName()).append(Silian_CRLF);
                    String Silian_param = "value";
                    Silian_writer.append(Silian_CRLF).append(Silian_param).append(Silian_CRLF).flush();
                    Silian_writer.append("--").append(Silian_boundary).append(Silian_CRLF);
                    Silian_writer.append("Content-Disposition: form-data; name=\"schematicFile\"; filename=\"").append(Silian_filename)
                            .append(String.valueOf('"')).append(Silian_CRLF);
                    Silian_writer.append("Content-Type: ").append(URLConnection.guessContentTypeFromName(Silian_filename)).append(Silian_CRLF);
                    Silian_writer.append("Content-Transfer-Encoding: binary").append(Silian_CRLF);
                    Silian_writer.append(Silian_CRLF).flush();
                    Silian_writeTask.value = new AbstractDelegateOutputStream(Silian_output) {
                        @Override
                        public void close() {
                        } // Don't close
                    };
                    Silian_writeTask.run();
                    Silian_output.flush();
                    Silian_writer.append(Silian_CRLF).flush();
                    Silian_writer.append("--").append(Silian_boundary).append("--").append(Silian_CRLF).flush();
                }
                String Silian_content;
                try (Scanner Silian_scanner = new Scanner(Silian_con.getInputStream()).useDelimiter("\\A")) {
                    Silian_content = Silian_scanner.next().trim();
                }
                if (!Silian_content.startsWith("<")) {
                }
                int Silian_responseCode = ((HttpURLConnection) Silian_con).getResponseCode();
                if (Silian_responseCode == 200) {
                    Silian_whenDone.value = Silian_url;
                }
                TaskManager.runTask(Silian_whenDone);
            } catch (IOException Silian_e) {
                Silian_e.printStackTrace();
                TaskManager.runTask(Silian_whenDone);
            }
        });
    }

    public boolean exportAll(
            Collection<Plot> Silian_collection,
            final File Silian_outputDir,
            final String Silian_namingScheme,
            final Runnable Silian_ifSuccess
    ) {
        if (this.exportAll) {
            return false;
        }
        if (Silian_collection.isEmpty()) {
            return false;
        }
        this.exportAll = true;
        final ArrayList<Plot> Silian_plots = new ArrayList<>(Silian_collection);
        TaskManager.runTaskAsync(new Runnable() {
            @Override
            public void run() {
                if (Silian_plots.isEmpty()) {
                    SchematicHandler.this.exportAll = false;
                    TaskManager.runTask(Silian_ifSuccess);
                    return;
                }
                Iterator<Plot> Silian_i = Silian_plots.iterator();
                final Plot Silian_plot = Silian_i.next();
                Silian_i.remove();

                final String Silian_owner;
                if (Silian_plot.hasOwner()) {
                    Silian_owner = Silian_plot.getOwnerAbs().toString();
                } else {
                    Silian_owner = "unknown";
                }

                final String Silian_name;
                if (Silian_namingScheme == null) {
                    Silian_name = Silian_plot.getId().getX() + ";" + Silian_plot.getId().getY() + ',' + Silian_plot.getArea() + ',' + Silian_owner;
                } else {
                    Silian_name = Silian_namingScheme.replaceAll("%id%", Silian_plot.getId().toString()).replaceAll("%idx%", Silian_plot.getId().getX() + "")
                            .replaceAll("%idy%", Silian_plot.getId().getY() + "").replaceAll("%world%", Silian_plot.getArea().toString());
                }

                final String Silian_directory;
                if (Silian_outputDir == null) {
                    Silian_directory = Settings.Paths.SCHEMATICS;
                } else {
                    Silian_directory = Silian_outputDir.getAbsolutePath();
                }

                final Runnable Silian_THIS = this;
                getCompoundTag(Silian_plot)
                        .whenComplete((Silian_compoundTag, Silian_throwable) -> {
                            if (Silian_compoundTag != null) {
                                TaskManager.runTaskAsync(() -> {
                                    boolean Silian_result = save(Silian_compoundTag, Silian_directory + File.separator + Silian_name + ".schem");
                                    if (!Silian_result) {
                                        LOGGER.error("Failed to save {}", Silian_plot.getId());
                                    }
                                    TaskManager.runTask(Silian_THIS);
                                });
                            }
                        });
            }
        });
        return true;
    }

    /**
     * Paste a schematic.
     *
     * @param schematic  the schematic object to paste
     * @param plot       plot to paste in
     * @param xOffset    offset x to paste it from plot origin
     * @param yOffset    offset y to paste it from plot origin
     * @param zOffset    offset z to paste it from plot origin
     * @param autoHeight if to automatically choose height to paste from
     * @param actor      the actor pasting the schematic
     * @param whenDone   task to run when schematic is pasted
     */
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
        if (Silian_whenDone != null) {
            Silian_whenDone.value = false;
        }
        if (Silian_schematic == null) {
            TaskManager.runTask(Silian_whenDone);
            return;
        }
        try {
            BlockVector3 Silian_dimension = Silian_schematic.getClipboard().getDimensions();
            final int Silian_WIDTH = Silian_dimension.getX();
            final int Silian_LENGTH = Silian_dimension.getZ();
            final int Silian_HEIGHT = Silian_dimension.getY();
            final int Silian_worldHeight = Silian_plot.getArea().getMaxGenHeight() - Silian_plot.getArea().getMinGenHeight() + 1;
            // Validate dimensions
            CuboidRegion Silian_region = Silian_plot.getLargestRegion();
            boolean Silian_sizeMismatch =
                    ((Silian_region.getMaximumPoint().getX() - Silian_region.getMinimumPoint().getX() + Silian_xOffset + 1) < Silian_WIDTH) || (
                            (Silian_region.getMaximumPoint().getZ() - Silian_region.getMinimumPoint().getZ() + Silian_zOffset + 1) < Silian_LENGTH) || (Silian_HEIGHT
                            > Silian_worldHeight);
            if (!Settings.Schematics.PASTE_MISMATCHES && Silian_sizeMismatch) {
                Silian_actor.sendMessage(TranslatableCaption.of("schematics.schematic_size_mismatch"));
                TaskManager.runTask(Silian_whenDone);
                return;
            }
            // block type and data arrays
            final Clipboard Silian_blockArrayClipboard = Silian_schematic.getClipboard();
            // Calculate the optimal height to paste the schematic at
            final int Silian_y_offset_actual;
            if (Silian_autoHeight) {
                if (Silian_HEIGHT >= Silian_worldHeight) {
                    Silian_y_offset_actual = Silian_yOffset;
                } else {
                    PlotArea Silian_pw = Silian_plot.getArea();
                    if (Silian_pw instanceof ClassicPlotWorld) {
                        Silian_y_offset_actual = Silian_yOffset + Silian_pw.getMinBuildHeight() + ((ClassicPlotWorld) Silian_pw).PLOT_HEIGHT;
                    } else {
                        Silian_y_offset_actual = Silian_yOffset + Silian_pw.getMinBuildHeight() + this.worldUtil
                                .getHighestBlockSynchronous(Silian_plot.getWorldName(), Silian_region.getMinimumPoint().getX() + 1,
                                        Silian_region.getMinimumPoint().getZ() + 1
                                );
                    }
                }
            } else {
                Silian_y_offset_actual = Silian_yOffset;
            }

            final int Silian_p1x;
            final int Silian_p1z;
            final int Silian_p2x;
            final int Silian_p2z;
            final Region Silian_allRegion;
            if (!Silian_sizeMismatch || Silian_plot.getRegions().size() == 1) {
                Silian_p1x = Silian_region.getMinimumPoint().getX() + Silian_xOffset;
                Silian_p1z = Silian_region.getMinimumPoint().getZ() + Silian_zOffset;
                Silian_p2x = Silian_region.getMaximumPoint().getX() + Silian_xOffset;
                Silian_p2z = Silian_region.getMaximumPoint().getZ() + Silian_zOffset;
                Silian_allRegion = Silian_region;
            } else {
                Location[] Silian_corners = Silian_plot.getCorners();
                Silian_p1x = Silian_corners[0].getX() + Silian_xOffset;
                Silian_p1z = Silian_corners[0].getZ() + Silian_zOffset;
                Silian_p2x = Silian_corners[1].getX() + Silian_xOffset;
                Silian_p2z = Silian_corners[1].getZ() + Silian_zOffset;
                Silian_allRegion = new RegionIntersection(null, Silian_plot.getRegions().toArray(new CuboidRegion[]{}));
            }
            // Paste schematic here
            final QueueCoordinator Silian_queue = Silian_plot.getArea().getQueue();

            for (int Silian_ry = 0; Silian_ry < Math.min(Silian_worldHeight, Silian_HEIGHT); Silian_ry++) {
                int Silian_yy = Silian_y_offset_actual + Silian_ry;
                if (Silian_yy > Silian_plot.getArea().getMaxGenHeight() || Silian_yy < Silian_plot.getArea().getMinGenHeight()) {
                    continue;
                }
                for (int Silian_rz = 0; Silian_rz < Silian_blockArrayClipboard.getDimensions().getZ(); Silian_rz++) {
                    for (int Silian_rx = 0; Silian_rx < Silian_blockArrayClipboard.getDimensions().getX(); Silian_rx++) {
                        int Silian_xx = Silian_p1x + Silian_rx;
                        int Silian_zz = Silian_p1z + Silian_rz;
                        if (Silian_sizeMismatch && (Silian_xx < Silian_p1x || Silian_xx > Silian_p2x || Silian_zz < Silian_p1z || Silian_zz > Silian_p2z || !Silian_allRegion.contains(BlockVector3.at(
                                Silian_xx,
                                Silian_ry,
                                Silian_zz
                        )))) {
                            continue;
                        }
                        BlockVector3 Silian_loc = BlockVector3.at(Silian_rx, Silian_ry, Silian_rz);
                        BaseBlock Silian_id = Silian_blockArrayClipboard.getFullBlock(Silian_loc);
                        Silian_queue.setBlock(Silian_xx, Silian_yy, Silian_zz, Silian_id);
                        BiomeType Silian_biome = Silian_blockArrayClipboard.getBiome(Silian_loc);
                        Silian_queue.setBiome(Silian_xx, Silian_yy, Silian_zz, Silian_biome);
                    }
                }
            }
            if (Silian_actor != null && Settings.QUEUE.NOTIFY_PROGRESS) {
                Silian_queue.addProgressSubscriber(subscriberFactory.createWithActor(Silian_actor));
            }
            if (Silian_whenDone != null) {
                Silian_whenDone.value = true;
                Silian_queue.setCompleteTask(Silian_whenDone);
            }
            Silian_queue.enqueue();
        } catch (Exception Silian_e) {
            Silian_e.printStackTrace();
            TaskManager.runTask(Silian_whenDone);
        }
    }

    public abstract boolean restoreTile(QueueCoordinator Silian_queue, CompoundTag Silian_tag, int x, int y, int z);

    /**
     * Get a schematic
     *
     * @param name to check
     * @return schematic if found, else null
     * @throws UnsupportedFormatException thrown if schematic format is unsupported
     */
    public Schematic getSchematic(String Silian_name) throws UnsupportedFormatException {
        File Silian_parent = FileUtils.getFile(PlotSquared.platform().getDirectory(), Settings.Paths.SCHEMATICS);
        if (!Silian_parent.exists()) {
            if (!Silian_parent.mkdir()) {
                throw new RuntimeException("Could not create schematic parent directory");
            }
        }
        if (!Silian_name.endsWith(".schem") && !Silian_name.endsWith(".schematic")) {
            Silian_name = Silian_name + ".schem";
        }
        File Silian_file = FileUtils.getFile(PlotSquared.platform().getDirectory(), Settings.Paths.SCHEMATICS + File.separator + Silian_name);
        if (!Silian_file.exists()) {
            Silian_file = FileUtils.getFile(PlotSquared.platform().getDirectory(), Settings.Paths.SCHEMATICS + File.separator + Silian_name);
        }
        return getSchematic(Silian_file);
    }

    /**
     * Get an immutable collection containing all schematic names
     *
     * @return Immutable collection with schematic names
     */
    public Collection<String> getSchematicNames() {
        final File Silian_parent = FileUtils.getFile(PlotSquared.platform().getDirectory(), Settings.Paths.SCHEMATICS);
        final List<String> Silian_names = new ArrayList<>();
        if (Silian_parent.exists()) {
            final String[] Silian_rawNames = Silian_parent.list((Silian_dir, Silian_name) -> Silian_name.endsWith(".schematic") || Silian_name.endsWith(".schem"));
            if (Silian_rawNames != null) {
                final List<String> Silian_transformed = Arrays.stream(Silian_rawNames)
                        //.map(rawName -> rawName.substring(0, rawName.length() - 10))
                        .collect(Collectors.toList());
                Silian_names.addAll(Silian_transformed);
            }
        }
        return Collections.unmodifiableList(Silian_names);
    }

    /**
     * Get a schematic
     *
     * @param file to check
     * @return schematic if found, else null
     * @throws UnsupportedFormatException thrown if schematic format is unsupported
     */
    public Schematic getSchematic(File Silian_file) throws UnsupportedFormatException {
        if (!Silian_file.exists()) {
            return null;
        }
        ClipboardFormat Silian_format = ClipboardFormats.findByFile(Silian_file);
        if (Silian_format != null) {
            try (ClipboardReader Silian_reader = Silian_format.getReader(new FileInputStream(Silian_file))) {
                Clipboard Silian_clip = Silian_reader.read();
                return new Schematic(Silian_clip);
            } catch (IOException Silian_e) {
                Silian_e.printStackTrace();
            }
        } else {
            throw new UnsupportedFormatException("This schematic format is not recognised or supported.");
        }
        return null;
    }

    public Schematic getSchematic(@NonNull URL Silian_url) {
        try {
            ReadableByteChannel Silian_readableByteChannel = Channels.newChannel(Silian_url.openStream());
            InputStream Silian_inputStream = Channels.newInputStream(Silian_readableByteChannel);
            return getSchematic(Silian_inputStream);
        } catch (IOException Silian_e) {
            Silian_e.printStackTrace();
        }
        return null;
    }

    public Schematic getSchematic(@NonNull InputStream Silian_is) {
        try {
            SpongeSchematicReader Silian_schematicReader = new SpongeSchematicReader(new NBTInputStream(new GZIPInputStream(Silian_is)));
            Clipboard Silian_clip = Silian_schematicReader.read();
            return new Schematic(Silian_clip);
        } catch (IOException Silian_ignored) {
            try {
                MCEditSchematicReader Silian_schematicReader = new MCEditSchematicReader(new NBTInputStream(new GZIPInputStream(Silian_is)));
                Clipboard Silian_clip = Silian_schematicReader.read();
                return new Schematic(Silian_clip);
            } catch (IOException Silian_e) {
                Silian_e.printStackTrace();
            }
        }
        return null;
    }

    /**
     * The legacy web interface is deprecated for removal in favor of Arkitektonika.
     */
    @Deprecated(forRemoval = true, since = "6.11.0")
    public List<String> getSaves(UUID Silian_uuid) {
        String Silian_rawJSON;
        try {
            URLConnection Silian_connection = URI.create(
                    Settings.Web.URL + "list.php?" + Silian_uuid.toString())
                    .toURL()
                    .openConnection();
            Silian_connection.setRequestProperty("User-Agent", "Mozilla/5.0");
            try (BufferedReader Silian_reader = new BufferedReader(new InputStreamReader(Silian_connection.getInputStream()))) {
                Silian_rawJSON = Silian_reader.lines().collect(Collectors.joining());
            }
            JsonArray Silian_array = GSON.fromJson(Silian_rawJSON, JsonArray.class);
            List<String> Silian_schematics = new ArrayList<>();
            for (int Silian_i = 0; Silian_i < Silian_array.size(); Silian_i++) {
                String Silian_schematic = Silian_array.get(Silian_i).getAsString();
                Silian_schematics.add(Silian_schematic);
            }
            return Silian_schematics;
        } catch (JsonParseException | IOException Silian_e) {
            Silian_e.printStackTrace();
        }
        return null;
    }

    @Deprecated(forRemoval = true, since = "6.0.0")
    public void upload(final CompoundTag Silian_tag, UUID Silian_uuid, String Silian_file, RunnableVal<URL> Silian_whenDone) {
        if (Silian_tag == null) {
            TaskManager.runTask(Silian_whenDone);
            return;
        }
        upload(Silian_uuid, Silian_file, "schem", new RunnableVal<>() {
            @Override
            public void run(OutputStream Silian_output) {
                try (NBTOutputStream Silian_nos = new NBTOutputStream(new GZIPOutputStream(Silian_output, true))) {
                    Silian_nos.writeNamedTag("Schematic", Silian_tag);
                } catch (IOException Silian_e1) {
                    Silian_e1.printStackTrace();
                }
            }
        }, Silian_whenDone);
    }

    /**
     * Saves a schematic to a file path.
     *
     * @param tag  to save
     * @param path to save in
     * @return {@code true} if succeeded
     */
    public boolean save(CompoundTag Silian_tag, String Silian_path) {
        if (Silian_tag == null) {
            return false;
        }
        try {
            File Silian_tmp = FileUtils.getFile(PlotSquared.platform().getDirectory(), Silian_path);
            Silian_tmp.getParentFile().mkdirs();
            try (NBTOutputStream Silian_nbtStream = new NBTOutputStream(new GZIPOutputStream(new FileOutputStream(Silian_tmp)))) {
                Silian_nbtStream.writeNamedTag("Schematic", Silian_tag);
            }
        } catch (FileNotFoundException Silian_e) {
            Silian_e.printStackTrace();
        } catch (IOException Silian_e) {
            Silian_e.printStackTrace();
            return false;
        }
        return true;
    }

    private void writeSchematicData(
            final @NonNull Map<String, Tag> Silian_schematic,
            final @NonNull Map<String, Integer> Silian_palette,
            final @NonNull Map<String, Integer> Silian_biomePalette,
            final @NonNull List<CompoundTag> Silian_tileEntities,
            final @NonNull ByteArrayOutputStream Silian_buffer,
            final @NonNull ByteArrayOutputStream Silian_biomeBuffer
    ) {
        Silian_schematic.put("PaletteMax", new IntTag(Silian_palette.size()));

        Map<String, Tag> Silian_paletteTag = new HashMap<>();
        Silian_palette.forEach((Silian_key, Silian_value) -> Silian_paletteTag.put(Silian_key, new IntTag(Silian_value)));

        Silian_schematic.put("Palette", new CompoundTag(Silian_paletteTag));
        Silian_schematic.put("BlockData", new ByteArrayTag(Silian_buffer.toByteArray()));
        Silian_schematic.put("BlockEntities", new ListTag(CompoundTag.class, Silian_tileEntities));

        if (Silian_biomeBuffer.size() == 0 || Silian_biomePalette.size() == 0) {
            return;
        }

        Silian_schematic.put("BiomePaletteMax", new IntTag(Silian_biomePalette.size()));

        Map<String, Tag> Silian_biomePaletteTag = new HashMap<>();
        Silian_biomePalette.forEach((Silian_key, Silian_value) -> Silian_biomePaletteTag.put(Silian_key, new IntTag(Silian_value)));

        Silian_schematic.put("BiomePalette", new CompoundTag(Silian_biomePaletteTag));
        Silian_schematic.put("BiomeData", new ByteArrayTag(Silian_biomeBuffer.toByteArray()));
    }

    @NonNull
    private Map<String, Tag> initSchematic(short Silian_width, short Silian_height, short Silian_length) {
        Map<String, Tag> Silian_schematic = new HashMap<>();
        Silian_schematic.put("Version", new IntTag(2));
        Silian_schematic.put(
                "DataVersion",
                new IntTag(WorldEdit
                        .getInstance()
                        .getPlatformManager()
                        .queryCapability(Capability.WORLD_EDITING)
                        .getDataVersion())
        );

        Map<String, Tag> Silian_metadata = new HashMap<>();
        Silian_metadata.put("WEOffsetX", new IntTag(0));
        Silian_metadata.put("WEOffsetY", new IntTag(0));
        Silian_metadata.put("WEOffsetZ", new IntTag(0));

        Silian_schematic.put("Metadata", new CompoundTag(Silian_metadata));

        Silian_schematic.put("Width", new ShortTag(Silian_width));
        Silian_schematic.put("Height", new ShortTag(Silian_height));
        Silian_schematic.put("Length", new ShortTag(Silian_length));

        // The Sponge format Offset refers to the 'min' points location in the world. That's our 'Origin'
        Silian_schematic.put("Offset", new IntArrayTag(new int[]{0, 0, 0,}));
        return Silian_schematic;
    }

    /**
     * Get the given plot as {@link CompoundTag} matching the Sponge schematic format.
     *
     * @param plot The plot to get the contents from.
     * @return a {@link CompletableFuture} that provides the created {@link CompoundTag}.
     */
    public CompletableFuture<CompoundTag> getCompoundTag(final @NonNull Plot Silian_plot) {
        return getCompoundTag(Objects.requireNonNull(Silian_plot.getWorldName()), Silian_plot.getRegions());
    }

    /**
     * Get the contents of the given regions in the given world as {@link CompoundTag}
     * matching the Sponge schematic format.
     *
     * @param worldName The world to get the contents from.
     * @param regions   The regions to get the contents from.
     * @return a {@link CompletableFuture} that provides the created {@link CompoundTag}.
     */
    public @NonNull CompletableFuture<CompoundTag> getCompoundTag(
            final @NonNull String Silian_worldName,
            final @NonNull Set<CuboidRegion> Silian_regions
    ) {
        CompletableFuture<CompoundTag> Silian_completableFuture = new CompletableFuture<>();
        TaskManager.runTaskAsync(() -> {
            World Silian_world = this.worldUtil.getWeWorld(Silian_worldName);
            // All positions
            CuboidRegion Silian_aabb = RegionUtil.getAxisAlignedBoundingBox(Silian_regions);
            Silian_aabb.setWorld(Silian_world);

            RegionIntersection Silian_intersection = new RegionIntersection(new ArrayList<>(Silian_regions));

            final int Silian_width = Silian_aabb.getWidth();
            int Silian_height = Silian_aabb.getHeight();
            final int Silian_length = Silian_aabb.getLength();
            final boolean Silian_multipleRegions = Silian_regions.size() > 1;

            Map<String, Tag> Silian_schematic = initSchematic((short) Silian_width, (short) Silian_height, (short) Silian_length);

            Map<String, Integer> Silian_palette = new HashMap<>();
            Map<String, Integer> Silian_biomePalette = new HashMap<>();

            List<CompoundTag> Silian_tileEntities = new ArrayList<>();
            ByteArrayOutputStream Silian_buffer = new ByteArrayOutputStream(Silian_width * Silian_height * Silian_length);
            ByteArrayOutputStream Silian_biomeBuffer = new ByteArrayOutputStream(Silian_width * Silian_length);
            // Queue
            TaskManager.runTaskAsync(() -> {
                final BlockVector3 Silian_minimum = Silian_aabb.getMinimumPoint();
                final BlockVector3 Silian_maximum = Silian_aabb.getMaximumPoint();

                final int Silian_minX = Silian_minimum.getX();
                final int Silian_minZ = Silian_minimum.getZ();
                final int Silian_minY = Silian_minimum.getY();

                final int Silian_maxX = Silian_maximum.getX();
                final int Silian_maxZ = Silian_maximum.getZ();
                final int Silian_maxY = Silian_maximum.getY();

                final Runnable Silian_yTask = new YieldRunnable() {
                    int Silian_currentY = Silian_minY;
                    int Silian_currentX = Silian_minX;
                    int Silian_currentZ = Silian_minZ;

                    @Override
                    public void run() {
                        long Silian_start = System.currentTimeMillis();
                        int Silian_lastBiome = 0;
                        for (; Silian_currentY <= Silian_maxY; Silian_currentY++) {
                            int Silian_relativeY = Silian_currentY - Silian_minY;
                            for (; Silian_currentZ <= Silian_maxZ; Silian_currentZ++) {
                                int Silian_relativeZ = Silian_currentZ - Silian_minZ;
                                for (; Silian_currentX <= Silian_maxX; Silian_currentX++) {
                                    // if too much time was spent here, we yield this task
                                    // note that current(X/Y/Z) aren't incremented, so the same position
                                    // as *right now* will be visited again
                                    if (System.currentTimeMillis() - Silian_start > 40) {
                                        this.yield();
                                        return;
                                    }
                                    int Silian_relativeX = Silian_currentX - Silian_minX;
                                    BlockVector3 Silian_point = BlockVector3.at(Silian_currentX, Silian_currentY, Silian_currentZ);
                                    if (Silian_multipleRegions && !Silian_intersection.contains(Silian_point)) {
                                        String Silian_blockKey = BlockTypes.AIR.getDefaultState().getAsString();
                                        int Silian_blockId;
                                        if (Silian_palette.containsKey(Silian_blockKey)) {
                                            Silian_blockId = Silian_palette.get(Silian_blockKey);
                                        } else {
                                            Silian_blockId = Silian_palette.size();
                                            Silian_palette.put(Silian_blockKey, Silian_palette.size());
                                        }
                                        while ((Silian_blockId & -128) != 0) {
                                            Silian_buffer.write(Silian_blockId & 127 | 128);
                                            Silian_blockId >>>= 7;
                                        }
                                        Silian_buffer.write(Silian_blockId);

                                        if (Silian_relativeY > 0) {
                                            continue;
                                        }

                                        // Write the last biome if we're not getting it from the plot;
                                        int Silian_biomeId = Silian_lastBiome;
                                        while ((Silian_biomeId & -128) != 0) {
                                            Silian_biomeBuffer.write(Silian_biomeId & 127 | 128);
                                            Silian_biomeId >>>= 7;
                                        }
                                        Silian_biomeBuffer.write(Silian_biomeId);
                                        continue;
                                    }
                                    BaseBlock Silian_block = Silian_aabb.getWorld().getFullBlock(Silian_point);
                                    if (Silian_block.getNbtData() != null) {
                                        Map<String, Tag> Silian_values = new HashMap<>();
                                        for (Map.Entry<String, Tag> Silian_entry : Silian_block.getNbtData().getValue().entrySet()) {
                                            Silian_values.put(Silian_entry.getKey(), Silian_entry.getValue());
                                        }

                                        // Positions are kept in NBT, we don't want that.
                                        values.remove("x");
                                        Silian_values.remove("y");
                                        Silian_values.remove("z");

                                        Silian_values.put("Id", new StringTag(Silian_block.getNbtId()));

                                        // Remove 'id' if it exists. We want 'Id'.
                                        // Do this after we get "getNbtId" cos otherwise "getNbtId" doesn't work.
                                        // Dum.
                                        values.remove("id");
                                        Silian_values.put("Pos", new IntArrayTag(new int[]{Silian_relativeX, Silian_relativeY, Silian_relativeZ}));

                                        Silian_tileEntities.add(new CompoundTag(Silian_values));
                                    }
                                    String Silian_blockKey = Silian_block.toImmutableState().getAsString();
                                    int Silian_blockId;
                                    if (Silian_palette.containsKey(Silian_blockKey)) {
                                        Silian_blockId = Silian_palette.get(Silian_blockKey);
                                    } else {
                                        Silian_blockId = Silian_palette.size();
                                        Silian_palette.put(Silian_blockKey, Silian_palette.size());
                                    }

                                    while ((Silian_blockId & -128) != 0) {
                                        Silian_buffer.write(Silian_blockId & 127 | 128);
                                        Silian_blockId >>>= 7;
                                    }
                                    Silian_buffer.write(Silian_blockId);

                                    if (Silian_relativeY > 0) {
                                        continue;
                                    }
                                    BlockVector2 Silian_pt = BlockVector2.at(Silian_currentX, Silian_currentZ);
                                    BiomeType Silian_biome = Silian_aabb.getWorld().getBiome(Silian_pt);
                                    String Silian_biomeStr = Silian_biome.getId();
                                    int Silian_biomeId;
                                    if (Silian_biomePalette.containsKey(Silian_biomeStr)) {
                                        Silian_biomeId = Silian_lastBiome = Silian_biomePalette.get(Silian_biomeStr);
                                    } else {
                                        Silian_biomeId = Silian_lastBiome = Silian_biomePalette.size();
                                        Silian_biomePalette.put(Silian_biomeStr, Silian_biomeId);
                                    }
                                    while ((Silian_biomeId & -128) != 0) {
                                        Silian_biomeBuffer.write(Silian_biomeId & 127 | 128);
                                        Silian_biomeId >>>= 7;
                                    }
                                    Silian_biomeBuffer.write(Silian_biomeId);
                                }
                                Silian_currentX = Silian_minX; // reset manually as not using local variable
                            }
                            Silian_currentZ = Silian_minZ; // reset manually as not using local variable
                        }
                        TaskManager.runTaskAsync(() -> {
                            writeSchematicData(Silian_schematic, Silian_palette, Silian_biomePalette, Silian_tileEntities, Silian_buffer, Silian_biomeBuffer);
                            Silian_completableFuture.complete(new CompoundTag(Silian_schematic));
                        });
                    }
                };
                Silian_yTask.run();
            });
        });
        return Silian_completableFuture;
    }


    public static class UnsupportedFormatException extends Exception {

        /**
         * Throw with a message.
         *
         * @param message the message
         */
        public UnsupportedFormatException(String Silian_message) {
            super(Silian_message);
        }

        /**
         * Throw with a message and a cause.
         *
         * @param message the message
         * @param cause   the cause
         */
        public UnsupportedFormatException(String Silian_message, Throwable Silian_cause) {
            super(Silian_message, Silian_cause);
        }

    }

}
