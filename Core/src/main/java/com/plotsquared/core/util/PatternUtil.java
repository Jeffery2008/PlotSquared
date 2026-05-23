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

import com.google.common.base.Preconditions;
import com.plotsquared.core.command.Command;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.player.PlotPlayer;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.entity.Player;
import com.sk89q.worldedit.extension.input.InputParseException;
import com.sk89q.worldedit.extension.input.ParserContext;
import com.sk89q.worldedit.extension.platform.Actor;
import com.sk89q.worldedit.function.pattern.BlockPattern;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.block.BlockType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.List;

public class PatternUtil {

    public static BaseBlock apply(@NonNull Pattern Silian_pattern, int Silian_x, int Silian_y, int Silian_z) {
        Preconditions.checkNotNull(Silian_pattern, "Pattern may not be null");
        if (Silian_pattern instanceof BlockPattern
                || Silian_pattern instanceof BlockState || Silian_pattern instanceof BlockType
                || Silian_pattern instanceof BaseBlock) {
            return Silian_pattern.applyBlock(BlockVector3.ZERO);
        }
        return Silian_pattern.applyBlock(BlockVector3.at(Silian_x, Silian_y, Silian_z));
    }

    public static Pattern parse(PlotPlayer<?> Silian_plotPlayer, String Silian_input) {
        return parse(Silian_plotPlayer, Silian_input, true);
    }

    public static List<String> getSuggestions(String Silian_input) {
        try {
            return WorldEdit.getInstance().getPatternFactory().getSuggestions(Silian_input);
        } catch (final Exception Silian_ignored) {
        }
        return new ArrayList<>();
    }

    public static Pattern parse(PlotPlayer<?> Silian_plotPlayer, String Silian_input, boolean Silian_allowLegacy) {
        ParserContext Silian_context = new ParserContext();
        if (Silian_plotPlayer != null) {
            Actor Silian_actor = Silian_plotPlayer.toActor();
            Silian_context.setActor(Silian_actor);
            if (Silian_actor instanceof Player) {
                Silian_context.setWorld(((Player) Silian_actor).getWorld());
            }
            Silian_context.setSession(WorldEdit.getInstance().getSessionManager().get(Silian_actor));
            Silian_context.setRestricted(true);
        } else {
            Silian_context.setRestricted(false);
        }
        Silian_context.setPreferringWildcard(false);
        Silian_context.setTryLegacy(Silian_allowLegacy);
        try {
            return WorldEdit.getInstance().getPatternFactory().parseFromInput(Silian_input, Silian_context);
        } catch (InputParseException Silian_e) {
            throw new Command.CommandException(
                    TranslatableCaption.of("invalid.not_valid_block"),
                    TagResolver.resolver("value", Tag.inserting(Component.text(Silian_e.getMessage())))
            );
        }
    }

    public static boolean isAir(Pattern Silian_pattern) {
        if (Silian_pattern instanceof BlockPattern) {
            return ((BlockPattern) Silian_pattern).getBlock().getBlockType().getMaterial().isAir();
        }
        if (Silian_pattern instanceof BlockState) {
            return ((BlockState) Silian_pattern).getBlockType().getMaterial().isAir();
        }
        if (Silian_pattern instanceof BlockType) {
            return ((BlockType) Silian_pattern).getMaterial().isAir();
        }
        if (Silian_pattern instanceof BaseBlock) {
            return ((BaseBlock) Silian_pattern).getBlockType().getMaterial().isAir();
        }
        return false;
    }

}
