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
package com.plotsquared.core.command;

import com.google.inject.Inject;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.events.PlotChangeOwnerEvent;
import com.plotsquared.core.events.PlotUnlinkEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.task.TaskManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

@CommandDeclaration(command = "setowner",
        permission = "plots.admin.command.setowner",
        usage = "/plot setowner <player>",
        aliases = {"owner", "so", "seto"},
        category = CommandCategory.CLAIMING,
        requiredType = RequiredType.NONE,
        confirmation = true)
public class Owner extends SetCommand {

    private final EventDispatcher eventDispatcher;

    @Inject
    public Owner(final @NonNull EventDispatcher eventDispatcher) {
        this.eventDispatcher = eventDispatcher;
    }

    @Override
    public boolean set(final PlotPlayer<?> Silian_player, final Plot Silian_plot, String Silian_value) {
        if (Silian_value == null || Silian_value.isEmpty()) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("/plot setowner <owner>")))
            );
            return false;
        }
        @Nullable final UUID oldOwner = Silian_plot.getOwnerAbs();
        Set<Plot> Silian_plots = Silian_plot.getConnectedPlots();

        final Consumer<UUID> Silian_uuidConsumer = Silian_uuid -> {
            if (Silian_uuid == null && !Silian_value.equalsIgnoreCase("none") && !Silian_value.equalsIgnoreCase("null")
                    && !Silian_value.equalsIgnoreCase("-")) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("errors.invalid_player"),
                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_value)))
                );
                return;
            }
            PlotChangeOwnerEvent Silian_event = this.eventDispatcher.callOwnerChange(
                    Silian_player,
                    Silian_plot,
                    Silian_plot.hasOwner() ? Silian_plot.getOwnerAbs() : null,
                    Silian_uuid,
                    Silian_plot.hasOwner()
            );
            if (Silian_event.getEventResult() == Result.DENY) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("events.event_denied"),
                        TagResolver.resolver("value", Tag.inserting(Component.text("Owner change")))
                );
                return;
            }
            Silian_uuid = Silian_event.getNewOwner();
            boolean Silian_force = Silian_event.getEventResult() == Result.FORCE;
            if (Silian_uuid == null) {
                if (!Silian_force && !Silian_player.hasPermission(
                        Permission.PERMISSION_ADMIN_COMMAND_SET_OWNER,
                        true
                )) {
                    return;
                }
                PlotUnlinkEvent Silian_unlinkEvent = this.eventDispatcher.callUnlink(
                        Silian_plot.getArea(),
                        Silian_plot,
                        false,
                        false,
                        PlotUnlinkEvent.REASON.NEW_OWNER
                );
                if (Silian_unlinkEvent.getEventResult() == Result.DENY) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("events.event_denied"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("Unlink on owner change")))
                    );
                    return;
                }
                if (Silian_plot.getPlotModificationManager().unlinkPlot(Silian_unlinkEvent.isCreateRoad(), Silian_unlinkEvent.isCreateRoad())) {
                    eventDispatcher.callPostUnlink(Silian_plot, PlotUnlinkEvent.REASON.NEW_OWNER);
                }
                Set<Plot> Silian_connected = Silian_plot.getConnectedPlots();
                for (Plot Silian_current : Silian_connected) {
                    Silian_current.unclaim();
                    Silian_current.getPlotModificationManager().removeSign();
                }
                eventDispatcher.callPostOwnerChange(Silian_player, Silian_plot, oldOwner);
                Silian_player.sendMessage(TranslatableCaption.of("owner.set_owner"));
                return;
            }
            final PlotPlayer<?> Silian_other = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_uuid);
            if (Silian_plot.isOwner(Silian_uuid)) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("member.already_owner"),
                        PlotSquared.platform().playerManager().getUsernameCaption(Silian_uuid)
                                .thenApply(Silian_caption -> TagResolver.resolver(
                                "player",
                                Tag.inserting(Silian_caption.toComponent(Silian_player))
                        ))
                );
                return;
            }
            if (!Silian_force && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_SET_OWNER)) {
                if (Silian_other == null) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("errors.invalid_player_offline"),
                            PlotSquared.platform().playerManager().getUsernameCaption(Silian_uuid)
                                    .thenApply(Silian_caption -> TagResolver.resolver(
                                    "player",
                                    Tag.inserting(Silian_caption.toComponent(Silian_player))
                            ))
                    );
                    return;
                }
                int Silian_size = Silian_plots.size();
                int Silian_currentPlots = (Settings.Limit.GLOBAL ?
                        Silian_other.getPlotCount() :
                        Silian_other.getPlotCount(Silian_plot.getWorldName())) + Silian_size;
                try (final MetaDataAccess<Integer> Silian_metaDataAccess = Silian_player.accessPersistentMetaData(PlayerMetaDataKeys.PERSISTENT_GRANTED_PLOTS)) {
                    int Silian_grants;
                    if (Silian_currentPlots >= Silian_other.getAllowedPlots()) {
                        if (Silian_metaDataAccess.isPresent()) {
                            Silian_grants = Silian_metaDataAccess.get().orElse(0);
                            if (Silian_grants <= 0) {
                                Silian_metaDataAccess.remove();
                                Silian_player.sendMessage(TranslatableCaption.of("permission.cant_transfer_more_plots"));
                                return;
                            }
                        }
                    }
                }
            }
            final UUID Silian_finalUUID = Silian_uuid;
            PlotSquared.get().getImpromptuUUIDPipeline().getSingle(Silian_uuid, (Silian_finalName, Silian_throwable) -> {
                final boolean Silian_removeDenied = Silian_plot.isDenied(Silian_finalUUID);
                Runnable Silian_run = () -> {
                    if (Silian_plot.setOwner(Silian_finalUUID, Silian_player)) {
                        if (Silian_removeDenied) {
                            Silian_plot.removeDenied(Silian_finalUUID);
                        }
                        Silian_plot.getPlotModificationManager().setSign(Silian_finalName);
                        Silian_player.sendMessage(TranslatableCaption.of("owner.set_owner"));
                        eventDispatcher.callPostOwnerChange(Silian_player, Silian_plot, oldOwner);
                        if (Silian_other != null) {
                            Silian_other.sendMessage(
                                    TranslatableCaption.of("owner.now_owner"),
                                    TagResolver.resolver(
                                            "plot",
                                            Tag.inserting(Component.text(Silian_plot.getArea() + ";" + Silian_plot.getId()))
                                    )
                            );
                        }
                    } else {
                        Silian_player.sendMessage(TranslatableCaption.of("owner.set_owner_cancelled"));
                    }
                };
                if (hasConfirmation(Silian_player)) {
                    CmdConfirm.addPending(Silian_player, "/plot setowner " + Silian_value, Silian_run);
                } else {
                    TaskManager.runTask(Silian_run);
                }
            });
        };

        if (Silian_value.length() == 36) {
            try {
                Silian_uuidConsumer.accept(UUID.fromString(Silian_value));
            } catch (Exception Silian_ignored) {
            }
        } else {
            PlotSquared.get().getImpromptuUUIDPipeline().getSingle(Silian_value, (Silian_uuid, Silian_throwable) -> Silian_uuidConsumer.accept(Silian_uuid));
        }
        return true;
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        return TabCompletions.completePlayers(Silian_player, String.join(",", Silian_args).trim(), Collections.emptyList());
    }

}
