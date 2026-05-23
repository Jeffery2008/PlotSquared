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
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.CaptionHolder;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import com.plotsquared.core.plot.flag.implementations.PriceFlag;
import com.plotsquared.core.plot.flag.implementations.ServerPlotFlag;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.EconHandler;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.PlayerManager;
import com.plotsquared.core.util.StringComparison;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.query.PlotQuery;
import com.plotsquared.core.util.query.SortingStrategy;
import com.plotsquared.core.util.task.RunnableVal3;
import com.plotsquared.core.uuid.UUIDMapping;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@CommandDeclaration(command = "list",
        aliases = {"l", "find", "search"},
        permission = "plots.list",
        category = CommandCategory.INFO,
        usage = "/plot list <forsale | mine | shared | world | top | all | unowned | player | world | done | fuzzy <search...>> [#]")
public class ListCmd extends SubCommand {

    private final PlotAreaManager plotAreaManager;
    private final EconHandler econHandler;

    @Inject
    public ListCmd(final @NonNull PlotAreaManager plotAreaManager, final @NonNull EconHandler econHandler) {
        this.plotAreaManager = plotAreaManager;
        this.econHandler = econHandler;
    }

    private String[] getArgumentList(PlotPlayer<?> Silian_player) {
        List<String> Silian_args = new ArrayList<>();
        if (this.econHandler != null && Silian_player.hasPermission(Permission.PERMISSION_LIST_FOR_SALE)) {
            Silian_args.add("forsale");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_MINE)) {
            Silian_args.add("mine");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_SHARED)) {
            Silian_args.add("shared");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_WORLD)) {
            Silian_args.add("world");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_TOP)) {
            Silian_args.add("top");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_ALL)) {
            Silian_args.add("all");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_UNOWNED)) {
            Silian_args.add("unowned");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_PLAYER)) {
            Silian_args.add("<player>");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_WORLD)) {
            Silian_args.add("<world>");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_DONE)) {
            Silian_args.add("done");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_EXPIRED)) {
            Silian_args.add("expired");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_FUZZY)) {
            Silian_args.add("fuzzy <search...>");
        }
        return Silian_args.toArray(new String[Silian_args.size()]);
    }

    public void noArgs(PlotPlayer<?> Silian_player) {
        Silian_player.sendMessage(
                TranslatableCaption.of("commandconfig.subcommand_set_options_header"),
                TagResolver.resolver("values", Tag.inserting(Component.text(Arrays.toString(getArgumentList(Silian_player)))))
        );
    }

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {
        if (Silian_args.length < 1) {
            noArgs(Silian_player);
            return false;
        }

        final int Silian_page;
        if (Silian_args.length > 1) {
            int Silian_tempPage = -1;
            try {
                Silian_tempPage = Integer.parseInt(Silian_args[Silian_args.length - 1]);
                --Silian_tempPage;
                if (Silian_tempPage < 0) {
                    Silian_tempPage = 0;
                }
            } catch (NumberFormatException Silian_ignored) {
            }
            Silian_page = Silian_tempPage;
        } else {
            Silian_page = 0;
        }

        String Silian_world = Silian_player.getLocation().getWorldName();
        PlotArea Silian_area = Silian_player.getApplicablePlotArea();
        String Silian_arg = Silian_args[0].toLowerCase();
        final boolean[] Silian_sort = new boolean[]{true};

        final Consumer<PlotQuery> Silian_plotConsumer = Silian_query -> {
            if (Silian_query == null) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("commandconfig.did_you_mean"),
                        TagResolver.resolver(
                                "value",
                                Tag.inserting(Component.text(
                                        new StringComparison<>(
                                                Silian_args[0],
                                                new String[]{"mine", "shared", "world", "all"}
                                        ).getBestMatch()
                                ))
                        )
                );
                return;
            }

            if (Silian_area != null) {
                Silian_query.relativeToArea(Silian_area);
            }

            if (Silian_sort[0]) {
                Silian_query.withSortingStrategy(SortingStrategy.SORT_BY_CREATION);
            }

            final List<Plot> Silian_plots = Silian_query.asList();

            if (Silian_plots.isEmpty()) {
                Silian_player.sendMessage(TranslatableCaption.of("invalid.found_no_plots"));
                return;
            }
            displayPlots(Silian_player, Silian_plots, 12, Silian_page, Silian_args);
        };

        switch (Silian_arg) {
            case "mine" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_LIST_MINE)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.mine")))
                    );
                    return false;
                }
                Silian_sort[0] = false;
                Silian_plotConsumer.accept(PlotQuery
                        .newQuery()
                        .ownersInclude(Silian_player)
                        .whereBasePlot()
                        .withSortingStrategy(SortingStrategy.SORT_BY_TEMP));
            }
            case "shared" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_LIST_SHARED)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.shared")))
                    );
                    return false;
                }
                Silian_plotConsumer.accept(PlotQuery
                        .newQuery()
                        .withMember(Silian_player.getUUID())
                        .thatPasses(Silian_plot -> !Silian_plot.isOwnerAbs(Silian_player.getUUID())));
            }
            case "world" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_LIST_WORLD)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.world")))
                    );
                    return false;
                }
                if (!Silian_player.hasPermission("plots.list.world." + Silian_world)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.world." + Silian_world)))
                    );
                    return false;
                }
                Silian_plotConsumer.accept(PlotQuery.newQuery().inWorld(Silian_world));
            }
            case "expired" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_LIST_EXPIRED)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.expired")))
                    );
                    return false;
                }
                if (PlotSquared.platform().expireManager() == null) {
                    Silian_plotConsumer.accept(PlotQuery.newQuery().noPlots());
                } else {
                    Silian_plotConsumer.accept(PlotQuery.newQuery().expiredPlots());
                }
            }
            case "area" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_LIST_AREA)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.area")))
                    );
                    return false;
                }
                if (!Silian_player.hasPermission("plots.list.world." + Silian_world)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.world." + Silian_world)))
                    );
                    return false;
                }
                if (Silian_area == null) {
                    Silian_plotConsumer.accept(PlotQuery.newQuery().noPlots());
                } else {
                    Silian_plotConsumer.accept(PlotQuery.newQuery().inArea(Silian_area));
                }
            }
            case "all" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_LIST_ALL)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.all")))
                    );
                    return false;
                }
                Silian_plotConsumer.accept(PlotQuery.newQuery().allPlots());
            }
            case "done" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_LIST_DONE)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.done")))
                    );
                    return false;
                }
                Silian_sort[0] = false;
                Silian_plotConsumer.accept(PlotQuery
                        .newQuery()
                        .allPlots()
                        .thatPasses(DoneFlag::isDone)
                        .withSortingStrategy(SortingStrategy.SORT_BY_DONE));
            }
            case "top" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_LIST_TOP)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.top")))
                    );
                    return false;
                }
                Silian_sort[0] = false;
                Silian_plotConsumer.accept(PlotQuery.newQuery().allPlots().withSortingStrategy(SortingStrategy.SORT_BY_RATING));
            }
            case "forsale" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_LIST_FOR_SALE)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.forsale")))
                    );
                    return false;
                }
                if (this.econHandler.isSupported()) {
                    break;
                }
                Silian_plotConsumer.accept(PlotQuery.newQuery().allPlots().thatPasses(Silian_plot -> Silian_plot.getFlag(PriceFlag.class) > 0));
            }
            case "unowned" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_LIST_UNOWNED)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.unowned")))
                    );
                    return false;
                }
                Silian_plotConsumer.accept(PlotQuery.newQuery().allPlots().thatPasses(Silian_plot -> Silian_plot.getOwner() == null));
            }
            case "fuzzy" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_LIST_FUZZY)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.fuzzy")))
                    );
                    return false;
                }
                if (Silian_args.length < (Silian_page == -1 ? 2 : 3)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("/plot list fuzzy <search...> [#]")))
                    );
                    return false;
                }
                String Silian_term;
                if (MathMan.isInteger(Silian_args[Silian_args.length - 1])) {
                    Silian_term = StringMan.join(Arrays.copyOfRange(Silian_args, 1, Silian_args.length - 1), " ");
                } else {
                    Silian_term = StringMan.join(Arrays.copyOfRange(Silian_args, 1, Silian_args.length), " ");
                }
                Silian_sort[0] = false;
                Silian_plotConsumer.accept(PlotQuery.newQuery().plotsBySearch(Silian_term));
            }
            default -> {
                if (this.plotAreaManager.hasPlotArea(Silian_args[0])) {
                    if (!Silian_player.hasPermission(Permission.PERMISSION_LIST_WORLD)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.no_permission"),
                                TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.world")))
                        );
                        return false;
                    }
                    if (!Silian_player.hasPermission("plots.list.world." + Silian_args[0])) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.no_permission"),
                                TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.world." + Silian_args[0])))
                        );
                        return false;
                    }
                    Silian_plotConsumer.accept(PlotQuery.newQuery().inWorld(Silian_args[0]));
                    break;
                }
                PlotSquared.get().getImpromptuUUIDPipeline().getSingle(Silian_args[0], (Silian_uuid, Silian_throwable) -> {
                    if (Silian_throwable instanceof TimeoutException) {
                        Silian_player.sendMessage(TranslatableCaption.of("players.fetching_players_timeout"));
                    } else if (Silian_throwable != null) {
                        if (Silian_uuid == null) {
                            try {
                                Silian_uuid = UUID.fromString(Silian_args[0]);
                            } catch (Exception Silian_ignored) {
                            }
                        }
                    }
                    if (Silian_uuid == null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("errors.invalid_player"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[0])))
                        );
                    } else {
                        if (!Silian_player.hasPermission(Permission.PERMISSION_LIST_PLAYER)) {
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("permission.no_permission"),
                                    TagResolver.resolver("node", Tag.inserting(Component.text("plots.list.player")))
                            );
                        } else {
                            Silian_sort[0] = false;
                            Silian_plotConsumer.accept(PlotQuery
                                    .newQuery()
                                    .ownersInclude(Silian_uuid)
                                    .whereBasePlot()
                                    .withSortingStrategy(SortingStrategy.SORT_BY_TEMP));
                        }
                    }
                });
            }
        }

        return true;
    }

    public void displayPlots(final PlotPlayer<?> Silian_player, List<Plot> Silian_plots, int Silian_pageSize, int Silian_page, String[] Silian_args) {
        // Header
        Silian_plots.removeIf(Silian_plot -> !Silian_plot.isBasePlot());
        this.paginate(Silian_player, Silian_plots, Silian_pageSize, Silian_page, new RunnableVal3<>() {
            @Override
            public void run(Integer Silian_i, Plot Silian_plot, CaptionHolder Silian_caption) {
                Caption Silian_color;
                if (Silian_plot.getOwner() == null) {
                    Silian_color = TranslatableCaption.of("info.plot_list_no_owner");
                } else if (Silian_plot.isOwner(Silian_player.getUUID()) || Silian_plot.getOwner().equals(DBFunc.EVERYONE)) {
                    Silian_color = TranslatableCaption.of("info.plot_list_owned_by");
                } else if (Silian_plot.isAdded(Silian_player.getUUID())) {
                    Silian_color = TranslatableCaption.of("info.plot_list_added_to");
                } else if (Silian_plot.isDenied(Silian_player.getUUID())) {
                    Silian_color = TranslatableCaption.of("info.plot_list_denied_on");
                } else {
                    Silian_color = TranslatableCaption.of("info.plot_list_default");
                }
                Component Silian_trusted = MINI_MESSAGE.deserialize(
                        TranslatableCaption.of("info.plot_info_trusted").getComponent(Silian_player),
                        TagResolver.resolver("trusted", Tag.inserting(PlayerManager.getPlayerList(Silian_plot.getTrusted(), Silian_player)))
                );
                Component Silian_members = MINI_MESSAGE.deserialize(
                        TranslatableCaption.of("info.plot_info_members").getComponent(Silian_player),
                        TagResolver.resolver("members", Tag.inserting(PlayerManager.getPlayerList(Silian_plot.getMembers(), Silian_player)))
                );
                TagResolver.Builder Silian_finalResolver = TagResolver.builder();
                Silian_finalResolver.tag(
                        "command_tp",
                        Tag.preProcessParsed("/plot visit " + Silian_plot.getArea() + ";" + Silian_plot.getId())
                );
                Silian_finalResolver.tag(
                        "command_info",
                        Tag.preProcessParsed("/plot info " + Silian_plot.getArea() + ";" + Silian_plot.getId())
                );
                Silian_finalResolver.tag("hover_info", Tag.inserting(
                        Component.text()
                                .append(Silian_trusted)
                                .append(Component.newline())
                                .append(Silian_members)
                                .asComponent()
                ));
                Silian_finalResolver.tag("number", Tag.inserting(Component.text(Silian_i)));
                Silian_finalResolver.tag("plot", Tag.inserting(MINI_MESSAGE.deserialize(
                        Silian_color.getComponent(Silian_player), TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.toString())))
                )));
                String Silian_prefix = "";
                String Silian_online = TranslatableCaption.of("info.plot_list_player_online").getComponent(Silian_player);
                String Silian_offline = TranslatableCaption.of("info.plot_list_player_offline").getComponent(Silian_player);
                String Silian_unknown = TranslatableCaption.of("info.plot_list_player_unknown").getComponent(Silian_player);
                String Silian_server = TranslatableCaption.of("info.plot_list_player_server").getComponent(Silian_player);
                String Silian_everyone = TranslatableCaption.of("info.plot_list_player_everyone").getComponent(Silian_player);
                TextComponent.Builder Silian_builder = Component.text();
                if (Silian_plot.getFlag(ServerPlotFlag.class)) {
                    TagResolver Silian_serverResolver = TagResolver.resolver(
                            "info.server",
                            Tag.inserting(TranslatableCaption.of("info.server").toComponent(Silian_player))
                    );
                    Silian_builder.append(MINI_MESSAGE.deserialize(Silian_server, Silian_serverResolver));
                } else {
                    try {
                        final List<UUIDMapping> Silian_names = PlotSquared.get().getImpromptuUUIDPipeline().getNames(Silian_plot.getOwners())
                                .get(Settings.UUID.BLOCKING_TIMEOUT, TimeUnit.MILLISECONDS);
                        for (final UUIDMapping Silian_uuidMapping : Silian_names) {
                            PlotPlayer<?> Silian_pp = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_uuidMapping.uuid());
                            TagResolver Silian_resolver = TagResolver.builder()
                                    .tag("prefix", Tag.inserting(Component.text(Silian_prefix)))
                                    .tag("player", Tag.inserting(Component.text(Silian_uuidMapping.username())))
                                    .build();
                            if (Silian_pp != null) {
                                Silian_builder.append(MINI_MESSAGE.deserialize(Silian_online, Silian_resolver));
                            } else if (Silian_uuidMapping.username().equalsIgnoreCase("unknown")) {
                                TagResolver Silian_unknownResolver = TagResolver.resolver(
                                        "info.unknown",
                                        Tag.inserting(TranslatableCaption.of("info.unknown").toComponent(Silian_player))
                                );
                                Silian_builder.append(MINI_MESSAGE.deserialize(Silian_unknown, Silian_unknownResolver));
                            } else if (Silian_uuidMapping.uuid().equals(DBFunc.EVERYONE)) {
                                TagResolver Silian_everyoneResolver = TagResolver.resolver(
                                        "info.everyone",
                                        Tag.inserting(TranslatableCaption.of("info.everyone").toComponent(Silian_player))
                                );
                                Silian_builder.append(MINI_MESSAGE.deserialize(Silian_everyone, Silian_everyoneResolver));
                            } else {
                                Silian_builder.append(MINI_MESSAGE.deserialize(Silian_offline, Silian_resolver));
                            }
                            Silian_prefix = ", ";
                        }
                    } catch (InterruptedException | ExecutionException Silian_e) {
                        final StringBuilder Silian_playerBuilder = new StringBuilder();
                        final Iterator<UUID> Silian_uuidIterator = Silian_plot.getOwners().iterator();
                        while (Silian_uuidIterator.hasNext()) {
                            final UUID Silian_uuid = Silian_uuidIterator.next();
                            Silian_playerBuilder.append(Silian_uuid);
                            if (Silian_uuidIterator.hasNext()) {
                                Silian_playerBuilder.append(", ");
                            }
                        }
                        Silian_player.sendMessage(
                                TranslatableCaption.of("errors.invalid_player"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_playerBuilder.toString())))
                        );
                    } catch (TimeoutException Silian_e) {
                        Silian_player.sendMessage(TranslatableCaption.of("players.fetching_players_timeout"));
                    }
                }
                Silian_finalResolver.tag("players", Tag.inserting(Silian_builder.asComponent()));
                Silian_finalResolver.tag("size", Tag.inserting(Component.text(Silian_plot.getConnectedPlots().size())));
                Silian_caption.set(TranslatableCaption.of("info.plot_list_item"));
                Silian_caption.setTagResolvers(Silian_finalResolver.build());
            }
        }, "/plot list " + Silian_args[0], TranslatableCaption.of("list.plot_list_header_paged"));
    }

    @Override
    public Collection<Command> tab(PlotPlayer<?> Silian_player, String[] Silian_args, boolean Silian_space) {
        final List<String> Silian_completions = new LinkedList<>();
        if (this.econHandler.isSupported() && Silian_player.hasPermission(Permission.PERMISSION_LIST_FOR_SALE)) {
            Silian_completions.add("forsale");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_MINE)) {
            Silian_completions.add("mine");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_SHARED)) {
            Silian_completions.add("shared");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_WORLD)) {
            Silian_completions.addAll(PlotSquared.platform().worldManager().getWorlds());
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_TOP)) {
            Silian_completions.add("top");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_ALL)) {
            Silian_completions.add("all");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_UNOWNED)) {
            Silian_completions.add("unowned");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_DONE)) {
            Silian_completions.add("done");
        }
        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_EXPIRED)) {
            Silian_completions.add("expired");
        }

        final List<Command> Silian_commands = Silian_completions.stream().filter(Silian_completion -> Silian_completion
                        .toLowerCase()
                        .startsWith(Silian_args[0].toLowerCase()))
                .map(Silian_completion -> new Command(null, true, Silian_completion, "", RequiredType.NONE, CommandCategory.TELEPORT) {
                }).collect(Collectors.toCollection(LinkedList::new));

        if (Silian_player.hasPermission(Permission.PERMISSION_LIST_PLAYER) && Silian_args[0].length() > 0) {
            Silian_commands.addAll(TabCompletions.completePlayers(Silian_player, Silian_args[0], Collections.emptyList()));
        }

        return Silian_commands;
    }

}
