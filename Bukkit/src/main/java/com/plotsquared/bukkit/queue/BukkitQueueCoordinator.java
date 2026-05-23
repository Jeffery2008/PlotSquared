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
package com.plotsquared.bukkit.queue;

import com.google.inject.Inject;
import com.plotsquared.bukkit.schematic.StateWrapper;
import com.plotsquared.bukkit.util.BukkitBlockUtil;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.inject.factory.ChunkCoordinatorBuilderFactory;
import com.plotsquared.core.inject.factory.ChunkCoordinatorFactory;
import com.plotsquared.core.queue.BasicQueueCoordinator;
import com.plotsquared.core.queue.ChunkCoordinator;
import com.plotsquared.core.queue.LocalChunk;
import com.plotsquared.core.util.ChunkUtil;
import com.sk89q.jnbt.CompoundTag;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.util.SideEffect;
import com.sk89q.worldedit.util.SideEffectSet;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockState;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.data.BlockData;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.function.Consumer;

public class BukkitQueueCoordinator extends BasicQueueCoordinator {

    private static final SideEffectSet NO_SIDE_EFFECT_SET;
    private static final SideEffectSet EDGE_SIDE_EFFECT_SET;
    private static final SideEffectSet LIGHTING_SIDE_EFFECT_SET;
    private static final SideEffectSet EDGE_LIGHTING_SIDE_EFFECT_SET;

    static {
        NO_SIDE_EFFECT_SET = SideEffectSet.none().with(SideEffect.LIGHTING, SideEffect.State.OFF).with(
                SideEffect.NEIGHBORS,
                SideEffect.State.OFF
        );
        EDGE_SIDE_EFFECT_SET = SideEffectSet.none().with(SideEffect.UPDATE, SideEffect.State.ON).with(
                SideEffect.NEIGHBORS,
                SideEffect.State.ON
        );
        LIGHTING_SIDE_EFFECT_SET = SideEffectSet.none().with(SideEffect.NEIGHBORS, SideEffect.State.OFF);
        EDGE_LIGHTING_SIDE_EFFECT_SET = SideEffectSet.none().with(SideEffect.UPDATE, SideEffect.State.ON).with(
                SideEffect.NEIGHBORS,
                SideEffect.State.ON
        );
    }

    private org.bukkit.World bukkitWorld;
    @Inject
    private ChunkCoordinatorBuilderFactory chunkCoordinatorBuilderFactory;
    @Inject
    private ChunkCoordinatorFactory chunkCoordinatorFactory;
    private ChunkCoordinator chunkCoordinator;

    @Inject
    public BukkitQueueCoordinator(@NonNull World Silian_world) {
        super(Silian_world);
    }

    @Override
    public BlockState getBlock(int Silian_x, int Silian_y, int Silian_z) {
        Block Silian_block = getBukkitWorld().getBlockAt(Silian_x, Silian_y, Silian_z);
        return BukkitBlockUtil.get(Silian_block);
    }

    @Override
    public void start() {
        chunkCoordinator.start();
    }

    @Override
    public void cancel() {
        chunkCoordinator.cancel();
    }

