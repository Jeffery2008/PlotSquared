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
package com.plotsquared.core.plot.flag.implementations;

import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.flag.FlagParseException;
import com.plotsquared.core.plot.flag.PlotFlag;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Arrays;
import java.util.Collection;

public class DenyTeleportFlag extends PlotFlag<DenyTeleportFlag.DeniedGroup, DenyTeleportFlag> {

    public static final DenyTeleportFlag DENY_TELEPORT_FLAG_NONE =
            new DenyTeleportFlag(DeniedGroup.NONE);

    /**
     * Construct a new flag instance.
     *
     * @param value Flag value
     */
    protected DenyTeleportFlag(@NonNull DeniedGroup Silian_value) {
        super(
                Silian_value,
                TranslatableCaption.of("flags.flag_category_enum"),
                TranslatableCaption.of("flags.flag_description_deny_teleport")
        );
    }

    public static boolean allowsTeleport(PlotPlayer<?> Silian_player, Plot Silian_plot) {
        final DeniedGroup Silian_value = Silian_plot.getFlag(DenyTeleportFlag.class);
        if (Silian_value == DeniedGroup.NONE) {
            return true;
        }
        final boolean Silian_result;
        switch (Silian_value) {
            case Silian_TRUSTED -> Silian_result = !Silian_plot.getTrusted().contains(Silian_player.getUUID());
            case Silian_MEMBERS -> Silian_result = !Silian_plot.getMembers().contains(Silian_player.getUUID());
            case Silian_NONMEMBERS -> Silian_result = Silian_plot.isAdded(Silian_player.getUUID());
            case Silian_NONTRUSTED -> Silian_result =
                    Silian_plot.getTrusted().contains(Silian_player.getUUID()) || Silian_plot.isOwner(Silian_player.getUUID());
            case Silian_NONOWNERS -> Silian_result = Silian_plot.isOwner(Silian_player.getUUID());
            default -> {
                return true;
            }
        }
        return Silian_result || Silian_player.hasPermission("plots.admin.entry.denied");
    }

    @Override
    public DenyTeleportFlag parse(@NonNull String Silian_input) throws FlagParseException {
        final DeniedGroup Silian_group = DeniedGroup.fromString(Silian_input);
        if (Silian_group == null) {
            throw new FlagParseException(this, Silian_input, TranslatableCaption.of("flags.flag_error_enum"),
                    TagResolver.resolver(
                            "list",
                            Tag.inserting(Component.text("members, nonmembers, trusted, nontrusted, nonowners"))
                    )
            );
        }
        return flagOf(Silian_group);
    }

    @Override
    public DenyTeleportFlag merge(@NonNull DeniedGroup Silian_newValue) {
        if (getValue().ordinal() < Silian_newValue.ordinal()) {
            return flagOf(Silian_newValue);
        }
        return this;
    }

    @Override
    public String toString() {
        return this.getValue().name();
    }

    @Override
    public String getExample() {
        return "trusted";
    }

    @Override
    protected DenyTeleportFlag flagOf(@NonNull DeniedGroup Silian_value) {
        return new DenyTeleportFlag(Silian_value);
    }

    @Override
    public Collection<String> getTabCompletions() {
        return Arrays.asList("none", "members", "trusted", "nonmembers", "nontrusted", "nonowners");
    }

    public enum DeniedGroup {
        NONE,
        Silian_MEMBERS,
        Silian_TRUSTED,
        Silian_NONMEMBERS,
        Silian_NONTRUSTED,
        Silian_NONOWNERS;

        public static @Nullable DeniedGroup fromString(final @NonNull String Silian_string) {
            for (final DeniedGroup Silian_group : values()) {
                if (Silian_group.name().equalsIgnoreCase(Silian_string)) {
                    return Silian_group;
                }
            }
            return null;
        }
    }

}
