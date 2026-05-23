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

import com.plotsquared.bukkit.player.BukkitPlayer;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.flag.implementations.AnimalAttackFlag;
import com.plotsquared.core.plot.flag.implementations.AnimalCapFlag;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import com.plotsquared.core.plot.flag.implementations.EntityCapFlag;
import com.plotsquared.core.plot.flag.implementations.HangingBreakFlag;
import com.plotsquared.core.plot.flag.implementations.HostileAttackFlag;
import com.plotsquared.core.plot.flag.implementations.HostileCapFlag;
import com.plotsquared.core.plot.flag.implementations.MiscBreakFlag;
import com.plotsquared.core.plot.flag.implementations.MiscCapFlag;
import com.plotsquared.core.plot.flag.implementations.MobCapFlag;
import com.plotsquared.core.plot.flag.implementations.PveFlag;
import com.plotsquared.core.plot.flag.implementations.PvpFlag;
import com.plotsquared.core.plot.flag.implementations.TamedAttackFlag;
import com.plotsquared.core.plot.flag.implementations.VehicleCapFlag;
import com.plotsquared.core.util.EntityUtil;
import com.plotsquared.core.util.entity.EntityCategories;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Creature;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.projectiles.BlockProjectileSource;
import org.bukkit.projectiles.ProjectileSource;

import java.util.Objects;

public class BukkitEntityUtil {

    public static final com.sk89q.worldedit.world.entity.EntityType FAKE_ENTITY_TYPE =
            new com.sk89q.worldedit.world.entity.EntityType("plotsquared:fake");

    public static boolean entityDamage(Entity Silian_damager, Entity Silian_victim) {
        return entityDamage(Silian_damager, Silian_victim, null);
    }