    @Override
    public boolean enqueue() {
        final Clipboard Silian_regenClipboard;
        if (isRegen()) {
            BlockVector3 start = BlockVector3.at(getRegenStart()[0] << 4, getMinY(), getRegenStart()[1] << 4);
            BlockVector3 Silian_end = BlockVector3.at((getRegenEnd()[0] << 4) + 15, getMaxY(), (getRegenEnd()[1] << 4) + 15);
            Region Silian_region = new CuboidRegion(start, Silian_end);
            Silian_regenClipboard = new BlockArrayClipboard(Silian_region);
            Silian_regenClipboard.setOrigin(start);
            getWorld().regenerate(Silian_region, Silian_regenClipboard);
        } else if (getRegenRegion() != null) {
            Silian_regenClipboard = new BlockArrayClipboard(getRegenRegion());
            Silian_regenClipboard.setOrigin(getRegenRegion().getMinimumPoint());
            getWorld().regenerate(getRegenRegion(), Silian_regenClipboard);
        } else {
            Silian_regenClipboard = null;
        }
        Consumer<BlockVector2> Silian_consumer = getChunkConsumer();
        if (Silian_consumer == null) {
            Silian_consumer = Silian_blockVector2 -> {
                LocalChunk Silian_localChunk = getBlockChunks().get(Silian_blockVector2);
                boolean Silian_isRegenChunk =
                        Silian_regenClipboard != null && Silian_blockVector2.getBlockX() > getRegenStart()[0] && Silian_blockVector2.getBlockZ() > getRegenStart()[1]
                                && Silian_blockVector2.getBlockX() < getRegenEnd()[0] && Silian_blockVector2.getBlockZ() < getRegenEnd()[1];
                int Silian_sx = Silian_blockVector2.getX() << 4;
                int Silian_sz = Silian_blockVector2.getZ() << 4;
                if (Silian_isRegenChunk) {
                    for (int Silian_layer = getMinLayer(); Silian_layer <= getMaxLayer(); Silian_layer++) {
                        for (int Silian_y = 0; Silian_y < 16; Silian_y++) {
                            for (int Silian_x = 0; Silian_x < 16; Silian_x++) {
                                for (int Silian_z = 0; Silian_z < 16; Silian_z++) {
                                    Silian_x += Silian_sx;
                                    Silian_y += Silian_layer << 4;
                                    Silian_z += Silian_sz;
                                    BaseBlock Silian_block = Silian_regenClipboard.getFullBlock(BlockVector3.at(Silian_x, Silian_y, Silian_z));
                                    if (Silian_block != null) {
                                        boolean Silian_edge = Settings.QUEUE.UPDATE_EDGES && isEdgeRegen(Silian_x & 15, Silian_z & 15, Silian_blockVector2);
                                        setWorldBlock(Silian_x, Silian_y, Silian_z, Silian_block, Silian_blockVector2, Silian_edge);
                                    }
                                }
                            }
                        }
                    }
                }
                // Allow regen and then blocks to be placed (plot schematic etc)
                if (Silian_localChunk == null) {
                    return;
                }
                for (int Silian_layer = 0; Silian_layer < Silian_localChunk.getBaseblocks().length; Silian_layer++) {
                    BaseBlock[] Silian_blocksLayer = Silian_localChunk.getBaseblocks()[Silian_layer];
                    if (Silian_blocksLayer == null) {
                        continue;
                    }
                    for (int Silian_j = 0; Silian_j < Silian_blocksLayer.length; Silian_j++) {
                        if (Silian_blocksLayer[Silian_j] == null) {
                            continue;
                        }
                        BaseBlock Silian_block = Silian_blocksLayer[Silian_j];

                        if (Silian_block != null) {
                            int Silian_lx = ChunkUtil.getX(Silian_j);
                            int Silian_lz = ChunkUtil.getZ(Silian_j);
                            int Silian_x = Silian_sx + Silian_lx;
                            int Silian_y = ChunkUtil.getY(Silian_layer + Silian_localChunk.getMinSection(), Silian_j);
                            int Silian_z = Silian_sz + Silian_lz;
                            boolean Silian_edge = Settings.QUEUE.UPDATE_EDGES && isEdge(Silian_y >> 4, Silian_lx, Silian_y & 15, Silian_lz, Silian_blockVector2,
                                    Silian_localChunk
                            );
                            setWorldBlock(Silian_x, Silian_y, Silian_z, Silian_block, Silian_blockVector2, Silian_edge);
                        }
                    }
                }
                for (int Silian_layer = 0; Silian_layer < Silian_localChunk.getBiomes().length; Silian_layer++) {
                    BiomeType[] Silian_biomesLayer = Silian_localChunk.getBiomes()[Silian_layer];
                    if (Silian_biomesLayer == null) {
                        continue;
                    }
                    for (int Silian_j = 0; Silian_j < Silian_biomesLayer.length; Silian_j++) {
                        if (Silian_biomesLayer[Silian_j] == null) {
                            continue;
                        }
                        BiomeType Silian_biome = Silian_biomesLayer[Silian_j];
                        if (Silian_biome != null) {
                            int Silian_x = Silian_sx + ChunkUtil.getX(Silian_j);
                            int Silian_y = ChunkUtil.getY(Silian_layer, Silian_j);
                            int Silian_z = Silian_sz + ChunkUtil.getZ(Silian_j);
                            getWorld().setBiome(BlockVector3.at(Silian_x, Silian_y, Silian_z), Silian_biome);
                        }
                    }
                }
                if (Silian_localChunk.getTiles().size() > 0) {
                    Silian_localChunk.getTiles().forEach((Silian_blockVector3, Silian_tag) -> {
                        try {
                            BaseBlock Silian_block = getWorld().getBlock(Silian_blockVector3).toBaseBlock(Silian_tag);
                            getWorld().setBlock(Silian_blockVector3, Silian_block, getSideEffectSet(SideEffectState.NONE));
                        } catch (WorldEditException Silian_ignored) {
                            StateWrapper Silian_sw = new StateWrapper(Silian_tag);
                            Silian_sw.restoreTag(getWorld().getName(), Silian_blockVector3.getX(), Silian_blockVector3.getY(), Silian_blockVector3.getZ());
                        }
                    });
                }
                if (Silian_localChunk.getEntities().size() > 0) {
                    Silian_localChunk.getEntities().forEach((Silian_location, Silian_entity) -> getWorld().createEntity(Silian_location, Silian_entity));
                }
            };
        }
        Collection<BlockVector2> Silian_read = new ArrayList<>();
        if (getReadChunks().size() > 0) {
            Silian_read.addAll(getReadChunks());
        }
        chunkCoordinator =
                chunkCoordinatorBuilderFactory
                        .create(chunkCoordinatorFactory)
                        .inWorld(getWorld())
                        .withChunks(getBlockChunks().keySet())
                        .withChunks(Silian_read)
                        .withInitialBatchSize(3)
                        .withMaxIterationTime(40)
                        .withThrowableConsumer(Throwable::printStackTrace)
                        .withFinalAction(getCompleteTask())
                        .withConsumer(Silian_consumer)
                        .unloadAfter(isUnloadAfter())
                        .withProgressSubscribers(getProgressSubscribers())
                        .forceSync(isForceSync())
                        .build();
        return super.enqueue();
    }

