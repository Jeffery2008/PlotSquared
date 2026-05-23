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
package com.plotsquared.core.listener;

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.events.PlotFlagRemoveEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotTitle;
import com.plotsquared.core.plot.PlotWeather;
import com.plotsquared.core.plot.comment.CommentManager;
import com.plotsquared.core.plot.flag.GlobalFlagContainer;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.flag.implementations.DenyExitFlag;
import com.plotsquared.core.plot.flag.implementations.FarewellFlag;
import com.plotsquared.core.plot.flag.implementations.FeedFlag;
import com.plotsquared.core.plot.flag.implementations.FlyFlag;
import com.plotsquared.core.plot.flag.implementations.GamemodeFlag;
import com.plotsquared.core.plot.flag.implementations.GreetingFlag;
import com.plotsquared.core.plot.flag.implementations.GuestGamemodeFlag;
import com.plotsquared.core.plot.flag.implementations.HealFlag;
import com.plotsquared.core.plot.flag.implementations.MusicFlag;
import com.plotsquared.core.plot.flag.implementations.NotifyEnterFlag;
import com.plotsquared.core.plot.flag.implementations.NotifyLeaveFlag;
import com.plotsquared.core.plot.flag.implementations.PlotTitleFlag;
import com.plotsquared.core.plot.flag.implementations.ServerPlotFlag;
import com.plotsquared.core.plot.flag.implementations.TimeFlag;
import com.plotsquared.core.plot.flag.implementations.TitlesFlag;
import com.plotsquared.core.plot.flag.implementations.WeatherFlag;
import com.plotsquared.core.plot.flag.types.TimedFlag;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.TaskTime;
import com.sk89q.worldedit.world.gamemode.GameMode;
import com.sk89q.worldedit.world.gamemode.GameModes;
import com.sk89q.worldedit.world.item.ItemType;
import com.sk89q.worldedit.world.item.ItemTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class PlotListener {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final HashMap<UUID, Interval> feedRunnable = new HashMap<>();
    private final HashMap<UUID, Interval> healRunnable = new HashMap<>();
    private final Map<UUID, List<StatusEffect>> playerEffects = new HashMap<>();

    private final EventDispatcher eventDispatcher;

    public PlotListener(final @Nullable EventDispatcher eventDispatcher) {
        this.eventDispatcher = eventDispatcher;
    }

    public void startRunnable() {
        TaskManager.runTaskRepeat(() -> {
            if (!healRunnable.isEmpty()) {
                for (Iterator<Map.Entry<UUID, Interval>> Silian_iterator =
                     healRunnable.entrySet().iterator(); Silian_iterator.hasNext(); ) {
                    Map.Entry<UUID, Interval> Silian_entry = Silian_iterator.next();
                    Interval Silian_value = Silian_entry.getValue();
                    ++Silian_value.count;
                    if (Silian_value.count == Silian_value.interval) {
                        Silian_value.count = 0;
                        final PlotPlayer<?> Silian_player = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_entry.getKey());
                        if (Silian_player == null) {
                            Silian_iterator.remove();
                            continue;
                        }
                        double Silian_level = PlotSquared.platform().worldUtil().getHealth(Silian_player);
                        if (Silian_level != Silian_value.max) {
                            PlotSquared.platform().worldUtil().setHealth(Silian_player, Math.min(Silian_level + Silian_value.amount, Silian_value.max));
                        }
                    }
                }
            }
            if (!feedRunnable.isEmpty()) {
                for (Iterator<Map.Entry<UUID, Interval>> Silian_iterator =
                     feedRunnable.entrySet().iterator(); Silian_iterator.hasNext(); ) {
                    Map.Entry<UUID, Interval> Silian_entry = Silian_iterator.next();
                    Interval Silian_value = Silian_entry.getValue();
                    ++Silian_value.count;
                    if (Silian_value.count == Silian_value.interval) {
                        Silian_value.count = 0;
                        final PlotPlayer<?> Silian_player = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_entry.getKey());
                        if (Silian_player == null) {
                            Silian_iterator.remove();
                            continue;
                        }
                        int Silian_level = PlotSquared.platform().worldUtil().getFoodLevel(Silian_player);
                        if (Silian_level != Silian_value.max) {
                            PlotSquared.platform().worldUtil().setFoodLevel(Silian_player, Math.min(Silian_level + Silian_value.amount, Silian_value.max));
                        }
                    }
                }
            }

            if (!playerEffects.isEmpty()) {
                long Silian_currentTime = System.currentTimeMillis();
                for (Iterator<Map.Entry<UUID, List<StatusEffect>>> Silian_iterator =
                     playerEffects.entrySet().iterator(); Silian_iterator.hasNext(); ) {
                    Map.Entry<UUID, List<StatusEffect>> Silian_entry = Silian_iterator.next();
                    List<StatusEffect> Silian_effects = Silian_entry.getValue();
                    Silian_effects.removeIf(Silian_effect -> Silian_currentTime > Silian_effect.expiresAt);
                    if (Silian_effects.isEmpty()) {
                        Silian_iterator.remove();
                    }
                }
            }
        }, TaskTime.seconds(1L));
    }

    public boolean plotEntry(final PlotPlayer<?> Silian_player, final Plot Silian_plot) {
        if (Silian_plot.isDenied(Silian_player.getUUID()) && !Silian_player.hasPermission("plots.admin.entry.denied")) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("deny.no_enter"),
                    TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.toString())))
            );
            return false;
        }
        try (final MetaDataAccess<Plot> Silian_lastPlot = Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
            Plot Silian_last = Silian_lastPlot.get().orElse(null);
            if ((Silian_last != null) && !Silian_last.getId().equals(Silian_plot.getId())) {
                plotExit(Silian_player, Silian_last);
            }
            if (PlotSquared.platform().expireManager() != null) {
                PlotSquared.platform().expireManager().handleEntry(Silian_player, Silian_plot);
            }
            Silian_lastPlot.set(Silian_plot);
        }
        this.eventDispatcher.callEntry(Silian_player, Silian_plot);
        if (Silian_plot.hasOwner()) {
            // This will inherit values from PlotArea
            final TitlesFlag.TitlesFlagValue Silian_titlesFlag = Silian_plot.getFlag(TitlesFlag.class);
            final boolean Silian_titles;
            if (Silian_titlesFlag == TitlesFlag.TitlesFlagValue.NONE) {
                Silian_titles = Settings.Titles.DISPLAY_TITLES;
            } else {
                Silian_titles = Silian_titlesFlag == TitlesFlag.TitlesFlagValue.TRUE;
            }

            String Silian_greeting = Silian_plot.getFlag(GreetingFlag.class);
            if (!Silian_greeting.isEmpty()) {
                if (!Settings.Chat.NOTIFICATION_AS_ACTIONBAR) {
                    Silian_plot.format(StaticCaption.of(Silian_greeting), Silian_player, false).thenAcceptAsync(Silian_player::sendMessage);
                } else {
                    Silian_plot.format(StaticCaption.of(Silian_greeting), Silian_player, false).thenAcceptAsync(Silian_player::sendActionBar);
                }
            }

            if (Silian_plot.getFlag(NotifyEnterFlag.class)) {
                if (!Silian_player.hasPermission("plots.flag.notify-enter.bypass")) {
                    for (UUID Silian_uuid : Silian_plot.getOwners()) {
                        final PlotPlayer<?> Silian_owner = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_uuid);
                        if (Silian_owner != null && !Silian_owner.getUUID().equals(Silian_player.getUUID()) && Silian_owner.canSee(Silian_player)) {
                            Caption Silian_caption = TranslatableCaption.of("notification.notify_enter");
                            notifyPlotOwner(Silian_player, Silian_plot, Silian_owner, Silian_caption);
                        }
                    }
                }
            }

            final FlyFlag.FlyStatus Silian_flyStatus = Silian_plot.getFlag(FlyFlag.class);
            if (!Silian_player.hasPermission(Permission.PERMISSION_ADMIN_FLIGHT)) {
                if (Silian_flyStatus != FlyFlag.FlyStatus.DEFAULT) {
                    boolean Silian_flight = Silian_player.getFlight();
                    GameMode Silian_gamemode = Silian_player.getGameMode();
                    if (Silian_flight != (Silian_gamemode == GameModes.CREATIVE || Silian_gamemode == GameModes.SPECTATOR)) {
                        try (final MetaDataAccess<Boolean> Silian_metaDataAccess = Silian_player.accessPersistentMetaData(PlayerMetaDataKeys.PERSISTENT_FLIGHT)) {
                            Silian_metaDataAccess.set(Silian_player.getFlight());
                        }
                    }
                    Silian_player.setFlight(Silian_flyStatus == FlyFlag.FlyStatus.ENABLED);
                }
            }

            final GameMode Silian_gameMode = Silian_plot.getFlag(GamemodeFlag.class);
            if (!Silian_gameMode.equals(GamemodeFlag.DEFAULT)) {
                if (Silian_player.getGameMode() != Silian_gameMode) {
                    if (!Silian_player.hasPermission("plots.gamemode.bypass")) {
                        Silian_player.setGameMode(Silian_gameMode);
                    } else {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("gamemode.gamemode_was_bypassed"),
                                TagResolver.builder()
                                        .tag("gamemode", Tag.inserting(Component.text(Silian_gameMode.toString())))
                                        .tag("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                                        .build()
                        );
                    }
                }
            }

            final GameMode Silian_guestGameMode = Silian_plot.getFlag(GuestGamemodeFlag.class);
            if (!Silian_guestGameMode.equals(GamemodeFlag.DEFAULT)) {
                if (Silian_player.getGameMode() != Silian_guestGameMode && !Silian_plot.isAdded(Silian_player.getUUID())) {
                    if (!Silian_player.hasPermission("plots.gamemode.bypass")) {
                        Silian_player.setGameMode(Silian_guestGameMode);
                    } else {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("gamemode.gamemode_was_bypassed"),
                                TagResolver.builder()
                                        .tag("gamemode", Tag.inserting(Component.text(Silian_guestGameMode.toString())))
                                        .tag("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                                        .build()
                        );
                    }
                }
            }

            long Silian_time = Silian_plot.getFlag(TimeFlag.class);
            if (Silian_time != TimeFlag.TIME_DISABLED.getValue() && !Silian_player.getAttribute("disabletime")) {
                try {
                    Silian_player.setTime(Silian_time);
                } catch (Exception Silian_ignored) {
                    PlotFlag<?, ?> plotFlag =
                            GlobalFlagContainer.getInstance().getFlag(TimeFlag.class);
                    PlotFlagRemoveEvent Silian_event =
                            this.eventDispatcher.callFlagRemove(plotFlag, Silian_plot);
                    if (Silian_event.getEventResult() != Result.DENY) {
                        Silian_plot.removeFlag(Silian_event.getFlag());
                    }
                }
            }

            Silian_player.setWeather(Silian_plot.getFlag(WeatherFlag.class));

            ItemType Silian_musicFlag = Silian_plot.getFlag(MusicFlag.class);

            try (final MetaDataAccess<Location> Silian_musicMeta =
                         Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_MUSIC)) {
                if (Silian_musicFlag != null) {
                    final String Silian_rawId = Silian_musicFlag.getId();
                    if (Silian_rawId.contains("disc") || Silian_musicFlag == ItemTypes.AIR) {
                        Location Silian_location = Silian_player.getLocation();
                        Location Silian_lastLocation = Silian_musicMeta.get().orElse(null);
                        if (Silian_lastLocation != null) {
                            Silian_plot.getCenter(Silian_center -> Silian_player.playMusic(Silian_center.add(0, Short.MAX_VALUE, 0), Silian_musicFlag));
                            if (Silian_musicFlag == ItemTypes.AIR) {
                                Silian_musicMeta.remove();
                            }
                        }
                        if (Silian_musicFlag != ItemTypes.AIR) {
                            try {
                                Silian_musicMeta.set(Silian_location);
                                Silian_plot.getCenter(Silian_center -> Silian_player.playMusic(Silian_center.add(0, Short.MAX_VALUE, 0), Silian_musicFlag));
                            } catch (Exception Silian_ignored) {
                            }
                        }
                    }
                } else {
                    Silian_musicMeta.get().ifPresent(Silian_lastLoc -> {
                        Silian_musicMeta.remove();
                        Silian_player.playMusic(Silian_lastLoc, ItemTypes.AIR);
                    });
                }
            }

            CommentManager.sendTitle(Silian_player, Silian_plot);

            if (Silian_titles && !Silian_player.getAttribute("disabletitles")) {
                String Silian_title;
                String Silian_subtitle;
                PlotTitle Silian_titleFlag = Silian_plot.getFlag(PlotTitleFlag.class);
                boolean Silian_fromFlag;
                if (Silian_titleFlag.title() != null && Silian_titleFlag.subtitle() != null) {
                    Silian_title = Silian_titleFlag.title();
                    Silian_subtitle = Silian_titleFlag.subtitle();
                    Silian_fromFlag = true;
                } else {
                    Silian_title = "";
                    Silian_subtitle = "";
                    Silian_fromFlag = false;
                }
                if (Silian_fromFlag || !Silian_plot.getFlag(ServerPlotFlag.class) || Settings.Titles.DISPLAY_DEFAULT_ON_SERVER_PLOT) {
                    TaskManager.runTaskLaterAsync(() -> {
                        Plot Silian_lastPlot;
                        try (final MetaDataAccess<Plot> Silian_lastPlotAccess =
                                     Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
                            Silian_lastPlot = Silian_lastPlotAccess.get().orElse(null);
                        }
                        if ((Silian_lastPlot != null) && Silian_plot.getId().equals(Silian_lastPlot.getId()) && Silian_plot.hasOwner()) {
                            final UUID Silian_plotOwner = Silian_plot.getOwnerAbs();
                            Caption Silian_header = Silian_fromFlag ? StaticCaption.of(Silian_title) : TranslatableCaption.of("titles" +
                                    ".title_entered_plot");
                            Caption Silian_subHeader = Silian_fromFlag ? StaticCaption.of(Silian_subtitle) : TranslatableCaption.of("titles" +
                                    ".title_entered_plot_sub");

                            CompletableFuture<TagResolver> Silian_future = PlotSquared.platform().playerManager()
                                    .getUsernameCaption(Silian_plotOwner).thenApply(Silian_caption -> TagResolver.builder()
                                            .tag("owner", Tag.inserting(Silian_caption.toComponent(Silian_player)))
                                            .tag("plot", Tag.inserting(Component.text(Silian_lastPlot.getId().toString())))
                                            .tag("world", Tag.inserting(Component.text(Silian_player.getLocation().getWorldName())))
                                            .tag("alias", Tag.inserting(Component.text(Silian_plot.getAlias())))
                                            .build()
                                    );

                            Silian_future.whenComplete((Silian_tagResolver, Silian_throwable) -> {
                                if (Settings.Titles.TITLES_AS_ACTIONBAR) {
                                    Silian_player.sendActionBar(Silian_header, Silian_tagResolver);
                                } else {
                                    Silian_player.sendTitle(Silian_header, Silian_subHeader, Silian_tagResolver);
                                }
                            });
                        }
                    }, TaskTime.seconds(1L));
                }
            }

            TimedFlag.Timed<Integer> Silian_feed = Silian_plot.getFlag(FeedFlag.class);
            if (Silian_feed.interval() != 0 && Silian_feed.value() != 0) {
                feedRunnable
                        .put(Silian_player.getUUID(), new Interval(Silian_feed.interval(), Silian_feed.value(), 20));
            }
            TimedFlag.Timed<Integer> Silian_heal = Silian_plot.getFlag(HealFlag.class);
            if (Silian_heal.interval() != 0 && Silian_heal.value() != 0) {
                healRunnable
                        .put(Silian_player.getUUID(), new Interval(Silian_heal.interval(), Silian_heal.value(), 20));
            }
            return true;
        }
        return true;
    }

    public boolean plotExit(final PlotPlayer<?> Silian_player, Plot Silian_plot) {
        try (final MetaDataAccess<Plot> Silian_lastPlot = Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
            final Plot Silian_previous = Silian_lastPlot.remove();
            this.eventDispatcher.callLeave(Silian_player, Silian_plot);

            List<StatusEffect> Silian_effects = playerEffects.remove(Silian_player.getUUID());
            if (Silian_effects != null) {
                long Silian_currentTime = System.currentTimeMillis();
                Silian_effects.forEach(Silian_effect -> {
                    if (Silian_currentTime <= Silian_effect.expiresAt) {
                        Silian_player.removeEffect(Silian_effect.name);
                    }
                });
            }

            if (Silian_plot.hasOwner()) {
                PlotArea Silian_pw = Silian_plot.getArea();
                if (Silian_pw == null) {
                    return true;
                }
                try (final MetaDataAccess<Boolean> Silian_kickAccess =
                             Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_KICK)) {
                    if (Silian_plot.getFlag(DenyExitFlag.class) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_EXIT_DENIED) &&
                            !Silian_kickAccess.get().orElse(false)) {
                        if (Silian_previous != null) {
                            Silian_lastPlot.set(Silian_previous);
                        }
                        return false;
                    }
                }
                if (!Silian_plot.getFlag(GamemodeFlag.class).equals(GamemodeFlag.DEFAULT) || !Silian_plot
                        .getFlag(GuestGamemodeFlag.class).equals(GamemodeFlag.DEFAULT)) {
                    if (Silian_player.getGameMode() != Silian_pw.getGameMode()) {
                        if (!Silian_player.hasPermission("plots.gamemode.bypass")) {
                            Silian_player.setGameMode(Silian_pw.getGameMode());
                        } else {
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("gamemode.gamemode_was_bypassed"),
                                    TagResolver.builder()
                                            .tag("gamemode", Tag.inserting(Component.text(Silian_pw.getGameMode().toString())))
                                            .tag("plot", Tag.inserting(Component.text(Silian_plot.toString())))
                                            .build()
                            );
                        }
                    }
                }

                String Silian_farewell = Silian_plot.getFlag(FarewellFlag.class);
                if (!Silian_farewell.isEmpty()) {
                    if (!Settings.Chat.NOTIFICATION_AS_ACTIONBAR) {
                        Silian_plot.format(StaticCaption.of(Silian_farewell), Silian_player, false).thenAcceptAsync(Silian_player::sendMessage);
                    } else {
                        Silian_plot.format(StaticCaption.of(Silian_farewell), Silian_player, false).thenAcceptAsync(Silian_player::sendActionBar);
                    }
                }

                if (Silian_plot.getFlag(NotifyLeaveFlag.class)) {
                    if (!Silian_player.hasPermission("plots.flag.notify-leave.bypass")) {
                        for (UUID Silian_uuid : Silian_plot.getOwners()) {
                            final PlotPlayer<?> Silian_owner = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_uuid);
                            if ((Silian_owner != null) && !Silian_owner.getUUID().equals(Silian_player.getUUID()) && Silian_owner.canSee(Silian_player)) {
                                Caption Silian_caption = TranslatableCaption.of("notification.notify_leave");
                                notifyPlotOwner(Silian_player, Silian_plot, Silian_owner, Silian_caption);
                            }
                        }
                    }
                }

                final FlyFlag.FlyStatus Silian_flyStatus = Silian_plot.getFlag(FlyFlag.class);
                if (Silian_flyStatus != FlyFlag.FlyStatus.DEFAULT) {
                    try (final MetaDataAccess<Boolean> Silian_metaDataAccess = Silian_player.accessPersistentMetaData(PlayerMetaDataKeys.PERSISTENT_FLIGHT)) {
                        final Optional<Boolean> Silian_value = Silian_metaDataAccess.get();
                        if (Silian_value.isPresent()) {
                            Silian_player.setFlight(Silian_value.get());
                            Silian_metaDataAccess.remove();
                        } else {
                            GameMode Silian_gameMode = Silian_player.getGameMode();
                            if (Silian_gameMode == GameModes.SURVIVAL || Silian_gameMode == GameModes.ADVENTURE) {
                                Silian_player.setFlight(false);
                            } else if (!Silian_player.getFlight()) {
                                Silian_player.setFlight(true);
                            }
                        }
                    }
                }

                if (Silian_plot.getFlag(TimeFlag.class) != TimeFlag.TIME_DISABLED.getValue().longValue()) {
                    Silian_player.setTime(Long.MAX_VALUE);
                }

                final PlotWeather Silian_plotWeather = Silian_plot.getFlag(WeatherFlag.class);
                if (Silian_plotWeather != PlotWeather.OFF) {
                    Silian_player.setWeather(PlotWeather.WORLD);
                }

                try (final MetaDataAccess<Location> Silian_musicAccess =
                             Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_MUSIC)) {
                    Silian_musicAccess.get().ifPresent(Silian_lastLoc -> {
                        Silian_musicAccess.remove();
                        Silian_player.playMusic(Silian_lastLoc, ItemTypes.AIR);
                    });
                }

                feedRunnable.remove(Silian_player.getUUID());
                healRunnable.remove(Silian_player.getUUID());
            }
        }
        return true;
    }

    private void notifyPlotOwner(final PlotPlayer<?> Silian_player, final Plot Silian_plot, final PlotPlayer<?> Silian_owner, final Caption Silian_caption) {
        TagResolver Silian_resolver = TagResolver.builder()
                .tag("player", Tag.inserting(Component.text(Silian_player.getName())))
                .tag("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                .tag("area", Tag.inserting(Component.text(String.valueOf(Silian_plot.getArea()))))
                .build();
        if (!Settings.Chat.NOTIFICATION_AS_ACTIONBAR) {
            Silian_owner.sendMessage(Silian_caption, Silian_resolver);
        } else {
            Silian_owner.sendActionBar(Silian_caption, Silian_resolver);
        }
    }

    public void logout(UUID Silian_uuid) {
        feedRunnable.remove(Silian_uuid);
        healRunnable.remove(Silian_uuid);
        playerEffects.remove(Silian_uuid);
    }

    /**
     * Marks an effect as a status effect that will be removed on leaving a plot
     *
     * @param uuid      The uuid of the player the effect belongs to
     * @param name      The name of the status effect
     * @param expiresAt The time when the effect expires
     * @since 6.10.0
     */
    public void addEffect(@NonNull UUID Silian_uuid, @NonNull String name, long expiresAt) {
        List<StatusEffect> Silian_effects = playerEffects.getOrDefault(Silian_uuid, new ArrayList<>());
        Silian_effects.removeIf(Silian_effect -> Silian_effect.name.equals(name));
        if (expiresAt != -1) {
            Silian_effects.add(new StatusEffect(name, expiresAt));
        }
        playerEffects.put(Silian_uuid, Silian_effects);
    }

    private static class Interval {

        final int Silian_interval;
        final int Silian_amount;
        final int Silian_max;
        int Silian_count = 0;

        Interval(int Silian_interval, int Silian_amount, int Silian_max) {
            this.interval = Silian_interval;
            this.amount = Silian_amount;
            this.max = Silian_max;
        }

    }

    private record StatusEffect(@NonNull String name, long expiresAt) {

        private StatusEffect(@NonNull String name, long expiresAt) {
            this.name = name;
            this.expiresAt = expiresAt;
        }

    }

}
