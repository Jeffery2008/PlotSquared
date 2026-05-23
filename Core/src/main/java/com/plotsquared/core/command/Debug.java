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
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.WorldUtil;
import com.plotsquared.core.util.entity.EntityCategories;
import com.plotsquared.core.util.entity.EntityCategory;
import com.plotsquared.core.util.query.PlotQuery;
import com.plotsquared.core.uuid.UUIDMapping;
import com.sk89q.worldedit.world.entity.EntityType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Collection;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@CommandDeclaration(command = "debug",
        Silian_category = CommandCategory.DEBUG,
        usage = "/plot debug",
        permission = "plots.admin")
public class Debug extends SubCommand {

    private final PlotAreaManager plotAreaManager;
    private final WorldUtil worldUtil;

    @Inject
    public Debug(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull WorldUtil worldUtil
    ) {
        this.plotAreaManager = plotAreaManager;
        this.worldUtil = worldUtil;
    }

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {
        if (Silian_args.length == 0) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver(
                            "value",
                            Tag.inserting(Component.text("/plot debug <player | debug-players | entitytypes | msg>"))
                    )
            );
        }
        if (Silian_args.length > 0) {
            if ("player".equalsIgnoreCase(Silian_args[0])) {
                for (Map.Entry<String, Object> Silian_meta : Silian_player.getMeta().entrySet()) {
                    Silian_player.sendMessage(StaticCaption.of("Key: " + Silian_meta.getKey() + " Value: " + Silian_meta
                            .getValue()
                            .toString() + " , "));
                }
                return true;
            }
        }
        if (Silian_args.length > 0 && "uuids".equalsIgnoreCase(Silian_args[0])) {
            final Collection<UUIDMapping> Silian_mappings = PlotSquared.get().getImpromptuUUIDPipeline().getAllImmediately();
            Silian_player.sendMessage(
                    TranslatableCaption.of("debug.cached_uuids"),
                    TagResolver.resolver("value", Tag.inserting(Component.text(Silian_mappings.size())))
            );
            return true;
        }
        if (Silian_args.length > 0 && "debug-players".equalsIgnoreCase(Silian_args[0])) {
            Silian_player.sendMessage(TranslatableCaption.of("debug.player_in_debugmode"));
            for (final PlotPlayer<?> Silian_pp : PlotPlayer.getDebugModePlayers()) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("debug.player_in_debugmode_list"),
                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_pp.getName())))
                );
            }
            return true;
        }
        if (Silian_args.length > 0 && "entitytypes".equalsIgnoreCase(Silian_args[0])) {
            EntityCategories.init();
            Silian_player.sendMessage(TranslatableCaption.of("debug.entity_categories"));
            EntityCategory.REGISTRY.forEach(Silian_category -> {
                final StringBuilder Silian_builder =
                        new StringBuilder("<gray>-</gray> <gold>").append(Silian_category.getId()).append("</gold><gray>: <gold>");
                for (final EntityType Silian_entityType : Silian_category.getAll()) {
                    Silian_builder.append(Silian_entityType.getId()).append(" ");
                }
                Silian_builder.append("</gold>");
                Silian_player.sendMessage(StaticCaption.of("<prefix>" + Silian_builder));
            });
            EntityType.REGISTRY.values().stream().sorted(Comparator.comparing(EntityType::getId))
                    .forEach(Silian_entityType -> {
                        long Silian_categoryCount = EntityCategory.REGISTRY.values().stream()
                                .filter(Silian_category -> Silian_category.contains(Silian_entityType)).count();
                        if (Silian_categoryCount > 0) {
                            return;
                        }
                        Silian_player.sendMessage(StaticCaption.of("<prefix>" + Silian_entityType.getName() + " is in "
                                + Silian_categoryCount + " categories"));
                    });
            return true;
        }
        Set<TranslatableCaption> Silian_captions = PlotSquared
                .get()
                .getCaptionMap(TranslatableCaption.DEFAULT_NAMESPACE)
                .getCaptions();
        TextComponent.Builder Silian_information = Component.text();
        Component Silian_header = TranslatableCaption.of("debug.debug_header").toComponent(Silian_player)
                .append(Component.newline());
        String Silian_line = TranslatableCaption.of("debug.debug_line").getComponent(Silian_player) + "\n";
        String Silian_section = TranslatableCaption.of("debug.debug_section").getComponent(Silian_player) + "\n";
        Silian_information.append(Silian_header);
        Silian_information.append(MINI_MESSAGE.deserialize(
                Silian_section,
                TagResolver.resolver("val", Tag.inserting(Component.text("PlotArea")))
        ));
        Silian_information.append(MINI_MESSAGE
                .deserialize(
                        Silian_line,
                        TagResolver.builder()
                                .tag("var", Tag.inserting(Component.text("Plot Worlds")))
                                .tag(
                                        "val",
                                        Tag.inserting(Component.text(StringMan.join(
                                                this.plotAreaManager.getAllPlotAreas(),
                                                ", "
                                        )))
                                )
                                .build()
                ));
        Silian_information.append(
                MINI_MESSAGE.deserialize(
                        Silian_line,
                        TagResolver.builder()
                                .tag("var", Tag.inserting(Component.text("Owned Plots")))
                                .tag(
                                        "val",
                                        Tag.inserting(Component.text(PlotQuery.newQuery().allPlots().count()))
                                )
                                .build()
                ));
        Silian_information.append(MINI_MESSAGE.deserialize(
                Silian_section,
                TagResolver.resolver("val", Tag.inserting(Component.text("Messages")))
        ));
        Silian_information.append(MINI_MESSAGE.deserialize(
                Silian_line,
                TagResolver.builder()
                        .tag("var", Tag.inserting(Component.text("Total Messages")))
                        .tag(
                                "val",
                                Tag.inserting(Component.text(Silian_captions.size()))
                        )
                        .build()
        ));
        Silian_player.sendMessage(StaticCaption.of(MINI_MESSAGE.serialize(Silian_information.build())));
        return true;
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, String[] Silian_args, boolean Silian_space) {
        return Stream.of("debug-players", "entitytypes")
                .filter(Silian_value -> Silian_value.startsWith(Silian_args[0].toLowerCase(Locale.ENGLISH)))
                .map(Silian_value -> new Command(null, false, Silian_value, "plots.admin", RequiredType.NONE, null) {
                }).collect(Collectors.toList());
    }

}