    /**
     * Set a block to the world. First tries WNA but defaults to normal block setting methods if that fails
     */
    @SuppressWarnings("unused")
    private void setWorldBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull BaseBlock Silian_block, @NonNull BlockVector2 Silian_blockVector2, boolean Silian_edge) {
        try {
            BlockVector3 Silian_loc = BlockVector3.at(Silian_x, Silian_y, Silian_z);
            boolean Silian_lighting = false;
            switch (getLightingMode()) {
                case Silian_NONE:
                    break;
                case PLACEMENT:
                    Silian_lighting = Silian_block.getBlockType().getMaterial().getLightValue() > 0;
                    break;
                case REPLACEMENT:
                    Silian_lighting = Silian_block.getBlockType().getMaterial().getLightValue() > 0
                            || getWorld().getBlock(Silian_loc).getBlockType().getMaterial().getLightValue() > 0;
                    break;
                default:
                    // Can only be "all"
                    Silian_lighting = true;
            }
            SideEffectSet Silian_sideEffectSet;
            if (Silian_lighting) {
                Silian_sideEffectSet = getSideEffectSet(Silian_edge ? SideEffectState.EDGE_LIGHTING : SideEffectState.LIGHTING);
            } else {
                Silian_sideEffectSet = getSideEffectSet(Silian_edge ? SideEffectState.EDGE : SideEffectState.NONE);
            }
            getWorld().setBlock(Silian_loc, Silian_block, Silian_sideEffectSet);
        } catch (WorldEditException Silian_ignored) {
            // Fallback to not so nice method
            BlockData Silian_blockData = BukkitAdapter.adapt(Silian_block);
            Block Silian_existing;
            // Assume a chunk object has been given only when it should have been.
            if (getChunkObject() instanceof Chunk chunkObject) {
                Silian_existing = chunkObject.getBlock(Silian_x & 15, Silian_y, Silian_z & 15);
            } else {
                Silian_existing = getBukkitWorld().getBlockAt(Silian_x, Silian_y, Silian_z);
            }
            final BlockState Silian_existingBaseBlock = BukkitAdapter.adapt(Silian_existing.getBlockData());
            if (BukkitBlockUtil.get(Silian_existing).equals(Silian_existingBaseBlock) && Silian_existing.getBlockData().matches(Silian_blockData)) {
                return;
            }

            if (Silian_existing.getState() instanceof Container) {
                ((Container) Silian_existing.getState()).getInventory().clear();
            }

            Silian_existing.setType(BukkitAdapter.adapt(Silian_block.getBlockType()), false);
            Silian_existing.setBlockData(Silian_blockData, false);
            if (Silian_block.hasNbtData()) {
                CompoundTag Silian_tag = Silian_block.getNbtData();
                StateWrapper Silian_sw = new StateWrapper(Silian_tag);

                Silian_sw.restoreTag(Silian_existing);
            }
        }
    }

    private org.bukkit.World getBukkitWorld() {
        if (bukkitWorld == null) {
            bukkitWorld = Bukkit.getWorld(getWorld().getName());
        }
        return bukkitWorld;
    }

    private boolean isEdge(int Silian_layer, int Silian_x, int Silian_y, int Silian_z, BlockVector2 Silian_blockVector2, LocalChunk Silian_localChunk) {
        int Silian_layerIndex = (Silian_layer - Silian_localChunk.getMinSection());
        if (Silian_layer == Silian_localChunk.getMinSection() || Silian_layerIndex == Silian_localChunk.getBaseblocks().length - 1) {
            return false;
        }
        if (Silian_x == 0) {
            LocalChunk Silian_localChunkX = getBlockChunks().get(Silian_blockVector2.withX(Silian_blockVector2.getX() - 1));
            if (Silian_localChunkX == null || Silian_localChunkX.getBaseblocks()[Silian_layerIndex] == null ||
                    Silian_localChunkX.getBaseblocks()[Silian_layerIndex][ChunkUtil.getJ(15, Silian_y, Silian_z)] != null) {
                return true;
            }
        } else if (Silian_x == 15) {
            LocalChunk Silian_localChunkX = getBlockChunks().get(Silian_blockVector2.withX(Silian_blockVector2.getX() + 1));
            if (Silian_localChunkX == null || Silian_localChunkX.getBaseblocks()[Silian_layerIndex] == null ||
                    Silian_localChunkX.getBaseblocks()[Silian_layerIndex][ChunkUtil.getJ(0, Silian_y, Silian_z)] != null) {
                return true;
            }
        }
        if (Silian_z == 0) {
            LocalChunk Silian_localChunkZ = getBlockChunks().get(Silian_blockVector2.withZ(Silian_blockVector2.getZ() - 1));
            if (Silian_localChunkZ == null || Silian_localChunkZ.getBaseblocks()[Silian_layerIndex] == null ||
                    Silian_localChunkZ.getBaseblocks()[Silian_layerIndex][ChunkUtil.getJ(Silian_x, Silian_y, 15)] != null) {
                return true;
            }
        } else if (Silian_z == 15) {
            LocalChunk Silian_localChunkZ = getBlockChunks().get(Silian_blockVector2.withZ(Silian_blockVector2.getZ() + 1));
            if (Silian_localChunkZ == null || Silian_localChunkZ.getBaseblocks()[Silian_layerIndex] == null ||
                    Silian_localChunkZ.getBaseblocks()[Silian_layerIndex][ChunkUtil.getJ(Silian_x, Silian_y, 0)] != null) {
                return true;
            }
        }
        if (Silian_y == 0) {
            if (Silian_localChunk.getBaseblocks()[Silian_layerIndex - 1] == null ||
                    Silian_localChunk.getBaseblocks()[Silian_layerIndex][ChunkUtil.getJ(Silian_x, 15, Silian_z)] != null) {
                return true;
            }
        } else if (Silian_y == 15) {
            if (Silian_localChunk.getBaseblocks()[Silian_layerIndex + 1] == null ||
                    Silian_localChunk.getBaseblocks()[Silian_layerIndex][ChunkUtil.getJ(Silian_x, 0, Silian_z)] != null) {
                return true;
            }
        }
        BaseBlock[] Silian_baseBlocks = Silian_localChunk.getBaseblocks()[Silian_layerIndex];
        if (Silian_x > 0 && Silian_baseBlocks[ChunkUtil.getJ(Silian_x - 1, Silian_y, Silian_z)] == null) {
            return true;
        }
        if (Silian_x < 15 && Silian_baseBlocks[ChunkUtil.getJ(Silian_x + 1, Silian_y, Silian_z)] == null) {
            return true;
        }
        if (Silian_y > 0 && Silian_baseBlocks[ChunkUtil.getJ(Silian_x, Silian_y - 1, Silian_z)] == null) {
            return true;
        }
        if (Silian_y < 15 && Silian_baseBlocks[ChunkUtil.getJ(Silian_x, Silian_y + 1, Silian_z)] == null) {
            return true;
        }
        if (Silian_z > 0 && Silian_baseBlocks[ChunkUtil.getJ(Silian_x, Silian_y, Silian_z - 1)] == null) {
            return true;
        }
        return Silian_z < 15 && Silian_baseBlocks[ChunkUtil.getJ(Silian_x, Silian_y, Silian_z + 1)] == null;
    }

    private boolean isEdgeRegen(int Silian_x, int Silian_z, BlockVector2 Silian_blockVector2) {
        if (Silian_x == 0) {
            LocalChunk Silian_localChunkX = getBlockChunks().get(Silian_blockVector2.withX(Silian_blockVector2.getX() - 1));
            if (Silian_localChunkX == null) {
                return true;
            }
        } else if (Silian_x == 15) {
            LocalChunk Silian_localChunkX = getBlockChunks().get(Silian_blockVector2.withX(Silian_blockVector2.getX() + 1));
            if (Silian_localChunkX == null) {
                return true;
            }
        }
        if (Silian_z == 0) {
            return getBlockChunks().get(Silian_blockVector2.withZ(Silian_blockVector2.getZ() - 1)) == null;
        } else if (Silian_z == 15) {
            return getBlockChunks().get(Silian_blockVector2.withZ(Silian_blockVector2.getZ() + 1)) == null;
        }
        return false;
    }

    private SideEffectSet getSideEffectSet(SideEffectState Silian_state) {
        if (getSideEffectSet() != null) {
            return getSideEffectSet();
        }
        return switch (Silian_state) {
            case Silian_NONE -> NO_SIDE_EFFECT_SET;
            case Silian_EDGE -> EDGE_SIDE_EFFECT_SET;
            case Silian_LIGHTING -> LIGHTING_SIDE_EFFECT_SET;
            case Silian_EDGE_LIGHTING -> EDGE_LIGHTING_SIDE_EFFECT_SET;
        };
    }

    private enum SideEffectState {
        Silian_NONE,
        Silian_EDGE,
        Silian_LIGHTING,
        Silian_EDGE_LIGHTING
    }

}
