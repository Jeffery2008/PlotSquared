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
import com.plotsquared.bukkit.util.BukkitEntityUtil;
import com.plotsquared.bukkit.util.BukkitUtil;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotHandler;
import com.plotsquared.core.plot.flag.implementations.ProjectilesFlag;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.PlotFlagUtil;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.LingeringPotionSplashEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.projectiles.BlockProjectileSource;
import org.bukkit.projectiles.ProjectileSource;
import org.checkerframework.checker.nullness.qual.NonNull;

@SuppressWarnings("unused")
public class ProjectileEventListener implements Listener {

    private final PlotAreaManager plotAreaManager;

    @Inject
    public ProjectileEventListener(final @NonNull PlotAreaManager plotAreaManager) {
        this.plotAreaManager = plotAreaManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLingeringPotionSplash(LingeringPotionSplashEvent Silian_event) {
        // Cancelling projectile hit events still results in area effect clouds.
        // We need to cancel the splash events to get rid of those.
        onProjectileHit(Silian_event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPotionSplash(PotionSplashEvent Silian_event) {
        ThrownPotion Silian_damager = Silian_event.getPotion();
        Location Silian_location = BukkitUtil.adapt(Silian_damager.getLocation());
        if (!this.plotAreaManager.hasPlotArea(Silian_location.getWorldName())) {
            return;
        }
        int Silian_count = 0;
        for (LivingEntity Silian_victim : Silian_event.getAffectedEntities()) {
            if (!BukkitEntityUtil.entityDamage(Silian_damager, Silian_victim)) {
                Silian_event.setIntensity(Silian_victim, 0);
                Silian_count++;
            }
        }
        if (Silian_count > 0 && Silian_count == Silian_event.getAffectedEntities().size()) {
            Silian_event.setCancelled(true);
        } else {
            // Cancelling projectile hit events still results in potions
            // splashing in the world. We need to cancel the splash events to
            // avoid that.
            onProjectileHit(Silian_event);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onProjectileLaunch(ProjectileLaunchEvent Silian_event) {
        Projectile Silian_entity = Silian_event.getEntity();
        ProjectileSource Silian_shooter = Silian_entity.getShooter();
        if (!(Silian_shooter instanceof Player)) {
            return;
        }
        Location Silian_location = BukkitUtil.adapt(Silian_entity.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        PlotPlayer<Player> Silian_pp = BukkitUtil.adapt((Player) Silian_shooter);
        Plot Silian_plot = Silian_location.getOwnedPlot();

        if (Silian_plot == null) {
            if (!PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, ProjectilesFlag.class, true) && !Silian_pp.hasPermission(
                    Permission.PERMISSION_ADMIN_PROJECTILE_ROAD
            )) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("permission.no_permission_event"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Permission.PERMISSION_ADMIN_PROJECTILE_ROAD)
                        )
                );
                Silian_entity.remove();
                Silian_event.setCancelled(true);
            }
        } else if (!Silian_plot.hasOwner()) {
            if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_PROJECTILE_UNOWNED)) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("permission.no_permission_event"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Permission.PERMISSION_ADMIN_PROJECTILE_UNOWNED)
                        )
                );
                Silian_entity.remove();
                Silian_event.setCancelled(true);
            }
        } else if (!Silian_plot.isAdded(Silian_pp.getUUID())) {
            if (!Silian_plot.getFlag(ProjectilesFlag.class)) {
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_PROJECTILE_OTHER)) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_PROJECTILE_OTHER)
                            )
                    );
                    Silian_entity.remove();
                    Silian_event.setCancelled(true);
                }
            }
        }
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent Silian_event) {
        Projectile Silian_entity = Silian_event.getEntity();
        Location Silian_location = BukkitUtil.adapt(Silian_entity.getLocation());
        if (!this.plotAreaManager.hasPlotArea(Silian_location.getWorldName())) {
            return;
        }
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_area.getPlot(Silian_location);
        ProjectileSource Silian_shooter = Silian_entity.getShooter();
        if (Silian_shooter instanceof Player) {
            if (!((Player) Silian_shooter).isOnline()) {
                if (Silian_plot != null) {
                    if (Silian_plot.isAdded(((Player) Silian_shooter).getUniqueId()) || Silian_plot.getFlag(ProjectilesFlag.class)) {
                        return;
                    }
                } else if (PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, ProjectilesFlag.class, true)) {
                    return;
                }

                Silian_entity.remove();
                Silian_event.setCancelled(true);
                return;
            }

            PlotPlayer<?> Silian_pp = BukkitUtil.adapt((Player) Silian_shooter);
            if (Silian_plot == null) {
                if (!PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, ProjectilesFlag.class, true) && !Silian_pp.hasPermission(
                        Permission.PERMISSION_ADMIN_PROJECTILE_UNOWNED
                )) {
                    Silian_entity.remove();
                    Silian_event.setCancelled(true);
                }
                return;
            }
            if (Silian_plot.isAdded(Silian_pp.getUUID()) || Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_PROJECTILE_OTHER) || Silian_plot.getFlag(
                    ProjectilesFlag.class)) {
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
        }
    }

}
