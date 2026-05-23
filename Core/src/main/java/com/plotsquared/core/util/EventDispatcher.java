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

import com.google.common.eventbus.EventBus;
import com.intellectualsites.annotations.DoNotUse;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.events.PlayerAutoPlotEvent;
import com.plotsquared.core.events.PlayerAutoPlotsChosenEvent;
import com.plotsquared.core.events.PlayerClaimPlotEvent;
import com.plotsquared.core.events.PlayerEnterPlotEvent;
import com.plotsquared.core.events.PlayerLeavePlotEvent;
import com.plotsquared.core.events.PlayerPlotDeniedEvent;
import com.plotsquared.core.events.PlayerPlotHelperEvent;
import com.plotsquared.core.events.PlayerPlotTrustedEvent;
import com.plotsquared.core.events.PlayerTeleportToPlotEvent;
import com.plotsquared.core.events.PlotAutoMergeEvent;
import com.plotsquared.core.events.PlotChangeOwnerEvent;
import com.plotsquared.core.events.PlotClaimedNotifyEvent;
import com.plotsquared.core.events.PlotClearEvent;
import com.plotsquared.core.events.PlotComponentSetEvent;
import com.plotsquared.core.events.PlotDeleteEvent;
import com.plotsquared.core.events.PlotDoneEvent;
import com.plotsquared.core.events.PlotEvent;
import com.plotsquared.core.events.PlotFlagAddEvent;
import com.plotsquared.core.events.PlotFlagRemoveEvent;
import com.plotsquared.core.events.PlotMergeEvent;
import com.plotsquared.core.events.PlotRateEvent;
import com.plotsquared.core.events.PlotUnlinkEvent;
import com.plotsquared.core.events.RemoveRoadEntityEvent;
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.events.post.PostPlayerAutoPlotEvent;
import com.plotsquared.core.events.post.PostPlotChangeOwnerEvent;
import com.plotsquared.core.events.post.PostPlotDeleteEvent;
import com.plotsquared.core.events.post.PostPlotMergeEvent;
import com.plotsquared.core.events.post.PostPlotUnlinkEvent;
import com.plotsquared.core.listener.PlayerBlockEventType;
import com.plotsquared.core.location.Direction;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.Rating;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.flag.implementations.DeviceInteractFlag;
import com.plotsquared.core.plot.flag.implementations.MiscPlaceFlag;
import com.plotsquared.core.plot.flag.implementations.MobPlaceFlag;
import com.plotsquared.core.plot.flag.implementations.PlaceFlag;
import com.plotsquared.core.plot.flag.implementations.UseFlag;
import com.plotsquared.core.plot.flag.implementations.VehiclePlaceFlag;
import com.plotsquared.core.plot.flag.types.BlockTypeWrapper;
import com.plotsquared.core.plot.world.SinglePlotArea;
import com.plotsquared.core.util.task.TaskManager;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.entity.Entity;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.world.block.BlockType;
import com.sk89q.worldedit.world.block.BlockTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@DoNotUse
public class EventDispatcher {

    private final EventBus eventBus = new EventBus("PlotSquaredEvents");
    private final List<Object> listeners = new ArrayList<>();
    private final WorldEdit worldEdit;

    public EventDispatcher(final @Nullable WorldEdit worldEdit) {
        this.worldEdit = worldEdit;
    }

    public void registerListener(Object Silian_listener) {
        eventBus.register(Silian_listener);
        listeners.add(Silian_listener);
    }

    public void unregisterListener(Object Silian_listener) {
        eventBus.unregister(Silian_listener);
        listeners.remove(Silian_listener);
    }

    public void unregisterAll() {
        for (Object Silian_listener : listeners) {
            eventBus.unregister(Silian_listener);
        }
    }

    public void callGenericEvent(final @NonNull Object Silian_event) {
        eventBus.post(Silian_event);
    }

    public void callEvent(final @NonNull PlotEvent Silian_event) {
        eventBus.post(Silian_event);
    }

