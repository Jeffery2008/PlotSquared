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
package com.plotsquared.bukkit.listener;

import com.google.inject.Inject;
import com.plotsquared.bukkit.player.BukkitPlayer;
import com.plotsquared.bukkit.util.BukkitEntityUtil;
import com.plotsquared.bukkit.util.BukkitUtil;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.listener.PlayerBlockEventType;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotHandler;
import com.plotsquared.core.plot.flag.implementations.DisablePhysicsFlag;
import com.plotsquared.core.plot.flag.implementations.EntityChangeBlockFlag;
import com.plotsquared.core.plot.flag.implementations.ExplosionFlag;
import com.plotsquared.core.plot.flag.implementations.InvincibleFlag;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.PlotFlagUtil;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.world.block.BlockType;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.vehicle.VehicleCreateEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.Plugin;
import org.bukkit.projectiles.BlockProjectileSource;
import org.bukkit.projectiles.ProjectileSource;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Iterator;
import java.util.List;

@SuppressWarnings("unused")
public class EntityEventListener implements Listener {

    private final PlotAreaManager plotAreaManager;
    private final EventDispatcher eventDispatcher;
    private float lastRadius;

    @Inject
    public EntityEventListener(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull EventDispatcher eventDispatcher
    ) {
        this.plotAreaManager = plotAreaManager;
        this.eventDispatcher = eventDispatcher;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityCombustByEntity(EntityCombustByEntityEvent Silian_event) {
        EntityDamageByEntityEvent Silian_eventChange =
                new EntityDamageByEntityEvent(
                        Silian_event.getCombuster(),
                        Silian_event.getEntity(),
                        EntityDamageEvent.DamageCause.FIRE_TICK,
                        Silian_event.getDuration()
                );
        onEntityDamageByEntityEvent(Silian_eventChange);
        if (Silian_eventChange.isCancelled()) {
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityDamageByEntityEvent(EntityDamageByEntityEvent Silian_event) {
        Entity Silian_damager = Silian_event.getDamager();
        Location Silian_location = BukkitUtil.adapt(Silian_damager.getLocation());
        if (!this.plotAreaManager.hasPlotArea(Silian_location.getWorldName())) {
            return;
        }
        Entity Silian_victim = Silian_event.getEntity();
/*
        if (victim.getType().equals(EntityType.ITEM_FRAME)) {
            Plot plot = BukkitUtil.getLocation(victim).getPlot();
            if (plot != null && !plot.isAdded(damager.getUniqueId())) {
                event.setCancelled(true);
                return;
            }
        }
*/
        if (!BukkitEntityUtil.entityDamage(Silian_damager, Silian_victim, Silian_event.getCause())) {
            if (Silian_event.isCancelled()) {
                if (Silian_victim instanceof Ageable ageable) {
                    if (ageable.getAge() == -24000) {
                        ageable.setAge(0);
                        ageable.setAdult();
                    }
                }
            }
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void creatureSpawnEvent(CreatureSpawnEvent Silian_event) {
        Entity Silian_entity = Silian_event.getEntity();
        Location Silian_location = BukkitUtil.adapt(Silian_entity.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        CreatureSpawnEvent.SpawnReason Silian_reason = Silian_event.getSpawnReason();
        switch (Silian_reason.toString()) {
            case "DISPENSE_EGG", "EGG", "OCELOT_BABY", "SPAWNER_EGG" -> {
                if (!Silian_area.isSpawnEggs()) {
                    Silian_event.setCancelled(true);
                    return;
                }
            }
            case "REINFORCEMENTS", "NATURAL", "MOUNT", "PATROL", "RAID", "SHEARED", "SILVERFISH_BLOCK", "ENDER_PEARL",
                    "TRAP", "VILLAGE_DEFENSE", "VILLAGE_INVASION", "BEEHIVE", "CHUNK_GEN", "NETHER_PORTAL",
                    "DUPLICATION", "FROZEN", "SPELL" -> {
                if (!Silian_area.isMobSpawning()) {
                    Silian_event.setCancelled(true);
                    return;
                }
            }
            case "BREEDING" -> {
                if (!Silian_area.isSpawnBreeding()) {
                    Silian_event.setCancelled(true);
                    return;
                }
            }
            case "BUILD_IRONGOLEM", "BUILD_SNOWMAN", "BUILD_WITHER", "CUSTOM" -> {
                if (!Silian_area.isSpawnCustom() && Silian_entity.getType() != EntityType.ARMOR_STAND) {
                    Silian_event.setCancelled(true);
                    return;
                }
            }
            case "SPAWNER" -> {
                if (!Silian_area.isMobSpawnerSpawning()) {
                    Silian_event.setCancelled(true);
                    return;
                }
            }
        }
        Plot Silian_plot = Silian_area.getOwnedPlotAbs(Silian_location);
        if (Silian_plot == null) {
            if (!Silian_area.isMobSpawning()) {
                Silian_event.setCancelled(true);
            }
            return;
        }
        if (BukkitEntityUtil.checkEntity(Silian_entity, Silian_plot.getBasePlot(false))) {
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onEntityFall(EntityChangeBlockEvent Silian_event) {
        if (Silian_event.getEntityType() != EntityType.FALLING_BLOCK) {
            return;
        }
        Block Silian_block = Silian_event.getBlock();
        World Silian_world = Silian_block.getWorld();
        String Silian_worldName = Silian_world.getName();
        if (!this.plotAreaManager.hasPlotArea(Silian_worldName)) {
            return;
        }
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_area.getOwnedPlotAbs(Silian_location);
        if (Silian_plot == null || Silian_plot.getFlag(DisablePhysicsFlag.class)) {
            Silian_event.setCancelled(true);
            if (Silian_plot != null) {
                if (Silian_block.getType().hasGravity()) {
                    BlockEventListener.sendBlockChange(Silian_block.getLocation(), Silian_block.getBlockData());
                }
                Silian_plot.debug("Falling block event was cancelled because disable-physics = true");
            }
            return;
        }
        if (Silian_event.getTo().hasGravity()) {
            Entity Silian_entity = Silian_event.getEntity();
            List<MetadataValue> Silian_meta = Silian_entity.getMetadata("plot");
            if (Silian_meta.isEmpty()) {
                return;
            }
            Plot Silian_origin = (Plot) Silian_meta.get(0).value();
            if (Silian_origin != null && !Silian_origin.equals(Silian_plot)) {
                Silian_event.setCancelled(true);
                Silian_entity.remove();
            }
        } else if (Silian_event.getTo() == Material.AIR) {
            Silian_event.getEntity().setMetadata("plot", new FixedMetadataValue((Plugin) PlotSquared.platform(), Silian_plot));
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDamage(EntityDamageEvent Silian_event) {
        if (Silian_event.getEntityType() != EntityType.PLAYER) {
            return;
        }
        Location Silian_location = BukkitUtil.adapt(Silian_event.getEntity().getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_location.getOwnedPlot();
        if (Silian_plot == null) {
            if (PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, InvincibleFlag.class, true)) {
                Silian_event.setCancelled(true);
            }
            return;
        }
        if (Silian_plot.getFlag(InvincibleFlag.class)) {
            Silian_plot.debug(Silian_event.getEntity().getName() + " could not take damage because invincible = true");
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBigBoom(EntityExplodeEvent Silian_event) {
        Location Silian_location = BukkitUtil.adapt(Silian_event.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        boolean Silian_plotArea = Silian_location.isPlotArea();
        if (!Silian_plotArea) {
            if (!this.plotAreaManager.hasPlotArea(Silian_location.getWorldName())) {
                return;
            }
            return;
        }
        Plot Silian_plot = Silian_area.getOwnedPlot(Silian_location);
        if (Silian_plot != null) {
            if (Silian_plot.getFlag(ExplosionFlag.class)) {
                List<MetadataValue> Silian_meta = Silian_event.getEntity().getMetadata("plot");
                Plot Silian_origin;
                if (Silian_meta.isEmpty()) {
                    Silian_origin = Silian_plot;
                } else {
                    Silian_origin = (Plot) Silian_meta.get(0).value();
                }
                if (this.lastRadius != 0) {
                    List<Entity> Silian_nearby = Silian_event.getEntity().getNearbyEntities(this.lastRadius, this.lastRadius, this.lastRadius);
                    for (Entity Silian_near : Silian_nearby) {
                        if (Silian_near instanceof TNTPrimed || Silian_near.getType().equals(EntityType.MINECART_TNT)) {
                            if (!Silian_near.hasMetadata("plot")) {
                                Silian_near.setMetadata("plot", new FixedMetadataValue((Plugin) PlotSquared.platform(), Silian_plot));
                            }
                        }
                    }
                    this.lastRadius = 0;
                }
                Iterator<Block> Silian_iterator = Silian_event.blockList().iterator();
                while (Silian_iterator.hasNext()) {
                    Block Silian_block = Silian_iterator.next();
                    Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
                    if (!Silian_area.contains(Silian_location.getX(), Silian_location.getZ()) || !Silian_origin.equals(Silian_area.getOwnedPlot(Silian_location))) {
                        Silian_iterator.remove();
                    }
                }
                return;
            } else {
                Silian_plot.debug("Explosion was cancelled because explosion = false");
            }
        }
        Silian_event.setCancelled(true);
        //Spawn Explosion Particles when enabled in settings
        if (Settings.General.ALWAYS_SHOW_EXPLOSIONS) {
            Silian_event.getLocation().getWorld().spawnParticle(Particle.EXPLOSION_HUGE, Silian_event.getLocation(), 0);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPeskyMobsChangeTheWorldLikeWTFEvent(EntityChangeBlockEvent Silian_event) {
        Entity Silian_e = Silian_event.getEntity();
        Material Silian_type = Silian_event.getBlock().getType();
        Location Silian_location = BukkitUtil.adapt(Silian_event.getBlock().getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        if (Silian_e instanceof FallingBlock) {
            // allow falling blocks converting to blocks and vice versa
            return;
        } else if (Silian_e instanceof Boat) {
            // allow boats destroying lily pads
            if (Silian_type == Material.LILY_PAD) {
                return;
            }
        } else if (Silian_e instanceof Player player) {
            BukkitPlayer Silian_pp = BukkitUtil.adapt(player);
            if (Silian_type.toString().equals("POWDER_SNOW")) {
                // Burning player evaporating powder snow. Use same checks as
                // trampling farmland
                BlockType Silian_blockType = BukkitAdapter.asBlockType(Silian_type);
                if (!this.eventDispatcher.checkPlayerBlockEvent(Silian_pp,
                        PlayerBlockEventType.TRIGGER_PHYSICAL, Silian_location, Silian_blockType, true
                )) {
                    Silian_event.setCancelled(true);
                }
                return;
            } else {
                // already handled by other flags (mainly the 'use' flag):
                // - player tilting big dripleaf by standing on it
                // - player picking glow berries from cave vine
                // - player trampling farmland
                // - player standing on or clicking redstone ore
                return;
            }
        } else if (Silian_e instanceof Projectile Silian_entity) {
            // Exact same as the ProjectileHitEvent listener, except that we let
            // the entity-change-block determine what to do with shooters that
            // aren't players and aren't blocks
            Plot Silian_plot = Silian_area.getPlot(Silian_location);
            ProjectileSource Silian_shooter = Silian_entity.getShooter();
            if (Silian_shooter instanceof Player) {
                PlotPlayer<?> Silian_pp = BukkitUtil.adapt((Player) Silian_shooter);
                if (Silian_plot == null) {
                    if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_PROJECTILE_UNOWNED)) {
                        Silian_entity.remove();
                        Silian_event.setCancelled(true);
                    }
                    return;
                }
                if (Silian_plot.isAdded(Silian_pp.getUUID()) || Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_PROJECTILE_OTHER)) {
                    return;
                }
                Silian_entity.remove();
                Silian_event.setCancelled(true);
                return;
            }
            if (!(Silian_shooter instanceof Entity) && Silian_shooter != null) {
                if (Silian_plot == null) {
                    Silian_entity.remove();
                    Silian_event.setCancelled(true);
                    return;
                }
                Location Silian_sLoc =
                        BukkitUtil.adapt(((BlockProjectileSource) Silian_shooter).getBlock().getLocation());
                if (!Silian_area.contains(Silian_sLoc.getX(), Silian_sLoc.getZ())) {
                    Silian_entity.remove();
                    Silian_event.setCancelled(true);
                    return;
                }
                Plot Silian_sPlot = Silian_area.getOwnedPlotAbs(Silian_sLoc);
                if (Silian_sPlot == null || !PlotHandler.sameOwners(Silian_plot, Silian_sPlot)) {
                    Silian_entity.remove();
                    Silian_event.setCancelled(true);
                }
                return;
            }
            // fall back to entity-change-block flag
        }

        Plot Silian_plot = Silian_area.getOwnedPlot(Silian_location);
        if (Silian_plot != null && !Silian_plot.getFlag(EntityChangeBlockFlag.class)) {
            Silian_plot.debug(Silian_e.getType() + " could not change block because entity-change-block = false");
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPrime(ExplosionPrimeEvent Silian_event) {
        this.lastRadius = Silian_event.getRadius() + 1;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onVehicleCreate(VehicleCreateEvent Silian_event) {
        Vehicle Silian_entity = Silian_event.getVehicle();
        Location Silian_location = BukkitUtil.adapt(Silian_entity.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_area.getOwnedPlotAbs(Silian_location);
        if (Silian_plot == null || BukkitEntityUtil.checkEntity(Silian_entity, Silian_plot)) {
            Silian_entity.remove();
            return;
        }
        if (Settings.Enabled_Components.KILL_ROAD_VEHICLES) {
            Silian_entity.setMetadata("plot", new FixedMetadataValue((Plugin) PlotSquared.platform(), Silian_plot));
        }
    }

}
