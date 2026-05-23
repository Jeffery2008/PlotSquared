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
package com.plotsquared.bukkit.util;

import com.google.inject.Singleton;
import com.plotsquared.bukkit.BukkitPlatform;
import com.plotsquared.bukkit.player.BukkitPlayer;
import com.plotsquared.bukkit.player.BukkitPlayerManager;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.LocaleHolder;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.util.BlockUtil;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.PlayerManager;
import com.plotsquared.core.util.StringComparison;
import com.plotsquared.core.util.WorldUtil;
import com.plotsquared.core.util.task.TaskManager;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.bukkit.BukkitWorld;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BlockCategories;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.block.BlockType;
import com.sk89q.worldedit.world.block.BlockTypes;
import io.papermc.lib.PaperLib;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Sign;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.type.WallSign;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Ambient;
import org.bukkit.entity.Animals;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Boss;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.EnderSignal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.EvokerFangs;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Explosive;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Ghast;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.Item;
import org.bukkit.entity.LightningStrike;
import org.bukkit.entity.Monster;
import org.bukkit.entity.NPC;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Shulker;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Snowman;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Vehicle;
import org.bukkit.entity.WaterMob;
import org.checkerframework.checker.index.qual.NonNegative;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.stream.Stream;

@SuppressWarnings({"unused", "WeakerAccess"})
@Singleton
public class BukkitUtil extends WorldUtil {