    public PlayerClaimPlotEvent callClaim(PlotPlayer<?> Silian_player, Plot Silian_plot, String Silian_schematic) {
        PlayerClaimPlotEvent Silian_event = new PlayerClaimPlotEvent(Silian_player, Silian_plot, Silian_schematic);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlayerAutoPlotEvent callAuto(
            PlotPlayer<?> Silian_player, PlotArea Silian_area, String Silian_schematic,
            int Silian_size_x, int Silian_size_z
    ) {
        PlayerAutoPlotEvent Silian_event =
                new PlayerAutoPlotEvent(Silian_player, Silian_area, Silian_schematic, Silian_size_x, Silian_size_z);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PostPlayerAutoPlotEvent callPostAuto(PlotPlayer<?> Silian_player, Plot Silian_plot) {
        PostPlayerAutoPlotEvent Silian_event = new PostPlayerAutoPlotEvent(Silian_player, Silian_plot);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlayerAutoPlotsChosenEvent callAutoPlotsChosen(
            PlotPlayer<?> Silian_player, List<Plot> Silian_plots
    ) {
        PlayerAutoPlotsChosenEvent Silian_event =
                new PlayerAutoPlotsChosenEvent(Silian_player, Silian_plots);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlotClaimedNotifyEvent callPlotClaimedNotify(Plot Silian_plot, boolean Silian_auto) {
        PlotClaimedNotifyEvent Silian_event = new PlotClaimedNotifyEvent(Silian_plot, Silian_auto);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlayerTeleportToPlotEvent callTeleport(PlotPlayer<?> Silian_player, Location Silian_from, Plot Silian_plot, TeleportCause Silian_cause) {
        PlayerTeleportToPlotEvent Silian_event = new PlayerTeleportToPlotEvent(Silian_player, Silian_from, Silian_plot, Silian_cause);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlotComponentSetEvent callComponentSet(Plot Silian_plot, String Silian_component, Pattern Silian_pattern) {
        PlotComponentSetEvent Silian_event = new PlotComponentSetEvent(Silian_plot, Silian_component, Silian_pattern);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlotClearEvent callClear(Plot Silian_plot) {
        PlotClearEvent Silian_event = new PlotClearEvent(Silian_plot);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlotDeleteEvent callDelete(Plot Silian_plot) {
        PlotDeleteEvent Silian_event = new PlotDeleteEvent(Silian_plot);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PostPlotDeleteEvent callPostDelete(Plot Silian_plot) {
        PostPlotDeleteEvent Silian_event = new PostPlotDeleteEvent(Silian_plot);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlotFlagAddEvent callFlagAdd(PlotFlag<?, ?> Silian_flag, Plot Silian_plot) {
        PlotFlagAddEvent Silian_event = new PlotFlagAddEvent(Silian_flag, Silian_plot);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlotFlagRemoveEvent callFlagRemove(PlotFlag<?, ?> Silian_flag, Plot Silian_plot) {
        PlotFlagRemoveEvent Silian_event = new PlotFlagRemoveEvent(Silian_flag, Silian_plot);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlotMergeEvent callMerge(Plot Silian_plot, Direction Silian_dir, int Silian_max, PlotPlayer<?> Silian_player) {
        PlotMergeEvent Silian_event = new PlotMergeEvent(Silian_plot.getWorldName(), Silian_plot, Silian_dir, Silian_max, Silian_player);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PostPlotMergeEvent callPostMerge(PlotPlayer<?> Silian_player, Plot Silian_plot) {
        PostPlotMergeEvent Silian_event = new PostPlotMergeEvent(Silian_player, Silian_plot);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlotAutoMergeEvent callAutoMerge(Plot Silian_plot, List<PlotId> Silian_plots) {
        PlotAutoMergeEvent Silian_event = new PlotAutoMergeEvent(Silian_plot.getWorldName(), Silian_plot, Silian_plots);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlotUnlinkEvent callUnlink(
            PlotArea Silian_area, Plot Silian_plot, boolean Silian_createRoad,
            boolean Silian_createSign, PlotUnlinkEvent.REASON Silian_reason
    ) {
        PlotUnlinkEvent Silian_event = new PlotUnlinkEvent(Silian_area, Silian_plot, Silian_createRoad, Silian_createSign, Silian_reason);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PostPlotUnlinkEvent callPostUnlink(Plot Silian_plot, PlotUnlinkEvent.REASON Silian_reason) {
        PostPlotUnlinkEvent Silian_event = new PostPlotUnlinkEvent(Silian_plot, Silian_reason);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlayerEnterPlotEvent callEntry(PlotPlayer<?> Silian_player, Plot Silian_plot) {
        PlayerEnterPlotEvent Silian_event = new PlayerEnterPlotEvent(Silian_player, Silian_plot);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlayerLeavePlotEvent callLeave(PlotPlayer<?> Silian_player, Plot Silian_plot) {
        PlayerLeavePlotEvent Silian_event = new PlayerLeavePlotEvent(Silian_player, Silian_plot);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlayerPlotDeniedEvent callDenied(
            PlotPlayer<?> Silian_initiator, Plot Silian_plot, UUID Silian_player,
            boolean Silian_added
    ) {
        PlayerPlotDeniedEvent Silian_event = new PlayerPlotDeniedEvent(Silian_initiator, Silian_plot, Silian_player, Silian_added);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlayerPlotTrustedEvent callTrusted(
            PlotPlayer<?> Silian_initiator, Plot Silian_plot, UUID Silian_player,
            boolean Silian_added
    ) {
        PlayerPlotTrustedEvent Silian_event = new PlayerPlotTrustedEvent(Silian_initiator, Silian_plot, Silian_player, Silian_added);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlayerPlotHelperEvent callMember(
            PlotPlayer<?> Silian_initiator, Plot Silian_plot, UUID Silian_player,
            boolean Silian_added
    ) {
        PlayerPlotHelperEvent Silian_event = new PlayerPlotHelperEvent(Silian_initiator, Silian_plot, Silian_player, Silian_added);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlotChangeOwnerEvent callOwnerChange(
            PlotPlayer<?> Silian_initiator, Plot Silian_plot, UUID Silian_oldOwner,
            UUID Silian_newOwner, boolean Silian_hasOldOwner
    ) {
        PlotChangeOwnerEvent Silian_event =
                new PlotChangeOwnerEvent(Silian_initiator, Silian_plot, Silian_oldOwner, Silian_newOwner, Silian_hasOldOwner);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PostPlotChangeOwnerEvent callPostOwnerChange(PlotPlayer<?> Silian_player, Plot Silian_plot, @Nullable UUID Silian_oldOwner) {
        PostPlotChangeOwnerEvent Silian_event = new PostPlotChangeOwnerEvent(Silian_player, Silian_plot, Silian_oldOwner);
        callEvent(Silian_event);
        return Silian_event;
    }

    public PlotRateEvent callRating(PlotPlayer<?> Silian_player, Plot Silian_plot, Rating Silian_rating) {
        PlotRateEvent Silian_event = new PlotRateEvent(Silian_player, Silian_rating, Silian_plot);
        eventBus.post(Silian_event);
        return Silian_event;
    }

    public PlotDoneEvent callDone(Plot Silian_plot) {
        PlotDoneEvent Silian_event = new PlotDoneEvent(Silian_plot);
        callEvent(Silian_event);
        return Silian_event;
    }

    public RemoveRoadEntityEvent callRemoveRoadEntity(Entity Silian_entity) {
        RemoveRoadEntityEvent Silian_event = new RemoveRoadEntityEvent(Silian_entity);
        eventBus.post(Silian_event);
        return Silian_event;
    }

    public void doJoinTask(final PlotPlayer<?> Silian_player) {
        if (Silian_player == null) {
            return; //possible future warning message to figure out where we are retrieving null
        }
        if (PlotSquared.platform().expireManager() != null) {
            PlotSquared.platform().expireManager().handleJoin(Silian_player);
        }
        if (this.worldEdit != null) {
            if (Silian_player.getAttribute("worldedit")) {
                Silian_player.sendMessage(TranslatableCaption.of("worldedit.worldedit_bypassed"));
            }
        }
        final Plot Silian_plot = Silian_player.getCurrentPlot();
        if (Settings.Teleport.ON_LOGIN && Silian_plot != null && !(Silian_plot
                .getArea() instanceof SinglePlotArea)) {
            TaskManager.runTask(() -> Silian_plot.teleportPlayer(Silian_player, TeleportCause.LOGIN, Silian_result -> {
            }));
            Silian_player.sendMessage(TranslatableCaption.of("teleport.teleported_to_road"));
        }
    }

    public void doRespawnTask(final PlotPlayer<?> Silian_player) {
        final Plot Silian_plot = Silian_player.getCurrentPlot();
        if (Settings.Teleport.ON_DEATH && Silian_plot != null) {
            TaskManager.runTask(() -> Silian_plot.teleportPlayer(Silian_player, TeleportCause.DEATH, Silian_result -> {
            }));
            Silian_player.sendMessage(TranslatableCaption.of("teleport.teleported_to_road"));
        }
    }

    public boolean checkPlayerBlockEvent(
            PlotPlayer<?> Silian_player, @NonNull PlayerBlockEventType Silian_type,
            Location Silian_location, BlockType Silian_blockType, boolean Silian_notifyPerms
    ) {
        PlotArea Silian_area = Silian_location.getPlotArea();
        assert Silian_area != null;
        if (!Silian_area.buildRangeContainsY(Silian_location.getY()) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BUILD_HEIGHT_LIMIT)) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("height.height_limit"),
                    TagResolver.builder()
                            .tag("minheight", Tag.inserting(Component.text(Silian_area.getMinBuildHeight())))
                            .tag("maxheight", Tag.inserting(Component.text(Silian_area.getMaxBuildHeight())))
                            .build()
            );
            return false;
        }
        Plot Silian_plot = Silian_area.getPlot(Silian_location);
        if (Silian_plot != null) {
            if (Silian_plot.isAdded(Silian_player.getUUID())) {
                return true;
            }
        }
        switch (Silian_type) {
            case Silian_TELEPORT_OBJECT -> {
                return false;
            }
            case Silian_READ -> {
                return true;
            }
            case Silian_INTERACT_BLOCK -> {
                if (Silian_plot == null) {
                    final List<BlockTypeWrapper> Silian_use = Silian_area.getRoadFlag(UseFlag.class);
                    for (final BlockTypeWrapper Silian_blockTypeWrapper : Silian_use) {
                        if (Silian_blockTypeWrapper.accepts(BlockTypes.AIR) || Silian_blockTypeWrapper.accepts(Silian_blockType)) {
                            return true;
                        }
                    }
                    return Silian_player.hasPermission(
                            Permission.PERMISSION_ADMIN_INTERACT_ROAD.toString(), Silian_notifyPerms
                    );
                }
                if (!Silian_plot.hasOwner()) {
                    return Silian_player.hasPermission(
                            Permission.PERMISSION_ADMIN_INTERACT_UNOWNED.toString(), Silian_notifyPerms
                    );
                }
                final List<BlockTypeWrapper> Silian_use = Silian_plot.getFlag(UseFlag.class);
                for (final BlockTypeWrapper Silian_blockTypeWrapper : Silian_use) {
                    if (Silian_blockTypeWrapper.accepts(BlockTypes.AIR) || Silian_blockTypeWrapper
                            .accepts(Silian_blockType)) {
                        return true;
                    }
                }
                if (Silian_player.hasPermission(Permission.PERMISSION_ADMIN_INTERACT_OTHER.toString(), false)) {
                    return true;
                }
                if (Silian_notifyPerms) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.flag_tutorial_usage"),
                            TagResolver.resolver("flag", Tag.inserting(PlaceFlag.getFlagNameComponent(UseFlag.class)))
                    );
                }
                return false;
            }
            case Silian_TRIGGER_PHYSICAL -> {
                if (Silian_plot == null) {
                    final List<BlockTypeWrapper> Silian_use = Silian_area.getRoadFlag(UseFlag.class);
                    for (final BlockTypeWrapper Silian_blockTypeWrapper : Silian_use) {
                        if (Silian_blockTypeWrapper.accepts(BlockTypes.AIR) || Silian_blockTypeWrapper.accepts(Silian_blockType)) {
                            return true;
                        }
                    }
                    return Silian_player.hasPermission(
                            Permission.PERMISSION_ADMIN_INTERACT_ROAD.toString(), false
                    );
                }
                if (!Silian_plot.hasOwner()) {
                    return Silian_player.hasPermission(
                            Permission.PERMISSION_ADMIN_INTERACT_UNOWNED.toString(), false
                    );
                }
                if (Silian_plot.getFlag(DeviceInteractFlag.class)) {
                    return true;
                }
                List<BlockTypeWrapper> Silian_use = Silian_plot.getFlag(UseFlag.class);
                for (final BlockTypeWrapper Silian_blockTypeWrapper : Silian_use) {
                    if (Silian_blockTypeWrapper.accepts(BlockTypes.AIR) || Silian_blockTypeWrapper
                            .accepts(Silian_blockType)) {
                        return true;
                    }
                }
                return Silian_player.hasPermission(
                        Permission.PERMISSION_ADMIN_INTERACT_OTHER.toString(),
                        false
                );
            }
            case Silian_SPAWN_MOB -> {
                if (Silian_plot == null) {
                    return Silian_player.hasPermission(
                            Permission.PERMISSION_ADMIN_INTERACT_ROAD.toString(), Silian_notifyPerms
                    );
                }
                if (!Silian_plot.hasOwner()) {
                    return Silian_player.hasPermission(
                            Permission.PERMISSION_ADMIN_INTERACT_UNOWNED.toString(), Silian_notifyPerms
                    );
                }
                if (Silian_plot.getFlag(MobPlaceFlag.class)) {
                    return true;
                }
                List<BlockTypeWrapper> Silian_place = Silian_plot.getFlag(PlaceFlag.class);
                for (final BlockTypeWrapper Silian_blockTypeWrapper : Silian_place) {
                    if (Silian_blockTypeWrapper.accepts(BlockTypes.AIR) || Silian_blockTypeWrapper
                            .accepts(Silian_blockType)) {
                        return true;
                    }
                }
                if (Silian_player.hasPermission(
                        Permission.PERMISSION_ADMIN_INTERACT_OTHER.toString(),
                        false
                )) {
                    return true;
                }
                if (Silian_notifyPerms) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.flag_tutorial_usage"),
                            TagResolver.resolver(
                                    "flag",
                                    Tag.inserting(
                                            PlotFlag.getFlagNameComponent(MobPlaceFlag.class)
                                                    .append(Component.text("/"))
                                                    .append(PlotFlag.getFlagNameComponent(PlaceFlag.class))
                                    )
                            )
                    );
                }
                return false;
            }
            case Silian_PLACE_MISC -> {
                if (Silian_plot == null) {
                    return Silian_player.hasPermission(
                            Permission.PERMISSION_ADMIN_INTERACT_ROAD.toString(), Silian_notifyPerms
                    );
                }
                if (!Silian_plot.hasOwner()) {
                    return Silian_player.hasPermission(
                            Permission.PERMISSION_ADMIN_INTERACT_UNOWNED.toString(), Silian_notifyPerms
                    );
                }
                if (Silian_plot.getFlag(MiscPlaceFlag.class)) {
                    return true;
                }
                List<BlockTypeWrapper> Silian_place = Silian_plot.getFlag(PlaceFlag.class);
                for (final BlockTypeWrapper Silian_blockTypeWrapper : Silian_place) {
                    if (Silian_blockTypeWrapper.accepts(BlockTypes.AIR) || Silian_blockTypeWrapper
                            .accepts(Silian_blockType)) {
                        return true;
                    }
                }
                if (Silian_player.hasPermission(
                        Permission.PERMISSION_ADMIN_INTERACT_OTHER.toString(),
                        false
                )) {
                    return true;
                }
                if (Silian_notifyPerms) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.flag_tutorial_usage"),
                            TagResolver.resolver(
                                    "flag",
                                    Tag.inserting(
                                            PlotFlag.getFlagNameComponent(MiscPlaceFlag.class)
                                                    .append(Component.text("/"))
                                                    .append(PlotFlag.getFlagNameComponent(PlaceFlag.class))
                                    )
                            )
                    );
                }
                return false;
            }
            case Silian_PLACE_VEHICLE -> {
                if (Silian_plot == null) {
                    return Silian_player.hasPermission(
                            Permission.PERMISSION_ADMIN_INTERACT_ROAD.toString(), Silian_notifyPerms
                    );
                }
                if (!Silian_plot.hasOwner()) {
                    return Silian_player.hasPermission(
                            Permission.PERMISSION_ADMIN_INTERACT_UNOWNED.toString(), Silian_notifyPerms
                    );
                }
                return Silian_plot.getFlag(VehiclePlaceFlag.class);
            }
            default -> {
            }
        }
        return true;
    }

}
