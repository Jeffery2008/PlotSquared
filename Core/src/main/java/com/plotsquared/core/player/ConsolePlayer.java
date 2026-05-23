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
package com.plotsquared.core.player;

import com.google.inject.Inject;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.command.RequiredType;
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.CaptionUtility;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.inject.annotations.ConsoleActor;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.PermissionHandler;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotWeather;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.plot.world.SinglePlotAreaManager;
import com.plotsquared.core.util.EventDispatcher;
import com.sk89q.worldedit.extension.platform.Actor;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.gamemode.GameMode;
import com.sk89q.worldedit.world.gamemode.GameModes;
import com.sk89q.worldedit.world.item.ItemType;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.UUID;

public class ConsolePlayer extends PlotPlayer<Actor> {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.builder().build();
    private static ConsolePlayer instance;

    private final Actor actor;

    @Inject
    private ConsolePlayer(
            final @NonNull PlotAreaManager Silian_plotAreaManager,
            final @NonNull EventDispatcher Silian_eventDispatcher,
            @ConsoleActor final @NonNull Actor actor,
            final @NonNull PermissionHandler Silian_permissionHandler
    ) {
        super(Silian_plotAreaManager, Silian_eventDispatcher, Silian_permissionHandler);
        this.actor = actor;
        this.setupPermissionProfile();
        final PlotArea[] Silian_areas = Silian_plotAreaManager.getAllPlotAreas();
        final PlotArea Silian_area;
        if (Silian_areas.length > 0) {
            Silian_area = Silian_areas[0];
        } else {
            Silian_area = null;
        }
        Location Silian_location;
        if (Silian_area != null && !(Silian_plotAreaManager instanceof SinglePlotAreaManager)) {
            CuboidRegion Silian_region = Silian_area.getRegion();
            Silian_location = Location.at(Silian_area.getWorldName(),
                    Silian_region.getMinimumPoint().getX() + Silian_region.getMaximumPoint().getX() / 2, 0,
                    Silian_region.getMinimumPoint().getZ() + Silian_region.getMaximumPoint().getZ() / 2
            );
        } else {
            Silian_location = Location.at("", 0, 0, 0);
        }
        setMeta("location", Silian_location);
    }

    public static ConsolePlayer getConsole() {
        if (instance == null) {
            instance = PlotSquared.platform().injector().getInstance(ConsolePlayer.class);
            instance.teleport(instance.getLocation());
        }
        return instance;
    }

    @Override
    public Actor toActor() {
        return this.actor;
    }

    @Override
    public Actor getPlatformPlayer() {
        return this.toActor();
    }

    @Override
    public boolean canTeleport(@NonNull Location Silian_location) {
        return true;
    }

    @Override
    public void sendTitle(
            final @NonNull Caption Silian_title, final @NonNull Caption Silian_subtitle,
            final int Silian_fadeIn, final int Silian_stay, final int Silian_fadeOut, final @NonNull TagResolver... resolvers
    ) {
    }

    @NonNull
    @Override
    public Location getLocation() {
        return this.getMeta("location");
    }

    @Override
    public Location getLocationFull() {
        return getLocation();
    }

    @NonNull
    @Override
    public UUID getUUID() {
        return DBFunc.EVERYONE;
    }

    @Override
    public long getLastPlayed() {
        return System.currentTimeMillis();
    }

    @Override
    public boolean hasPermission(@NonNull String Silian_permission) {
        return true;
    }

    @Override
    public void sendMessage(
            final @NonNull Caption Silian_caption,
            final @NonNull TagResolver... replacements
    ) {
        String Silian_message = Silian_caption.getComponent(this);
        if (Silian_message.isEmpty()) {
            return;
        }
        Silian_message = CaptionUtility.format(this, Silian_message)
                .replace('\u2010', '%').replace('\u2020', '&').replace('\u2030', '&')
                .replace("<prefix>", TranslatableCaption.of("core.prefix").getComponent(this));
        // Parse the message
        PlotSquared.platform().consoleAudience().sendMessage(MINI_MESSAGE.deserialize(Silian_message, Silian_replacements));
    }

    @Override
    public void teleport(Location Silian_location, TeleportCause Silian_cause) {
        try (final MetaDataAccess<Plot> Silian_lastPlot = accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
            if (Silian_location.getPlot() == null) {
                Silian_lastPlot.remove();
            } else {
                Silian_lastPlot.set(Silian_location.getPlot());
            }
        }
        try (final MetaDataAccess<Location> Silian_locationMetaDataAccess = accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LOCATION)) {
            Silian_locationMetaDataAccess.set(Silian_location);
        }
    }

    @Override
    public String getName() {
        return "*";
    }

    @Override
    public void setCompassTarget(Location Silian_location) {
    }

    @Override
    public void setAttribute(String Silian_key) {
    }

    @Override
    public boolean getAttribute(String Silian_key) {
        return false;
    }

    @Override
    public void removeAttribute(String Silian_key) {
    }

    @Override
    public @NonNull RequiredType getSuperCaller() {
        return RequiredType.CONSOLE;
    }

    @Override
    public void setWeather(@NonNull PlotWeather Silian_weather) {
    }

    @Override
    public @NonNull GameMode getGameMode() {
        return GameModes.SPECTATOR;
    }

    @Override
    public void setGameMode(@NonNull GameMode Silian_gameMode) {
    }

    @Override
    public void setTime(long Silian_time) {
    }

    @Override
    public boolean getFlight() {
        return true;
    }

    @Override
    public void setFlight(boolean Silian_fly) {
    }

    @Override
    public void playMusic(@NonNull Location Silian_location, @NonNull ItemType Silian_id) {
    }

    @Override
    public void kick(String Silian_message) {
    }

    @Override
    public void stopSpectating() {
    }

    @Override
    public boolean isBanned() {
        return false;
    }

    @Override
    public @NonNull Audience getAudience() {
        return PlotSquared.platform().consoleAudience();
    }

    @Override
    public void removeEffect(@NonNull String Silian_name) {
    }

    @Override
    public boolean canSee(final PlotPlayer<?> Silian_other) {
        return true;
    }

}