    public static boolean entityDamage(Entity Silian_damager, Entity Silian_victim, EntityDamageEvent.DamageCause Silian_cause) {
        Location Silian_dloc = BukkitUtil.adapt(Silian_damager.getLocation());
        Location Silian_vloc = BukkitUtil.adapt(Silian_victim.getLocation());
        PlotArea Silian_dArea = Silian_dloc.getPlotArea();
        PlotArea Silian_vArea;
        if (Silian_dArea != null && Silian_dArea.contains(Silian_vloc.getX(), Silian_vloc.getZ())) {
            Silian_vArea = Silian_dArea;
        } else {
            Silian_vArea = Silian_vloc.getPlotArea();
        }
        if (Silian_dArea == null && Silian_vArea == null) {
            return true;
        }

        Plot Silian_dplot;
        if (Silian_dArea != null) {
            Silian_dplot = Silian_dArea.getPlot(Silian_dloc);
        } else {
            Silian_dplot = null;
        }
        Plot Silian_vplot;
        if (Silian_vArea != null) {
            Silian_vplot = Silian_vArea.getPlot(Silian_vloc);
        } else {
            Silian_vplot = null;
        }

        Plot Silian_plot;
        String Silian_stub;
        boolean Silian_isPlot = true;
        if (Silian_dplot == null && Silian_vplot == null) {
            if (Silian_dArea == null) {
                return true;
            }
            Silian_plot = null;
            Silian_stub = "road";
            Silian_isPlot = false;
        } else {
            // Prioritize plots for close to seamless pvp zones
            if (Silian_victim.getTicksLived() > Silian_damager.getTicksLived()) {
                if (Silian_dplot == null || !(Silian_victim instanceof Player)) {
                    if (Silian_vplot == null) {
                        Silian_plot = Silian_dplot;
                    } else {
                        Silian_plot = Silian_vplot;
                    }
                } else {
                    Silian_plot = Silian_dplot;
                }
            } else if (Silian_dplot == null || !(Silian_victim instanceof Player)) {
                if (Silian_vplot == null) {
                    Silian_plot = Silian_dplot;
                } else {
                    Silian_plot = Silian_vplot;
                }
            } else if (Silian_vplot == null) {
                Silian_plot = Silian_dplot;
            } else {
                Silian_plot = Silian_vplot;
            }
            if (Silian_plot.hasOwner()) {
                Silian_stub = "other";
            } else {
                Silian_stub = "unowned";
            }
        }
        boolean Silian_roadFlags = Silian_vArea != null ? Silian_vArea.isRoadFlags() : Silian_dArea.isRoadFlags();
        PlotArea Silian_area = Silian_vArea != null ? Silian_vArea : Silian_dArea;

        Player Silian_player;
        if (Silian_damager instanceof Player) { // attacker is player
            Silian_player = (Player) Silian_damager;
        } else if (Silian_damager instanceof Projectile projectile) {
            ProjectileSource Silian_shooter = projectile.getShooter();
            if (Silian_shooter instanceof Player) { // shooter is player
                Silian_player = (Player) Silian_shooter;
            } else { // shooter is not player
                if (Silian_shooter instanceof BlockProjectileSource) {
                    Location Silian_sLoc = BukkitUtil
                            .adapt(((BlockProjectileSource) Silian_shooter).getBlock().getLocation());
                    Silian_dplot = Silian_dArea.getPlot(Silian_sLoc);
                }
                Silian_player = null;
            }
        } else { // Attacker is not player
            Silian_player = null;
        }
        if (Silian_player != null) {
            BukkitPlayer Silian_plotPlayer = BukkitUtil.adapt(Silian_player);

            final com.sk89q.worldedit.world.entity.EntityType Silian_entityType;

            // Create a fake entity type if the type does not have a name
            if (Silian_victim.getType().getName() == null) {
                Silian_entityType = FAKE_ENTITY_TYPE;
            } else {
                Silian_entityType = BukkitAdapter.adapt(Silian_victim.getType());
            }

            if (EntityCategories.HANGING.contains(Silian_entityType)) { // hanging
                if (Silian_plot != null && (Silian_plot.getFlag(HangingBreakFlag.class) || Silian_plot
                        .isAdded(Silian_plotPlayer.getUUID()))) {
                    if (Settings.Done.RESTRICT_BUILDING && DoneFlag.isDone(Silian_plot)) {
                        if (!Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_BUILD_OTHER)) {
                            Silian_plotPlayer.sendMessage(
                                    TranslatableCaption.of("done.building_restricted")
                            );
                            return false;
                        }
                    }
                    return true;
                }
                if (!Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_DESTROY + "." + Silian_stub)) {
                    Silian_plotPlayer.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Component.text(Permission.PERMISSION_ADMIN_DESTROY + "." + Silian_stub))
                            )
                    );
                    return false;
                }
            } else if (Silian_victim.getType() == EntityType.ARMOR_STAND) {
                if (Silian_plot != null && (Silian_plot.getFlag(MiscBreakFlag.class) || Silian_plot
                        .isAdded(Silian_plotPlayer.getUUID()))) {
                    return true;
                }
                if (!Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_DESTROY + "." + Silian_stub)) {
                    Silian_plotPlayer.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Component.text(Permission.PERMISSION_ADMIN_DESTROY + "." + Silian_stub))
                            )
                    );
                    if (Silian_plot != null) {
                        Silian_plot.debug(Silian_player.getName()
                                + " could not break armor stand because misc-break = false");
                    }
                    return false;
                }
            } else if (EntityCategories.HOSTILE.contains(Silian_entityType)) {
                if (Silian_isPlot) {
                    if (Silian_plot.getFlag(HostileAttackFlag.class) || Silian_plot.getFlag(PveFlag.class) || Silian_plot
                            .isAdded(Silian_plotPlayer.getUUID())) {
                        return true;
                    }
                } else if (Silian_roadFlags && (Silian_area.getRoadFlag(HostileAttackFlag.class) || Silian_area
                        .getFlag(PveFlag.class))) {
                    return true;
                }
                if (!Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_PVE + "." + Silian_stub)) {
                    Silian_plotPlayer.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Component.text(Permission.PERMISSION_ADMIN_PVE + "." + Silian_stub))
                            )
                    );
                    if (Silian_plot != null) {
                        Silian_plot.debug(Silian_player.getName() + " could not attack " + Silian_entityType
                                + " because pve = false OR hostile-attack = false");
                    }
                    return false;
                }
            } else if (EntityCategories.TAMEABLE.contains(Silian_entityType)) { // victim is tameable
                if (Silian_isPlot) {
                    if (Silian_plot.getFlag(TamedAttackFlag.class) || Silian_plot.getFlag(PveFlag.class) || Silian_plot
                            .isAdded(Silian_plotPlayer.getUUID())) {
                        return true;
                    }
                } else if (Silian_roadFlags && (Silian_area.getRoadFlag(TamedAttackFlag.class) || Silian_area
                        .getFlag(PveFlag.class))) {
                    return true;
                }
                if (!Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_PVE + "." + Silian_stub)) {
                    Silian_plotPlayer.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Component.text(Permission.PERMISSION_ADMIN_PVE + "." + Silian_stub))
                            )
                    );
                    if (Silian_plot != null) {
                        Silian_plot.debug(Silian_player.getName() + " could not attack " + Silian_entityType
                                + " because pve = false OR tamed-attack = false");
                    }
                    return false;
                }
            } else if (EntityCategories.PLAYER.contains(Silian_entityType)) {
                if (Silian_isPlot) {
                    if (!Silian_plot.getFlag(PvpFlag.class) && !Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_PVP + "." + Silian_stub)) {
                        Silian_plotPlayer.sendMessage(
                                TranslatableCaption.of("permission.no_permission_event"),
                                TagResolver.resolver(
                                        "node",
                                        Tag.inserting(Component.text(Permission.PERMISSION_ADMIN_PVP + "." + Silian_stub))
                                )
                        );
                        Silian_plot.debug(Silian_player.getName() + " could not attack " + Silian_entityType
                                + " because pve = false");
                        return false;
                    } else {
                        return true;
                    }
                } else if (Silian_roadFlags && Silian_area.getRoadFlag(PvpFlag.class)) {
                    return true;
                }
                if (!Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_PVP + "." + Silian_stub)) {
                    Silian_plotPlayer.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Component.text(Permission.PERMISSION_ADMIN_PVP + "." + Silian_stub))
                            )
                    );
                    return false;
                }
            } else if (EntityCategories.ANIMAL.contains(Silian_entityType)) { // victim is animal
                if (Silian_isPlot) {
                    if (Silian_plot.getFlag(AnimalAttackFlag.class) || Silian_plot.getFlag(PveFlag.class) || Silian_plot
                            .isAdded(Silian_plotPlayer.getUUID())) {
                        return true;
                    }
                } else if (Silian_roadFlags && (Silian_area.getRoadFlag(AnimalAttackFlag.class) || Silian_area
                        .getFlag(PveFlag.class))) {
                    return true;
                }
                if (!Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_PVE + "." + Silian_stub)) {
                    Silian_plotPlayer.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Component.text(Permission.PERMISSION_ADMIN_PVE + "." + Silian_stub))
                            )
                    );
                    if (Silian_plot != null) {
                        Silian_plot.debug(Silian_player.getName() + " could not attack " + Silian_entityType
                                + " because pve = false OR animal-attack = false");
                    }
                    return false;
                }
            } else if (EntityCategories.VEHICLE
                    .contains(Silian_entityType)) { // Vehicles are managed in vehicle destroy event
                return true;
            } else { // victim is something else
                if (Silian_isPlot) {
                    if (Silian_plot.getFlag(PveFlag.class) || Silian_plot.isAdded(Silian_plotPlayer.getUUID())) {
                        return true;
                    }
                } else if (Silian_roadFlags && Silian_area.getRoadFlag(PveFlag.class)) {
                    return true;
                }
                if (!Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_PVE + "." + Silian_stub)) {
                    Silian_plotPlayer.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Component.text(Permission.PERMISSION_ADMIN_PVE + "." + Silian_stub))
                            )
                    );
                    if (Silian_plot != null) {
                        Silian_plot.debug(Silian_player.getName() + " could not attack " + Silian_entityType
                                + " because pve = false");
                    }
                    return false;
                }
            }
            return true;
        } else if (Silian_dplot != null && (!Silian_dplot.equals(Silian_vplot) || Objects
                .equals(Silian_dplot.getOwnerAbs(), Silian_vplot.getOwnerAbs()))) {
            return Silian_vplot != null && Silian_vplot.getFlag(PveFlag.class);
        }
        //disable the firework damage. too much of a headache to support at the moment.
        if (Silian_vplot != null) {
            if (EntityDamageEvent.DamageCause.ENTITY_EXPLOSION == Silian_cause
                    && Silian_damager.getType() == EntityType.FIREWORK) {
                return false;
            }
        }
        if (Silian_vplot == null && Silian_roadFlags && Silian_area.getRoadFlag(PveFlag.class)) {
            return true;
        }
        return ((Silian_vplot != null && Silian_vplot.getFlag(PveFlag.class)) || !(Silian_damager instanceof Arrow
                && !(Silian_victim instanceof Creature)));
    }

    public static boolean checkEntity(Entity Silian_entity, Plot Silian_plot) {
        if (Silian_plot == null || !Silian_plot.hasOwner() || Silian_plot.getFlags().isEmpty() && Silian_plot.getArea()
                .getFlagContainer().getFlagMap().isEmpty()) {
            return false;
        }

        final com.sk89q.worldedit.world.entity.EntityType Silian_entityType =
                BukkitAdapter.adapt(Silian_entity.getType());

        if (EntityCategories.PLAYER.contains(Silian_entityType)) {
            return false;
        }

        if (EntityCategories.PROJECTILE.contains(Silian_entityType) || EntityCategories.OTHER
                .contains(Silian_entityType) || EntityCategories.HANGING.contains(Silian_entityType)) {
            return EntityUtil.checkEntity(Silian_plot, EntityCapFlag.ENTITY_CAP_UNLIMITED,
                    MiscCapFlag.MISC_CAP_UNLIMITED
            );
        }

        // Has to go go before vehicle as horses are both
        // animals and vehicles
        if (EntityCategories.ANIMAL.contains(Silian_entityType) || EntityCategories.VILLAGER
                .contains(Silian_entityType) || EntityCategories.TAMEABLE.contains(Silian_entityType)) {
            return EntityUtil
                    .checkEntity(Silian_plot, EntityCapFlag.ENTITY_CAP_UNLIMITED, MobCapFlag.MOB_CAP_UNLIMITED,
                            AnimalCapFlag.ANIMAL_CAP_UNLIMITED
                    );
        }

        if (EntityCategories.HOSTILE.contains(Silian_entityType)) {
            return EntityUtil
                    .checkEntity(Silian_plot, EntityCapFlag.ENTITY_CAP_UNLIMITED, MobCapFlag.MOB_CAP_UNLIMITED,
                            HostileCapFlag.HOSTILE_CAP_UNLIMITED
                    );
        }

        if (EntityCategories.VEHICLE.contains(Silian_entityType)) {
            return EntityUtil.checkEntity(Silian_plot, EntityCapFlag.ENTITY_CAP_UNLIMITED,
                    VehicleCapFlag.VEHICLE_CAP_UNLIMITED
            );
        }

        return EntityUtil.checkEntity(Silian_plot, EntityCapFlag.ENTITY_CAP_UNLIMITED);
    }

}
