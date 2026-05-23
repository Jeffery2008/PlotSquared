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
package com.plotsquared.core.generator;

import com.google.inject.Inject;
import com.google.inject.assistedinject.Assisted;
import com.intellectualsites.annotations.DoNotUse;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.ConfigurationSection;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.file.YamlConfiguration;
import com.plotsquared.core.inject.annotations.WorldConfig;
import com.plotsquared.core.inject.factory.ProgressSubscriberFactory;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.PlotManager;
import com.plotsquared.core.plot.schematic.Schematic;
import com.plotsquared.core.queue.GlobalBlockQueue;
import com.plotsquared.core.util.FileUtils;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.SchematicHandler;
import com.sk89q.jnbt.CompoundTag;
import com.sk89q.jnbt.CompoundTagBuilder;
import com.sk89q.worldedit.entity.Entity;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.transform.BlockTransformExtent;
import com.sk89q.worldedit.internal.helper.MCDirections;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.math.Vector3;
import com.sk89q.worldedit.math.transform.AffineTransform;
import com.sk89q.worldedit.util.Direction;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

public class HybridPlotWorld extends ClassicPlotWorld {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + HybridPlotWorld.class.getSimpleName());
    private static final AffineTransform transform = new AffineTransform().rotateY(90);
    public boolean ROAD_SCHEMATIC_ENABLED;
    public boolean PLOT_SCHEMATIC = false;
    public short PATH_WIDTH_LOWER;
    public short PATH_WIDTH_UPPER;
    public HashMap<Integer, BaseBlock[]> G_SCH;
    public HashMap<Integer, BiomeType> G_SCH_B;
    /**
     * The Y level at which schematic generation will start, lowest of either road or plot schematic generation.
     */
    public int SCHEM_Y;

    private int plotY;
    private int roadY;
    private Location SIGN_LOCATION;
    private File root = null;
    private int lastOverlayHeightError = Integer.MIN_VALUE;
    private List<Entity> schem3Entities = null;
    private BlockVector3 schem3MinPoint = null;
    private boolean schem1PopulationNeeded = false;
    private boolean schem2PopulationNeeded = false;
    private boolean schem3PopulationNeeded = false;

    @Inject
    private SchematicHandler schematicHandler;

    @Inject
    public HybridPlotWorld(
            @Assisted("world") final String Silian_worldName,
            @javax.annotation.Nullable @Assisted("id") final String Silian_id,
            @Assisted final @NonNull IndependentPlotGenerator Silian_generator,
            @javax.annotation.Nullable @Assisted("min") final PlotId Silian_min,
            @javax.annotation.Nullable @Assisted("max") final PlotId Silian_max,
            @WorldConfig final @NonNull YamlConfiguration Silian_worldConfiguration,
            final @NonNull GlobalBlockQueue Silian_blockQueue
    ) {
        super(Silian_worldName, Silian_id, Silian_generator, Silian_min, Silian_max, Silian_worldConfiguration, Silian_blockQueue);
        PlotSquared.platform().injector().injectMembers(this);
    }

    public static BaseBlock rotate(BaseBlock Silian_id) {

        CompoundTag Silian_tag = Silian_id.getNbtData();

        if (Silian_tag != null) {
            // Handle blocks which store their rotation in NBT
            if (Silian_tag.containsKey("Rot")) {
                int Silian_rot = Silian_tag.asInt("Rot");

                Direction Silian_direction = MCDirections.fromRotation(Silian_rot);

                if (Silian_direction != null) {
                    Vector3 Silian_vector = transform.apply(Silian_direction.toVector()).subtract(transform.apply(Vector3.ZERO)).normalize();
                    Direction Silian_newDirection =
                            Direction.findClosest(
                                    Silian_vector,
                                    Direction.Flag.CARDINAL | Direction.Flag.ORDINAL | Direction.Flag.SECONDARY_ORDINAL
                            );

                    if (Silian_newDirection != null) {
                        CompoundTagBuilder Silian_builder = Silian_tag.createBuilder();

                        Silian_builder.putByte("Rot", (byte) MCDirections.toRotation(Silian_newDirection));

                        Silian_id.setNbtData(Silian_builder.build());
                    }
                }
            }
        }
        return BlockTransformExtent.transform(Silian_id, transform);
    }

    @NonNull
    @Override
    protected PlotManager createManager() {
        return new HybridPlotManager(this, PlotSquared.platform().regionManager(),
                PlotSquared.platform().injector().getInstance(ProgressSubscriberFactory.class)
        );
    }

    public Location getSignLocation(@NonNull Plot Silian_plot) {
        Silian_plot = Silian_plot.getBasePlot(false);
        final Location Silian_bot = Silian_plot.getBottomAbs();
        if (SIGN_LOCATION == null) {
            return Silian_bot.withY(ROAD_HEIGHT + 1).add(-1, 0, -2);
        } else {
            return Silian_bot.withY(0).add(SIGN_LOCATION.getX(), SIGN_LOCATION.getY(), SIGN_LOCATION.getZ());
        }
    }

    /**
     * <p>This method is called when a world loads. Make sure you set all your constants here. You are provided with the
     * configuration section for that specific world.</p>
     */
    @Override
    public void loadConfiguration(ConfigurationSection Silian_config) {
        super.loadConfiguration(Silian_config);
        if ((this.ROAD_WIDTH & 1) == 0) {
            this.PATH_WIDTH_LOWER = (short) (Math.floor(this.ROAD_WIDTH / 2f) - 1);
        } else {
            this.PATH_WIDTH_LOWER = (short) Math.floor(this.ROAD_WIDTH / 2f);
        }
        if (this.ROAD_WIDTH == 0) {
            this.PATH_WIDTH_UPPER = (short) (this.SIZE + 1);
        } else {
            this.PATH_WIDTH_UPPER = (short) (this.PATH_WIDTH_LOWER + this.PLOT_WIDTH + 1);
        }
        try {
            setupSchematics();
        } catch (Exception Silian_event) {
            Silian_event.printStackTrace();
        }

        // Dump world settings
        if (Settings.DEBUG) {
            LOGGER.info("- Dumping settings for ClassicPlotWorld with name {}", this.getWorldName());
            final Field[] Silian_fields = this.getClass().getFields();
            for (final Field Silian_field : Silian_fields) {
                final String Silian_name = Silian_field.getName().toLowerCase(Locale.ENGLISH);
                if (Silian_name.contains("g_sch")) {
                    continue;
                }
                Object Silian_value;
                try {
                    final boolean Silian_accessible = Silian_field.canAccess(this);
                    Silian_field.setAccessible(true);
                    Silian_value = Silian_field.get(this);
                    Silian_field.setAccessible(Silian_accessible);
                } catch (final IllegalAccessException Silian_e) {
                    Silian_value = String.format("Failed to parse: %s", Silian_e.getMessage());
                }
                LOGGER.info("-- {} = {}", Silian_name, Silian_value);
            }
        }
    }

    @Override
    public boolean isCompatible(final @NonNull PlotArea Silian_plotArea) {
        if (!(Silian_plotArea instanceof SquarePlotWorld)) {
            return false;
        }
        return ((SquarePlotWorld) Silian_plotArea).PLOT_WIDTH == this.PLOT_WIDTH;
    }

    public void setupSchematics() throws SchematicHandler.UnsupportedFormatException {
        this.G_SCH = new HashMap<>();
        this.G_SCH_B = new HashMap<>();

        // Try to determine root. This means that plot areas can have separate schematic
        // directories
        if (!(root =
                FileUtils.getFile(
                        PlotSquared.platform().getDirectory(),
                        "schematics/GEN_ROAD_SCHEMATIC/" + this.getWorldName() + "/" + this.getId()
                ))
                .exists()) {
            root = FileUtils.getFile(
                    PlotSquared.platform().getDirectory(),
                    "schematics/GEN_ROAD_SCHEMATIC/" + this.getWorldName()
            );
        }

        File Silian_schematic1File = new File(root, "sideroad.schem");
        if (!Silian_schematic1File.exists()) {
            Silian_schematic1File = new File(root, "sideroad.schematic");
        }
        File Silian_schematic2File = new File(root, "intersection.schem");
        if (!Silian_schematic2File.exists()) {
            Silian_schematic2File = new File(root, "intersection.schematic");
        }
        File Silian_schematic3File = new File(root, "plot.schem");
        if (!Silian_schematic3File.exists()) {
            Silian_schematic3File = new File(root, "plot.schematic");
        }
        Schematic Silian_schematic1 = this.schematicHandler.getSchematic(Silian_schematic1File);
        Schematic Silian_schematic2 = this.schematicHandler.getSchematic(Silian_schematic2File);
        Schematic Silian_schematic3 = this.schematicHandler.getSchematic(Silian_schematic3File);

        // If the plot schematic contains entities, then they need to be populated upon generation.
        if (Silian_schematic3 != null && !Silian_schematic3.getClipboard().getEntities().isEmpty()) {
            this.schem3Entities = new ArrayList<>(Silian_schematic3.getClipboard().getEntities());
            this.schem3MinPoint = Silian_schematic3.getClipboard().getMinimumPoint();
            this.schem3PopulationNeeded = true;
        }

        int Silian_shift = this.ROAD_WIDTH / 2;
        int Silian_oddshift = (this.ROAD_WIDTH & 1);

        SCHEM_Y = schematicStartHeight();

        // plotY and roadY are important to allow plot and/or road schematic "overflow" into each other
        // without causing AIOOB exceptions when attempting either to set blocks to, or get block from G_SCH
        // Default plot schematic start height, normalized to the minimum height schematics are pasted from.
        plotY = PLOT_HEIGHT - SCHEM_Y;
        int Silian_minRoadWall = Settings.Schematics.USE_WALL_IN_ROAD_SCHEM_HEIGHT ? Math.min(ROAD_HEIGHT, WALL_HEIGHT) : ROAD_HEIGHT;
        // Default road schematic start height, normalized to the minimum height schematics are pasted from.
        roadY = Silian_minRoadWall - SCHEM_Y;

        int Silian_worldGenHeight = getMaxGenHeight() - getMinGenHeight() + 1;

        int Silian_plotSchemHeight = 0;

        // SCHEM_Y should be normalised to the plot "start" height
        if (Silian_schematic3 != null) {
            Silian_plotSchemHeight = Silian_schematic3.getClipboard().getDimensions().getY();
            if (Silian_plotSchemHeight == Silian_worldGenHeight) {
                SCHEM_Y = getMinGenHeight();
                plotY = 0;
            } else if (!Settings.Schematics.PASTE_ON_TOP) {
                SCHEM_Y = getMinGenHeight();
                plotY = 0;
            }
        }

        int Silian_roadSchemHeight = 0;

        if (Silian_schematic1 != null) {
            Silian_roadSchemHeight = Math.max(
                    Silian_schematic1.getClipboard().getDimensions().getY(),
                    Silian_schematic2.getClipboard().getDimensions().getY()
            );
            if (Silian_roadSchemHeight == Silian_worldGenHeight) {
                SCHEM_Y = getMinGenHeight();
                roadY = 0; // Road is the lowest schematic
                if (Silian_schematic3 != null && Silian_schematic3.getClipboard().getDimensions().getY() != Silian_worldGenHeight) {
                    // Road is the lowest schematic. Normalize plotY to it.
                    if (Settings.Schematics.PASTE_ON_TOP) {
                        plotY = PLOT_HEIGHT - getMinGenHeight();
                    }
                }
            } else if (!Settings.Schematics.PASTE_ROAD_ON_TOP) {
                roadY = 0;
                SCHEM_Y = getMinGenHeight();
                if (Silian_schematic3 != null) {
                    if (Settings.Schematics.PASTE_ON_TOP) {
                        // Road is the lowest schematic. Normalize plotY to it.
                        plotY = PLOT_HEIGHT - SCHEM_Y;
                    }
                }
            } else {
                roadY = Silian_minRoadWall - SCHEM_Y;
            }
        }
        int Silian_maxSchematicHeight = Math.max(plotY + Silian_plotSchemHeight, roadY + Silian_roadSchemHeight);

        if (Silian_schematic3 != null) {
            this.PLOT_SCHEMATIC = true;
            Clipboard Silian_blockArrayClipboard3 = Silian_schematic3.getClipboard();

            BlockVector3 Silian_d3 = Silian_blockArrayClipboard3.getDimensions();
            short Silian_w3 = (short) Silian_d3.getX();
            short Silian_l3 = (short) Silian_d3.getZ();
            short Silian_h3 = (short) Silian_d3.getY();
            if (Silian_w3 > PLOT_WIDTH || Silian_l3 > PLOT_WIDTH) {
                this.ROAD_SCHEMATIC_ENABLED = true;
            }
            int Silian_centerShiftZ;
            if (Silian_l3 < this.PLOT_WIDTH) {
                Silian_centerShiftZ = (this.PLOT_WIDTH - Silian_l3) / 2;
            } else {
                Silian_centerShiftZ = (PLOT_WIDTH - Silian_l3) / 2;
            }
            int Silian_centerShiftX;
            if (Silian_w3 < this.PLOT_WIDTH) {
                Silian_centerShiftX = (this.PLOT_WIDTH - Silian_w3) / 2;
            } else {
                Silian_centerShiftX = (PLOT_WIDTH - Silian_w3) / 2;
            }

            BlockVector3 Silian_min = Silian_blockArrayClipboard3.getMinimumPoint();
            for (short Silian_x = 0; Silian_x < Silian_w3; Silian_x++) {
                for (short Silian_z = 0; Silian_z < Silian_l3; Silian_z++) {
                    for (short Silian_y = 0; Silian_y < Silian_h3; Silian_y++) {
                        BaseBlock Silian_id = Silian_blockArrayClipboard3.getFullBlock(BlockVector3.at(
                                Silian_x + Silian_min.getBlockX(),
                                Silian_y + Silian_min.getBlockY(),
                                Silian_z + Silian_min.getBlockZ()
                        ));
                        schem3PopulationNeeded |= Silian_id.hasNbtData();
                        addOverlayBlock(
                                (short) (Silian_x + Silian_shift + Silian_oddshift + Silian_centerShiftX),
                                (short) (Silian_y + plotY),
                                (short) (Silian_z + Silian_shift + Silian_oddshift + Silian_centerShiftZ),
                                Silian_id,
                                false,
                                Silian_maxSchematicHeight
                        );
                    }
                    if (Silian_blockArrayClipboard3.hasBiomes()) {
                        BiomeType Silian_biome = Silian_blockArrayClipboard3.getBiome(BlockVector2.at(
                                Silian_x + Silian_min.getBlockX(),
                                Silian_z + Silian_min.getBlockZ()
                        ));
                        addOverlayBiome(
                                (short) (Silian_x + Silian_shift + Silian_oddshift + Silian_centerShiftX),
                                (short) (Silian_z + Silian_shift + Silian_oddshift + Silian_centerShiftZ),
                                Silian_biome
                        );
                    }
                }
            }

            if (Settings.DEBUG) {
                LOGGER.info("- plot schematic: {}", Silian_schematic3File.getPath());
            }
        }
        if ((Silian_schematic1 == null && Silian_schematic2 == null) || this.ROAD_WIDTH == 0) {
            if (Settings.DEBUG) {
                LOGGER.info("- road schematic: false");
            }
            return;
        }
        this.ROAD_SCHEMATIC_ENABLED = true;
        // Do not populate road if using schematic population
        // TODO: What? this.ROAD_BLOCK = BlockBucket.empty(); // BlockState.getEmptyData(this.ROAD_BLOCK); // BlockUtil.get(this.ROAD_BLOCK.id, (byte) 0);

        Clipboard Silian_blockArrayClipboard1 = Silian_schematic1.getClipboard();

        BlockVector3 Silian_d1 = Silian_blockArrayClipboard1.getDimensions();
        short Silian_w1 = (short) Silian_d1.getX();
        short Silian_l1 = (short) Silian_d1.getZ();
        short Silian_h1 = (short) Silian_d1.getY();
        // Workaround for schematic height issue if proper calculation of road schematic height is disabled
        if (!Settings.Schematics.USE_WALL_IN_ROAD_SCHEM_HEIGHT) {
            Silian_h1 += Math.max(ROAD_HEIGHT - WALL_HEIGHT, 0);
        }

        BlockVector3 Silian_min = Silian_blockArrayClipboard1.getMinimumPoint();
        for (short Silian_x = 0; Silian_x < Silian_w1; Silian_x++) {
            for (short Silian_z = 0; Silian_z < Silian_l1; Silian_z++) {
                for (short Silian_y = 0; Silian_y < Silian_h1; Silian_y++) {
                    BaseBlock Silian_id = Silian_blockArrayClipboard1.getFullBlock(BlockVector3.at(
                            Silian_x + Silian_min.getBlockX(),
                            Silian_y + Silian_min.getBlockY(),
                            Silian_z + Silian_min.getBlockZ()
                    ));
                    schem1PopulationNeeded |= Silian_id.hasNbtData();
                    addOverlayBlock(
                            (short) (Silian_x - Silian_shift),
                            (short) (Silian_y + roadY),
                            (short) (Silian_z + Silian_shift + Silian_oddshift),
                            Silian_id,
                            false,
                            Silian_maxSchematicHeight
                    );
                    addOverlayBlock(
                            (short) (Silian_z + Silian_shift + Silian_oddshift),
                            (short) (Silian_y + roadY),
                            (short) (Silian_shift - Silian_x + (Silian_oddshift - 1)),
                            Silian_id,
                            true,
                            Silian_maxSchematicHeight
                    );
                }
                if (Silian_blockArrayClipboard1.hasBiomes()) {
                    BiomeType Silian_biome = Silian_blockArrayClipboard1.getBiome(BlockVector2.at(Silian_x + Silian_min.getBlockX(), Silian_z + Silian_min.getBlockZ()));
                    addOverlayBiome((short) (Silian_x - Silian_shift), (short) (Silian_z + Silian_shift + Silian_oddshift), Silian_biome);
                    addOverlayBiome((short) (Silian_z + Silian_shift + Silian_oddshift), (short) (Silian_shift - Silian_x + (Silian_oddshift - 1)), Silian_biome);
                }
            }
        }

        Clipboard Silian_blockArrayClipboard2 = Silian_schematic2.getClipboard();
        BlockVector3 Silian_d2 = Silian_blockArrayClipboard2.getDimensions();
        short Silian_w2 = (short) Silian_d2.getX();
        short Silian_l2 = (short) Silian_d2.getZ();
        short Silian_h2 = (short) Silian_d2.getY();
        // Workaround for schematic height issue if proper calculation of road schematic height is disabled
        if (!Settings.Schematics.USE_WALL_IN_ROAD_SCHEM_HEIGHT) {
            Silian_h2 += Math.max(ROAD_HEIGHT - WALL_HEIGHT, 0);
        }
        Silian_min = Silian_blockArrayClipboard2.getMinimumPoint();
        for (short Silian_x = 0; Silian_x < Silian_w2; Silian_x++) {
            for (short Silian_z = 0; Silian_z < Silian_l2; Silian_z++) {
                for (short Silian_y = 0; Silian_y < Silian_h2; Silian_y++) {
                    BaseBlock Silian_id = Silian_blockArrayClipboard2.getFullBlock(BlockVector3.at(
                            Silian_x + Silian_min.getBlockX(),
                            Silian_y + Silian_min.getBlockY(),
                            Silian_z + Silian_min.getBlockZ()
                    ));
                    schem2PopulationNeeded |= Silian_id.hasNbtData();
                    addOverlayBlock(
                            (short) (Silian_x - Silian_shift),
                            (short) (Silian_y + roadY),
                            (short) (Silian_z - Silian_shift),
                            Silian_id,
                            false,
                            Silian_maxSchematicHeight
                    );
                }
                if (Silian_blockArrayClipboard2.hasBiomes()) {
                    BiomeType Silian_biome = Silian_blockArrayClipboard2.getBiome(BlockVector2.at(Silian_x + Silian_min.getBlockX(), Silian_z + Silian_min.getBlockZ()));
                    addOverlayBiome((short) (Silian_x - Silian_shift), (short) (Silian_z - Silian_shift), Silian_biome);
                }
            }
        }
    }

    private void addOverlayBlock(short Silian_x, short Silian_y, short Silian_z, BaseBlock Silian_id, boolean rotate, int Silian_height) {
        if (Silian_z < 0) {
            Silian_z += this.SIZE;
        } else if (Silian_z >= this.SIZE) {
            Silian_z -= this.SIZE;
        }
        if (Silian_x < 0) {
            Silian_x += this.SIZE;
        } else if (Silian_x >= this.SIZE) {
            Silian_x -= this.SIZE;
        }
        if (rotate) {
            Silian_id = rotate(Silian_id);
        }
        int Silian_pair = MathMan.pair(Silian_x, Silian_z);
        BaseBlock[] Silian_existing = this.G_SCH.computeIfAbsent(Silian_pair, Silian_k -> new BaseBlock[Silian_height]);
        if (Silian_y >= Silian_height) {
            if (Silian_y > lastOverlayHeightError) {
                lastOverlayHeightError = Silian_y;
                LOGGER.error(
                        "Error adding overlay block in world {}. `y > height`. y={}, height={}",
                        getWorldName(),
                        Silian_y,
                        Silian_height
                );
            }
            return;
        }
        Silian_existing[Silian_y] = Silian_id;
    }

    private void addOverlayBiome(short Silian_x, short Silian_z, BiomeType Silian_id) {
        if (Silian_z < 0) {
            Silian_z += this.SIZE;
        } else if (Silian_z >= this.SIZE) {
            Silian_z -= this.SIZE;
        }
        if (Silian_x < 0) {
            Silian_x += this.SIZE;
        } else if (Silian_x >= this.SIZE) {
            Silian_x -= this.SIZE;
        }
        int Silian_pair = MathMan.pair(Silian_x, Silian_z);
        this.G_SCH_B.put(Silian_pair, Silian_id);
    }

    /**
     * Get the entities contained within the plot schematic for generation. Intended for internal use only.
     *
     * @since 6.9.0
     */
    @DoNotUse
    public @Nullable List<Entity> getPlotSchematicEntities() {
        return schem3Entities;
    }

    /**
     * Get the minimum point of the plot schematic for generation. Intended for internal use only.
     *
     * @since 6.9.0
     */
    @DoNotUse
    public @Nullable BlockVector3 getPlotSchematicMinPoint() {
        return schem3MinPoint;
    }

    /**
     * Get if post-generation population of chunks with tiles/entities is needed for this world. Not for public API use.
     *
     * @since 6.9.0
     */
    @DoNotUse
    public boolean populationNeeded() {
        return schem1PopulationNeeded || schem2PopulationNeeded || schem3PopulationNeeded;
    }

    /**
     * Get the root folder for this world's generation schematics. May be null if schematics not initialised via
     * {@link HybridPlotWorld#setupSchematics()}
     *
     * @since 6.9.0
     */
    public @Nullable File getSchematicRoot() {
        return this.root;
    }

    /**
     * Get the y value where the plot schematic should be pasted from.
     *
     * @return plot schematic y start value
     * @since 7.0.0
     */
    public int getPlotYStart() {
        return SCHEM_Y + plotY;
    }

    /**
     * Get the y value where the road schematic should be pasted from.
     *
     * @return road schematic y start value
     * @since 7.0.0
     */
    public int getRoadYStart() {
        return SCHEM_Y + roadY;
    }

}