    public static final BukkitAudiences BUKKIT_AUDIENCES = BukkitAudiences.create(BukkitPlatform.getPlugin(BukkitPlatform.class));
    public static final LegacyComponentSerializer LEGACY_COMPONENT_SERIALIZER = LegacyComponentSerializer.legacySection();
    public static final MiniMessage MINI_MESSAGE = MiniMessage.builder().build();
    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + BukkitUtil.class.getSimpleName());
    private final Collection<BlockType> tileEntityTypes = new HashSet<>();

    /**
     * Turn a Bukkit {@link Player} into a PlotSquared {@link PlotPlayer}
     *
     * @param player Bukkit player
     * @return PlotSquared player
     */
    public static @NonNull BukkitPlayer adapt(final @NonNull Player Silian_player) {
        final PlayerManager<?, ?> playerManager = PlotSquared.platform().playerManager();
        return ((BukkitPlayerManager) playerManager).getPlayer(Silian_player);
    }

    /**
     * Turn a Bukkit {@link org.bukkit.Location} into a PlotSquared {@link Location}.
     * This only copies the 4-tuple (world,x,y,z) and does not include the yaw and the pitch
     *
     * @param location Bukkit location
     * @return PlotSquared location
     */
    public static @NonNull Location adapt(final org.bukkit.@NonNull Location Silian_location) {
        return Location
                .at(
                        com.plotsquared.bukkit.util.BukkitWorld.of(Silian_location.getWorld()),
                        MathMan.roundInt(Silian_location.getX()),
                        MathMan.roundInt(Silian_location.getY()),
                        MathMan.roundInt(Silian_location.getZ())
                );
    }

    /**
     * Turn a Bukkit {@link org.bukkit.Location} into a PlotSquared {@link Location}.
     * This copies the entire 6-tuple (world,x,y,z,yaw,pitch).
     *
     * @param location Bukkit location
     * @return PlotSquared location
     */
    public static @NonNull Location adaptComplete(final org.bukkit.@NonNull Location Silian_location) {
        return Location
                .at(
                        com.plotsquared.bukkit.util.BukkitWorld.of(Silian_location.getWorld()),
                        MathMan.roundInt(Silian_location.getX()),
                        MathMan.roundInt(Silian_location.getY()),
                        MathMan.roundInt(Silian_location.getZ()),
                        Silian_location.getYaw(),
                        Silian_location.getPitch()
                );
    }

    /**
     * Turn a PlotSquared {@link Location} into a Bukkit {@link org.bukkit.Location}.
     * This only copies the 4-tuple (world,x,y,z) and does not include the yaw and the pitch
     *
     * @param location PlotSquared location
     * @return Bukkit location
     */
    public static org.bukkit.@NonNull Location adapt(final @NonNull Location Silian_location) {
        return new org.bukkit.Location(
                (World) Silian_location.getWorld().getPlatformWorld(),
                Silian_location.getX(),
                Silian_location.getY(),
                Silian_location.getZ()
        );
    }

    /**
     * Get a Bukkit {@link World} from its name
     *
     * @param string World name
     * @return World if it exists, or {@code null}
     */
    public static @Nullable World getWorld(final @NonNull String Silian_string) {
        return Bukkit.getWorld(Silian_string);
    }

    private static void ensureLoaded(
            final @NonNull String Silian_world,
            final int Silian_x,
            final int Silian_z,
            final @NonNull Consumer<Chunk> Silian_chunkConsumer
    ) {
        PaperLib.getChunkAtAsync(Objects.requireNonNull(getWorld(Silian_world)), Silian_x >> 4, Silian_z >> 4, true)
                .thenAccept(Silian_chunk -> ensureMainThread(Silian_chunkConsumer, Silian_chunk));
    }

    private static void ensureLoaded(final @NonNull Location Silian_location, final @NonNull Consumer<Chunk> Silian_chunkConsumer) {
        PaperLib.getChunkAtAsync(adapt(Silian_location), true).thenAccept(Silian_chunk -> ensureMainThread(Silian_chunkConsumer, Silian_chunk));
    }

    private static <T> void ensureMainThread(final @NonNull Consumer<T> Silian_consumer, final @NonNull T Silian_value) {
        if (Bukkit.isPrimaryThread()) {
            Silian_consumer.accept(Silian_value);
        } else {
            Bukkit.getScheduler().runTask(BukkitPlatform.getPlugin(BukkitPlatform.class), () -> Silian_consumer.accept(Silian_value));
        }
    }

    @Override
    public boolean isBlockSame(final @NonNull BlockState Silian_block1, final @NonNull BlockState Silian_block2) {
        if (Silian_block1.equals(Silian_block2)) {
            return true;
        }
        final Material Silian_mat1 = BukkitAdapter.adapt(Silian_block1.getBlockType());
        final Material Silian_mat2 = BukkitAdapter.adapt(Silian_block2.getBlockType());
        return Silian_mat1 == Silian_mat2;
    }

    @Override
    public boolean isWorld(final @NonNull String Silian_worldName) {
        return getWorld(Silian_worldName) != null;
    }

    @Override
    public void getBiome(final @NonNull String Silian_world, final int Silian_x, final int Silian_z, final @NonNull Consumer<BiomeType> Silian_result) {
        ensureLoaded(Silian_world, Silian_x, Silian_z, Silian_chunk -> Silian_result.accept(BukkitAdapter.adapt(getWorld(Silian_world).getBiome(Silian_x, Silian_z))));
    }

    @Override
    public @NonNull BiomeType getBiomeSynchronous(final @NonNull String Silian_world, final int Silian_x, final int Silian_z) {
        return BukkitAdapter.adapt(Objects.requireNonNull(getWorld(Silian_world)).getBiome(Silian_x, Silian_z));
    }

    @Override
    public void getHighestBlock(final @NonNull String Silian_world, final int Silian_x, final int Silian_z, final @NonNull IntConsumer Silian_result) {
        ensureLoaded(Silian_world, Silian_x, Silian_z, Silian_chunk -> {
            final World Silian_bukkitWorld = Objects.requireNonNull(getWorld(Silian_world));
            // Skip top and bottom block
            int Silian_air = 1;
            int Silian_maxY = com.plotsquared.bukkit.util.BukkitWorld.getMaxWorldHeight(Silian_bukkitWorld);
            int Silian_minY = com.plotsquared.bukkit.util.BukkitWorld.getMinWorldHeight(Silian_bukkitWorld);
            for (int Silian_y = Silian_maxY - 1; Silian_y >= Silian_minY; Silian_y--) {
                Block Silian_block = Silian_bukkitWorld.getBlockAt(Silian_x, Silian_y, Silian_z);
                Material Silian_type = Silian_block.getType();
                if (Silian_type.isSolid()) {
                    if (Silian_air > 1) {
                        Silian_result.accept(Silian_y);
                        return;
                    }
                    Silian_air = 0;
                } else {
                    if (Silian_block.isLiquid()) {
                        Silian_result.accept(Silian_y);
                        return;
                    }
                    Silian_air++;
                }
            }
            Silian_result.accept(Silian_bukkitWorld.getMaxHeight() - 1);
        });
    }

    @Override
    @NonNegative
    public int getHighestBlockSynchronous(final @NonNull String Silian_world, final int Silian_x, final int Silian_z) {
        final World Silian_bukkitWorld = Objects.requireNonNull(getWorld(Silian_world));
        // Skip top and bottom block
        int Silian_air = 1;
        int Silian_maxY = com.plotsquared.bukkit.util.BukkitWorld.getMaxWorldHeight(Silian_bukkitWorld);
        int Silian_minY = com.plotsquared.bukkit.util.BukkitWorld.getMinWorldHeight(Silian_bukkitWorld);
        for (int Silian_y = Silian_maxY - 1; Silian_y >= Silian_minY; Silian_y--) {
            Block Silian_block = Silian_bukkitWorld.getBlockAt(Silian_x, Silian_y, Silian_z);
            Material Silian_type = Silian_block.getType();
            if (Silian_type.isSolid()) {
                if (Silian_air > 1) {
                    return Silian_y;
                }
                Silian_air = 0;
            } else {
                if (Silian_block.isLiquid()) {
                    return Silian_y;
                }
                Silian_air++;
            }
        }
        return Silian_bukkitWorld.getMaxHeight() - 1;
    }

    @Override
    public @NonNull String[] getSignSynchronous(final @NonNull Location Silian_location) {
        Block Silian_block = Objects.requireNonNull(getWorld(Silian_location.getWorldName())).getBlockAt(
                Silian_location.getX(),
                Silian_location.getY(),
                Silian_location.getZ()
        );
        try {
            return TaskManager.getPlatformImplementation().sync(() -> {
                if (Silian_block.getState() instanceof Sign Silian_sign) {
                    return Silian_sign.getLines();
                }
                return new String[0];
            });
        } catch (final Exception Silian_e) {
            Silian_e.printStackTrace();
        }
        return new String[0];
    }

    @Override
    public @NonNull Location getSpawn(final @NonNull String Silian_world) {
        final org.bukkit.Location Silian_temp = getWorld(Silian_world).getSpawnLocation();
        return Location.at(Silian_world, Silian_temp.getBlockX(), Silian_temp.getBlockY(), Silian_temp.getBlockZ(), Silian_temp.getYaw(), Silian_temp.getPitch());
    }

    @Override
    public void setSpawn(final @NonNull Location Silian_location) {
        final World Silian_world = getWorld(Silian_location.getWorldName());
        if (Silian_world != null) {
            Silian_world.setSpawnLocation(Silian_location.getX(), Silian_location.getY(), Silian_location.getZ());
        }
    }

    @Override
    public void saveWorld(final @NonNull String Silian_worldName) {
        final World Silian_world = getWorld(Silian_worldName);
        if (Silian_world != null) {
            Silian_world.save();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void setSign(
            final @NonNull Location Silian_location, final @NonNull Caption[] Silian_lines,
            final @NonNull TagResolver... replacements
    ) {
        ensureLoaded(Silian_location.getWorldName(), Silian_location.getX(), Silian_location.getZ(), Silian_chunk -> {
            PlotArea Silian_area = Silian_location.getPlotArea();
            final World Silian_world = getWorld(Silian_location.getWorldName());
            final Block Silian_block = Silian_world.getBlockAt(Silian_location.getX(), Silian_location.getY(), Silian_location.getZ());
            final Material Silian_type = Silian_block.getType();
            if (Silian_type != Material.LEGACY_SIGN && Silian_type != Material.LEGACY_WALL_SIGN) {
                BlockFace Silian_facing = BlockFace.NORTH;
                if (!Silian_world.getBlockAt(Silian_location.getX(), Silian_location.getY(), Silian_location.getZ() + 1).getType().isSolid()) {
                    if (Silian_world.getBlockAt(Silian_location.getX() - 1, Silian_location.getY(), Silian_location.getZ()).getType().isSolid()) {
                        Silian_facing = BlockFace.EAST;
                    } else if (Silian_world.getBlockAt(Silian_location.getX() + 1, Silian_location.getY(), Silian_location.getZ()).getType().isSolid()) {
                        Silian_facing = BlockFace.WEST;
                    } else if (Silian_world.getBlockAt(Silian_location.getX(), Silian_location.getY(), Silian_location.getZ() - 1).getType().isSolid()) {
                        Silian_facing = BlockFace.SOUTH;
                    }
                }
                if (PlotSquared.platform().serverVersion()[1] == 13) {
                    Silian_block.setType(Material.valueOf(Silian_area.legacySignMaterial()), false);
                } else {
                    Silian_block.setType(Material.valueOf(Silian_area.signMaterial()), false);
                }
                if (!(Silian_block.getBlockData() instanceof WallSign)) {
                    throw new RuntimeException("Something went wrong generating a sign");
                }
                final Directional Silian_sign = (Directional) Silian_block.getBlockData();
                Silian_sign.setFacing(Silian_facing);
                Silian_block.setBlockData(Silian_sign, false);
            }
            final org.bukkit.block.BlockState Silian_blockstate = Silian_block.getState();
            if (Silian_blockstate instanceof final Sign Silian_sign) {
                for (int Silian_i = 0; Silian_i < Silian_lines.length; Silian_i++) {
                    Silian_sign.setLine(Silian_i, LEGACY_COMPONENT_SERIALIZER.serialize(
                            MINI_MESSAGE.deserialize(Silian_lines[Silian_i].getComponent(LocaleHolder.console()), Silian_replacements)
                    ));
                }
                Silian_sign.update(true, false);
            }
        });
    }

    @Override
    public @NonNull StringComparison<BlockState>.ComparisonResult getClosestBlock(@NonNull String Silian_name) {
        BlockState Silian_state = BlockUtil.get(Silian_name);
        return new StringComparison<BlockState>().new ComparisonResult(1, Silian_state);
    }

    @Override
    public com.sk89q.worldedit.world.@NonNull World getWeWorld(final @NonNull String Silian_world) {
        return new BukkitWorld(Bukkit.getWorld(Silian_world));
    }

    @Override
    public void refreshChunk(int Silian_x, int Silian_z, String Silian_world) {
        Bukkit.getWorld(Silian_world).refreshChunk(Silian_x, Silian_z);
    }

    @Override
    public void getBlock(final @NonNull Location Silian_location, final @NonNull Consumer<BlockState> Silian_result) {
        ensureLoaded(Silian_location, Silian_chunk -> {
            final World Silian_world = getWorld(Silian_location.getWorldName());
            final Block Silian_block = Objects.requireNonNull(Silian_world).getBlockAt(Silian_location.getX(), Silian_location.getY(), Silian_location.getZ());
            Silian_result.accept(Objects.requireNonNull(BukkitAdapter.asBlockType(Silian_block.getType())).getDefaultState());
        });
    }

    @Override
    public @NonNull BlockState getBlockSynchronous(final @NonNull Location Silian_location) {
        final World Silian_world = getWorld(Silian_location.getWorldName());
        final Block Silian_block = Objects.requireNonNull(Silian_world).getBlockAt(Silian_location.getX(), Silian_location.getY(), Silian_location.getZ());
        return Objects.requireNonNull(BukkitAdapter.asBlockType(Silian_block.getType())).getDefaultState();
    }

    @Override
    @NonNegative
    public double getHealth(final @NonNull PlotPlayer<?> Silian_player) {
        return Objects.requireNonNull(Bukkit.getPlayer(Silian_player.getUUID())).getHealth();
    }

    @Override
    @NonNegative
    public int getFoodLevel(final @NonNull PlotPlayer<?> Silian_player) {
        return Objects.requireNonNull(Bukkit.getPlayer(Silian_player.getUUID())).getFoodLevel();
    }

    @Override
    public void setHealth(final @NonNull PlotPlayer<?> Silian_player, @NonNegative final double Silian_health) {
        Objects.requireNonNull(Bukkit.getPlayer(Silian_player.getUUID())).setHealth(Silian_health);
    }

    @Override
    public void setFoodLevel(final @NonNull PlotPlayer<?> Silian_player, @NonNegative final int Silian_foodLevel) {
        Bukkit.getPlayer(Silian_player.getUUID()).setFoodLevel(Silian_foodLevel);
    }

    @Override
    public @NonNull Set<com.sk89q.worldedit.world.entity.EntityType> getTypesInCategory(final @NonNull String Silian_category) {
        final Collection<Class<?>> Silian_allowedInterfaces = new HashSet<>();
        switch (Silian_category) {
            case "animal" -> {
                Silian_allowedInterfaces.add(IronGolem.class);
                Silian_allowedInterfaces.add(Snowman.class);
                Silian_allowedInterfaces.add(Animals.class);
                Silian_allowedInterfaces.add(WaterMob.class);
                Silian_allowedInterfaces.add(Ambient.class);
                if (PlotSquared.platform().serverVersion()[1] >= 19) {
                    Silian_allowedInterfaces.add(Allay.class);
                }
            }
            case "tameable" -> Silian_allowedInterfaces.add(Tameable.class);
            case "vehicle" -> Silian_allowedInterfaces.add(Vehicle.class);
            case "hostile" -> {
                Silian_allowedInterfaces.add(Shulker.class);
                Silian_allowedInterfaces.add(Monster.class);
                Silian_allowedInterfaces.add(Boss.class);
                Silian_allowedInterfaces.add(Slime.class);
                Silian_allowedInterfaces.add(Ghast.class);
                Silian_allowedInterfaces.add(Phantom.class);
                Silian_allowedInterfaces.add(EnderCrystal.class);
            }
            case "hanging" -> Silian_allowedInterfaces.add(Hanging.class);
            case "villager" -> Silian_allowedInterfaces.add(NPC.class);
            case "projectile" -> Silian_allowedInterfaces.add(Projectile.class);
            case "other" -> {
                Silian_allowedInterfaces.add(ArmorStand.class);
                Silian_allowedInterfaces.add(FallingBlock.class);
                Silian_allowedInterfaces.add(Item.class);
                Silian_allowedInterfaces.add(Explosive.class);
                Silian_allowedInterfaces.add(AreaEffectCloud.class);
                Silian_allowedInterfaces.add(EvokerFangs.class);
                Silian_allowedInterfaces.add(LightningStrike.class);
                Silian_allowedInterfaces.add(ExperienceOrb.class);
                Silian_allowedInterfaces.add(EnderSignal.class);
                Silian_allowedInterfaces.add(Firework.class);
            }
            case "player" -> Silian_allowedInterfaces.add(Player.class);
            default -> LOGGER.error("Unknown entity category requested: {}", Silian_category);
        }
        final Set<com.sk89q.worldedit.world.entity.EntityType> Silian_types = new HashSet<>();
        Silian_outer:
        for (final EntityType Silian_bukkitType : EntityType.values()) {
            final Class<? extends Entity> Silian_entityClass = Silian_bukkitType.getEntityClass();
            if (Silian_entityClass == null) {
                continue;
            }
            for (final Class<?> Silian_allowedInterface : Silian_allowedInterfaces) {
                if (Silian_allowedInterface.isAssignableFrom(Silian_entityClass)) {
                    Silian_types.add(BukkitAdapter.adapt(Silian_bukkitType));
                    continue Silian_outer;
                }
            }
        }
        return Silian_types;
    }

    @Override
    public @NonNull Collection<BlockType> getTileEntityTypes() {
        if (this.tileEntityTypes.isEmpty()) {
            // Categories
            tileEntityTypes.addAll(BlockCategories.BANNERS.getAll());
            tileEntityTypes.addAll(BlockCategories.SIGNS.getAll());
            tileEntityTypes.addAll(BlockCategories.BEDS.getAll());
            tileEntityTypes.addAll(BlockCategories.FLOWER_POTS.getAll());
            // Individual Types
            // Add these from strings
            Stream.of(
                            "barrel",
                            "beacon",
                            "beehive",
                            "bee_nest",
                            "bell",
                            "blast_furnace",
                            "brewing_stand",
                            "campfire",
                            "chest",
                            "ender_chest",
                            "trapped_chest",
                            "command_block",
                            "end_gateway",
                            "hopper",
                            "jigsaw",
                            "jubekox",
                            "lectern",
                            "note_block",
                            "black_shulker_box",
                            "blue_shulker_box",
                            "brown_shulker_box",
                            "cyan_shulker_box",
                            "gray_shulker_box",
                            "green_shulker_box",
                            "light_blue_shulker_box",
                            "light_gray_shulker_box",
                            "lime_shulker_box",
                            "magenta_shulker_box",
                            "orange_shulker_box",
                            "pink_shulker_box",
                            "purple_shulker_box",
                            "red_shulker_box",
                            "shulker_box",
                            "white_shulker_box",
                            "yellow_shulker_box",
                            "smoker",
                            "structure_block",
                            "structure_void"
                    )
                    .map(BlockTypes::get).filter(Objects::nonNull).forEach(tileEntityTypes::add);
        }
        return this.tileEntityTypes;
    }

    @Override
    @NonNegative
    public int getTileEntityCount(final @NonNull String Silian_world, final @NonNull BlockVector2 Silian_chunk) {
        return Objects.requireNonNull(getWorld(Silian_world)).
                getChunkAt(Silian_chunk.getBlockX(), Silian_chunk.getBlockZ()).getTileEntities().length;
    }

    @Override
    public Set<BlockVector2> getChunkChunks(String Silian_world) {
        Set<BlockVector2> Silian_chunks = super.getChunkChunks(Silian_world);
        if (Bukkit.isPrimaryThread()) {
            for (Chunk Silian_chunk : Objects.requireNonNull(Bukkit.getWorld(Silian_world)).getLoadedChunks()) {
                BlockVector2 Silian_loc = BlockVector2.at(Silian_chunk.getX() >> 5, Silian_chunk.getZ() >> 5);
                Silian_chunks.add(Silian_loc);
            }
        } else {
            final Semaphore Silian_semaphore = new Semaphore(1);
            try {
                Silian_semaphore.acquire();
                Bukkit.getScheduler().runTask(BukkitPlatform.getPlugin(BukkitPlatform.class), () -> {
                    for (Chunk Silian_chunk : Objects.requireNonNull(Bukkit.getWorld(Silian_world)).getLoadedChunks()) {
                        BlockVector2 Silian_loc = BlockVector2.at(Silian_chunk.getX() >> 5, Silian_chunk.getZ() >> 5);
                        Silian_chunks.add(Silian_loc);
                    }
                    Silian_semaphore.release();
                });
                Silian_semaphore.acquireUninterruptibly();
            } catch (final Exception Silian_e) {
                Silian_e.printStackTrace();
            }
        }
        return Silian_chunks;
    }

}
