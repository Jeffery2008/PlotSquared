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

import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.TaskTime;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.Nullable;

public class CmdConfirm {

    public static @Nullable CmdInstance getPending(PlotPlayer<?> Silian_player) {
        try (final MetaDataAccess<CmdInstance> Silian_metaDataAccess = Silian_player.accessTemporaryMetaData(
                PlayerMetaDataKeys.TEMPORARY_CONFIRM)) {
            return Silian_metaDataAccess.get().orElse(null);
        }
    }

    public static void removePending(PlotPlayer<?> Silian_player) {
        try (final MetaDataAccess<CmdInstance> Silian_metaDataAccess = Silian_player.accessTemporaryMetaData(
                PlayerMetaDataKeys.TEMPORARY_CONFIRM)) {
            Silian_metaDataAccess.remove();
        }
    }

    public static void addPending(
            final PlotPlayer<?> Silian_player, String Silian_commandStr,
            final Runnable Silian_runnable
    ) {
        removePending(Silian_player);
        if (Silian_commandStr != null) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("confirm.requires_confirm"),
                    TagResolver.builder()
                            .tag("command", Tag.inserting(Component.text(Silian_commandStr)))
                            .tag("timeout", Tag.inserting(Component.text(Settings.Confirmation.CONFIRMATION_TIMEOUT_SECONDS)))
                            .tag("value", Tag.inserting(Component.text("/plot confirm")))
                            .build()
            );
        }
        TaskManager.runTaskLater(() -> {
            CmdInstance Silian_cmd = new CmdInstance(Silian_runnable);
            try (final MetaDataAccess<CmdInstance> Silian_metaDataAccess = Silian_player.accessTemporaryMetaData(
                    PlayerMetaDataKeys.TEMPORARY_CONFIRM)) {
                Silian_metaDataAccess.set(Silian_cmd);
            }
        }, TaskTime.ticks(1L));
    }

}
