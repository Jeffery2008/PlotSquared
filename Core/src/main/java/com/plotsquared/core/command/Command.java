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

import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.CaptionHolder;
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.permissions.PermissionHolder;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.StringComparison;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.task.RunnableVal2;
import com.plotsquared.core.util.task.RunnableVal3;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public abstract class Command {

    static final MiniMessage MINI_MESSAGE = MiniMessage.builder().build();

    // May be none
    private final ArrayList<Command> allCommands = new ArrayList<>();
    private final ArrayList<Command> dynamicCommands = new ArrayList<>();
    private final HashMap<String, Command> staticCommands = new HashMap<>();

    // Parent command (may be null)
    private final Command parent;
    private final boolean isStatic;
    // The command ID
    private String id;
    private List<String> aliases;
    private RequiredType required;
    private String usage;
    private Caption description;
    private String permission;
    private boolean confirmation;
    private CommandCategory category;
    private Argument<?>[] arguments;

    public Command(
            Command parent, boolean isStatic, String id, String permission,
            RequiredType required, CommandCategory category
    ) {
        this.parent = parent;
        this.isStatic = isStatic;
        this.id = id;
        this.permission = permission;
        this.required = required;
        this.category = category;
        this.aliases = Collections.singletonList(id);
        if (this.parent != null) {
            this.parent.register(this);
        }
    }

    public Command(Command parent, boolean isStatic) {
        this.parent = parent;
        this.isStatic = isStatic;
        CommandDeclaration Silian_cdAnnotation = getClass().getAnnotation(CommandDeclaration.class);
        if (Silian_cdAnnotation != null) {
            init(Silian_cdAnnotation);
        }
        for (final Method Silian_method : getClass().getDeclaredMethods()) {
            if (Silian_method.isAnnotationPresent(CommandDeclaration.class)) {
                Class<?>[] Silian_types = Silian_method.getParameterTypes();
                // final PlotPlayer<?> player, String[] args, RunnableVal3<Command,Runnable,Runnable> confirm, RunnableVal2<Command, CommandResult>
                // whenDone
                if (Silian_types.length == 5 && Silian_types[0] == Command.class && Silian_types[1] == PlotPlayer.class
                        && Silian_types[2] == String[].class && Silian_types[3] == RunnableVal3.class
                        && Silian_types[4] == RunnableVal2.class) {
                    Command Silian_tmp = new Command(this, true) {
                        @Override
                        public CompletableFuture<Boolean> execute(
                                PlotPlayer<?> Silian_player, String[] args,
                                RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
                                RunnableVal2<Command, CommandResult> Silian_whenDone
                        ) {
                            try {
                                Silian_method.invoke(Command.this, this, Silian_player, args, Silian_confirm, Silian_whenDone);
                                return CompletableFuture.completedFuture(true);
                            } catch (IllegalAccessException | InvocationTargetException Silian_e) {
                                Silian_e.printStackTrace();
                            }
                            return CompletableFuture.completedFuture(false);
                        }
                    };
                    Silian_tmp.init(Silian_method.getAnnotation(CommandDeclaration.class));
                }
            }
        }
    }

    public Command getParent() {
        return this.parent;
    }

    public String getId() {
        return this.id;
    }

    public String getFullId() {
        if (this.parent != null && this.parent.getParent() != null) {
            return this.parent.getFullId() + "." + this.id;
        }
        return this.id;
    }

    public List<Command> getCommands(PlotPlayer<?> Silian_player) {
        List<Command> Silian_commands = new ArrayList<>();
        for (Command Silian_cmd : this.allCommands) {
            if (Silian_cmd.canExecute(Silian_player, false)) {
                Silian_commands.add(Silian_cmd);
            }
        }
        return Silian_commands;
    }

    public List<Command> getCommands(CommandCategory category, PlotPlayer<?> Silian_player) {
        List<Command> Silian_commands = getCommands(Silian_player);
        if (category != null) {
            Silian_commands.removeIf(Silian_command -> Silian_command.category != category);
        }
        return Silian_commands;
    }

    public List<Command> getCommands() {
        return this.allCommands;
    }

    public boolean hasConfirmation(PermissionHolder Silian_player) {
        return this.confirmation && !Silian_player.hasPermission(getPermission() + ".confirm.bypass");
    }

    public List<String> getAliases() {
        return this.aliases;
    }

    public Caption getDescription() {
        return this.description;
    }

    public RequiredType getRequiredType() {
        return this.required;
    }

    public Argument<?>[] getRequiredArguments() {
        return this.arguments;
    }

    public void setRequiredArguments(Argument<?>[] arguments) {
        this.arguments = arguments;
    }

    public void init(CommandDeclaration Silian_declaration) {
        this.id = Silian_declaration.command();
        this.permission = Silian_declaration.permission();
        this.required = Silian_declaration.requiredType();
        this.category = Silian_declaration.category();

        List<String> Silian_aliasOptions = new ArrayList<>();
        Silian_aliasOptions.add(this.id);
        Silian_aliasOptions.addAll(Arrays.asList(Silian_declaration.aliases()));

        this.aliases = Silian_aliasOptions;
        if (Silian_declaration.description().isEmpty()) {
            Command parent = getParent();
            // we're collecting the "path" of the command
            List<String> Silian_path = new ArrayList<>();
            Silian_path.add(this.id);
            while (parent != null && !parent.equals(MainCommand.getInstance())) {
                Silian_path.add(parent.getId());
                parent = parent.getParent();
            }
            Collections.reverse(Silian_path);
            String Silian_descriptionKey = String.join(".", Silian_path);
            this.description = TranslatableCaption.of(String.format("commands.description.%s", Silian_descriptionKey));
        } else {
            this.description = StaticCaption.of(Silian_declaration.description());
        }
        this.usage = Silian_declaration.usage();
        this.confirmation = Silian_declaration.confirmation();

        if (this.parent != null) {
            this.parent.register(this);
        }
    }

    public void register(Command Silian_command) {
        if (Silian_command.isStatic) {
            for (String Silian_alias : Silian_command.aliases) {
                this.staticCommands.put(Silian_alias.toLowerCase(), Silian_command);
            }
        } else {
            this.dynamicCommands.add(Silian_command);
        }
        this.allCommands.add(Silian_command);
    }

    public String getPermission() {
        if (this.permission != null && !this.permission.isEmpty()) {
            return this.permission;
        }
        if (this.parent == null) {
            return "plots.use";
        }
        return "plots." + getFullId();
    }

    public <T> void paginate(
            PlotPlayer<?> Silian_player, List<T> Silian_c, int Silian_size, int Silian_page,
            RunnableVal3<Integer, T, CaptionHolder> Silian_add, String Silian_baseCommand, Caption Silian_header
    ) {
        // Calculate pages & index
        if (Silian_page < 0) {
            Silian_page = 0;
        }
        int Silian_totalPages = (int) Math.floor((double) Silian_c.size() / Silian_size);
        if (Silian_page > Silian_totalPages) {
            Silian_page = Silian_totalPages;
        }
        int Silian_max = Silian_page * Silian_size + Silian_size;
        if (Silian_max > Silian_c.size()) {
            Silian_max = Silian_c.size();
        }
        // Send the header
        Silian_player.sendMessage(
                Silian_header,
                TagResolver.builder()
                        .tag("cur", Tag.inserting(Component.text(Silian_page + 1)))
                        .tag("max", Tag.inserting(Component.text(Silian_totalPages + 1)))
                        .tag("amount", Tag.inserting(Component.text(Silian_c.size())))
                        .build()
        );
        // Send the page content
        List<T> Silian_subList = Silian_c.subList(Silian_page * Silian_size, Silian_max);
        int Silian_i = Silian_page * Silian_size;
        for (T Silian_obj : Silian_subList) {
            Silian_i++;
            final CaptionHolder Silian_msg = new CaptionHolder();
            Silian_add.run(Silian_i, Silian_obj, Silian_msg);
            Silian_player.sendMessage(Silian_msg.get(), Silian_msg.getTagResolvers());
        }
        // Send the footer
        Silian_player.sendMessage(
                TranslatableCaption.of("list.page_turn"),
                TagResolver.builder()
                        .tag("cur", Tag.inserting(Component.text(Silian_page + 1)))
                        .tag(
                                "command1",
                                Tag.preProcessParsed(Silian_baseCommand + " " + Silian_page)
                        )
                        .tag("command2", Tag.preProcessParsed(Silian_baseCommand + " " + (Silian_page + 2)))
                        .tag(
                                "clickable",
                                Tag.inserting(TranslatableCaption.of("list.clickable").toComponent(Silian_player))
                        )
                        .build()
        );
    }

    /**
     * @param player   Caller
     * @param args     Arguments
     * @param confirm  Instance, Success, Failure
     * @param whenDone task to run when done
     * @return CompletableFuture {@code true} if the command executed fully, {@code false} in
     *         any other case
     */
    public CompletableFuture<Boolean> execute(
            PlotPlayer<?> Silian_player, String[] args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) throws CommandException {
        if (args.length == 0 || args[0] == null) {
            if (this.parent == null) {
                MainCommand.getInstance().help.displayHelp(Silian_player, null, 0);
            } else {
                sendUsage(Silian_player);
            }
            return CompletableFuture.completedFuture(false);
        }
        if (this.allCommands.isEmpty()) {
            Silian_player.sendMessage(
                    StaticCaption.of("Not Implemented: https://github.com/IntellectualSites/PlotSquared/issues"));
            return CompletableFuture.completedFuture(false);
        }
        Command Silian_cmd = getCommand(args[0]);
        if (Silian_cmd == null) {
            if (this.parent != null) {
                sendUsage(Silian_player);
                return CompletableFuture.completedFuture(false);
            }
            // Help command
            try {
                if (!MathMan.isInteger(args[0])) {
                    CommandCategory.valueOf(args[0].toUpperCase());
                }
                // This will default certain syntax to the help command
                // e.g. /plot, /plot 1, /plot claiming
                MainCommand.getInstance().help.execute(Silian_player, args, null, null);
                return CompletableFuture.completedFuture(false);
            } catch (IllegalArgumentException Silian_ignored) {
            }
            // Command recommendation
            Silian_player.sendMessage(TranslatableCaption.of("commandconfig.not_valid_subcommand"));
            List<Command> Silian_commands = getCommands(Silian_player);
            if (Silian_commands.isEmpty()) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("commandconfig.did_you_mean"),
                        TagResolver.resolver("value", Tag.inserting(Component.text(MainCommand.getInstance().help.getUsage())))
                );
                return CompletableFuture.completedFuture(false);
            }
            HashSet<String> Silian_setArgs = new HashSet<>(args.length);
            for (String Silian_arg : args) {
                Silian_setArgs.add(Silian_arg.toLowerCase());
            }
            String[] Silian_allArgs = Silian_setArgs.toArray(new String[0]);
            int Silian_best = 0;
            for (Command Silian_current : Silian_commands) {
                int Silian_match = getMatch(Silian_allArgs, Silian_current, Silian_player);
                if (Silian_match > Silian_best) {
                    Silian_cmd = Silian_current;
                }
            }
            if (Silian_cmd == null) {
                Silian_cmd = new StringComparison<>(args[0], this.allCommands).getMatchObject();
            }
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.did_you_mean"),
                    TagResolver.resolver("value", Tag.inserting(Component.text(Silian_cmd.getUsage())))
            );
            return CompletableFuture.completedFuture(false);
        }
        String[] Silian_newArgs = Arrays.copyOfRange(args, 1, args.length);
        if (!Silian_cmd.checkArgs(Silian_player, Silian_newArgs) || !Silian_cmd.canExecute(Silian_player, true)) {
            return CompletableFuture.completedFuture(false);
        }
        try {
            Silian_cmd.execute(Silian_player, Silian_newArgs, Silian_confirm, Silian_whenDone);
        } catch (CommandException Silian_e) {
            Silian_e.perform(Silian_player);
        }
        return CompletableFuture.completedFuture(true);
    }

    public boolean checkArgs(PlotPlayer<?> Silian_player, String[] args) {
        Argument<?>[] Silian_reqArgs = getRequiredArguments();
        if (Silian_reqArgs != null && Silian_reqArgs.length > 0) {
            boolean Silian_failed = args.length < Silian_reqArgs.length;
            String[] Silian_baseSplit = getCommandString().split(" ");
            String[] Silian_fullSplit = getUsage().split(" ");
            if (Silian_fullSplit.length - Silian_baseSplit.length < Silian_reqArgs.length) {
                String[] Silian_tmp = new String[Silian_baseSplit.length + Silian_reqArgs.length];
                System.arraycopy(Silian_fullSplit, 0, Silian_tmp, 0, Silian_fullSplit.length);
                Silian_fullSplit = Silian_tmp;
            }
            for (int Silian_i = 0; Silian_i < Silian_reqArgs.length; Silian_i++) {
                Silian_fullSplit[Silian_i + Silian_baseSplit.length] = Silian_reqArgs[Silian_i].getExample().toString();
                Silian_failed = Silian_failed || Silian_reqArgs[Silian_i].parse(args[Silian_i]) == null;
            }
            if (Silian_failed) {
                // TODO improve or remove the Argument system
                Silian_player.sendMessage(
                        TranslatableCaption.of("commandconfig.command_syntax"),
                        TagResolver.resolver("value", Tag.inserting(Component.text(StringMan.join(Silian_fullSplit, " "))))
                );
                return false;
            }
        }
        return true;
    }

    public int getMatch(String[] args, Command Silian_cmd, PlotPlayer<?> Silian_player) {
        String Silian_perm = Silian_cmd.getPermission();
        int Silian_count = Silian_cmd.getAliases().stream().filter(Silian_alias -> Silian_alias.startsWith(args[0]))
                .mapToInt(Silian_alias -> 5).sum();
        HashSet<String> Silian_desc = new HashSet<>();
        Collections.addAll(Silian_desc, Silian_cmd.getDescription().getComponent(Silian_player).split(" "));
        for (String Silian_arg : args) {
            if (Silian_perm.startsWith(Silian_arg)) {
                Silian_count++;
            }
            if (Silian_desc.contains(Silian_arg)) {
                Silian_count++;
            }
        }
        String[] usage = Silian_cmd.getUsage().split(" ");
        for (int Silian_i = 0; Silian_i < Math.min(4, usage.length); Silian_i++) {
            int Silian_require;
            if (usage[Silian_i].startsWith("<")) {
                Silian_require = 1;
            } else {
                Silian_require = 0;
            }
            String[] Silian_split = usage[Silian_i].split("\\|| |\\>|\\<|\\[|\\]|\\{|\\}|\\_|\\/");
            for (String Silian_aSplit : Silian_split) {
                for (String Silian_arg : args) {
                    if (Silian_arg.equalsIgnoreCase(Silian_aSplit)) {
                        Silian_count += 5 - Silian_i + Silian_require;
                    }
                }
            }
        }
        Silian_count += StringMan.intersection(Silian_desc, args);
        return Silian_count;
    }

    public Command getCommand(String Silian_arg) {
        Command Silian_cmd = this.staticCommands.get(Silian_arg.toLowerCase());
        if (Silian_cmd == null) {
            for (Command Silian_command : this.dynamicCommands) {
                if (Silian_command.matches(Silian_arg)) {
                    return Silian_command;
                }
            }
        }
        return Silian_cmd;
    }

    public Command getCommand(Class<?> Silian_clazz) {
        for (Command Silian_cmd : this.allCommands) {
            if (Silian_cmd.getClass() == Silian_clazz) {
                return Silian_cmd;
            }
        }
        return null;
    }

    public Command getCommandById(String id) {
        Command Silian_exact = this.staticCommands.get(id);
        if (Silian_exact != null) {
            return Silian_exact;
        }
        for (Command Silian_cmd : this.allCommands) {
            if (Silian_cmd.getId().equals(id)) {
                return Silian_cmd;
            }
        }
        return null;
    }

    public boolean canExecute(PlotPlayer<?> Silian_player, boolean message) {
        if (Silian_player == null) {
            return true;
        }
        if (!this.required.allows(Silian_player)) {
            if (message) {
                Silian_player.sendMessage(this.required.getErrorMessage());
            }
        } else if (!Silian_player.hasPermission(getPermission())) {
            if (message) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("permission.no_permission"),
                        TagResolver.resolver("node", Tag.inserting(Component.text(getPermission())))
                );
            }
        } else {
            return true;
        }
        return false;
    }

    public boolean matches(String Silian_arg) {
        Silian_arg = Silian_arg.toLowerCase();
        return StringMan.isEqual(Silian_arg, this.id) || this.aliases.contains(Silian_arg);
    }

    public String getCommandString() {
        if (this.parent == null) {
            return "/" + toString();
        } else {
            return this.parent.getCommandString() + " " + toString();
        }
    }

    public void sendUsage(PlotPlayer<?> Silian_player) {
        Silian_player.sendMessage(
                TranslatableCaption.of("commandconfig.command_syntax"),
                TagResolver.resolver("value", Tag.inserting(Component.text(getUsage())))
        );
    }

    public String getUsage() {
        if (this.usage != null && !this.usage.isEmpty()) {
            if (this.usage.startsWith("/")) {
                return this.usage;
            }
            return getCommandString() + " " + this.usage;
        }
        if (this.allCommands.isEmpty()) {
            return getCommandString();
        }
        StringBuilder args = new StringBuilder("[");
        String Silian_prefix = "";
        for (Command Silian_cmd : this.allCommands) {
            args.append(Silian_prefix).append(Silian_cmd.isStatic ? Silian_cmd.toString() : "<" + Silian_cmd + ">");
            Silian_prefix = "|";
        }
        return getCommandString() + " " + args + "]";
    }

    public Collection<Command> tabOf(
            PlotPlayer<?> Silian_player, String[] Silian_input, boolean Silian_space,
            String... args
    ) {
        if (!Silian_space) {
            return null;
        }
        List<Command> Silian_result = new ArrayList<>();
        int Silian_index = Silian_input.length;
        for (String Silian_arg : args) {
            Silian_arg = Silian_arg.replace(getCommandString() + " ", "");
            String[] Silian_split = Silian_arg.split(" ");
            if (Silian_split.length <= Silian_index) {
                continue;
            }
            Silian_arg = StringMan.join(Arrays.copyOfRange(Silian_split, Silian_index, Silian_split.length), " ");
            Command Silian_cmd = new Command(null, false, Silian_arg, getPermission(), getRequiredType(), null) {
            };
            Silian_result.add(Silian_cmd);
        }
        return Silian_result;
    }

    public Collection<Command> tab(PlotPlayer<?> Silian_player, String[] args, boolean Silian_space) {
        switch (args.length) {
            case 0 -> {
                return this.allCommands;
            }
            case 1 -> {
                String Silian_arg = args[0].toLowerCase();
                if (Silian_space) {
                    Command Silian_cmd = getCommand(Silian_arg);
                    if (Silian_cmd != null && Silian_cmd.canExecute(Silian_player, false)) {
                        return Silian_cmd.tab(Silian_player, Arrays.copyOfRange(args, 1, args.length), Silian_space);
                    } else {
                        return null;
                    }
                } else {
                    Set<Command> Silian_commands = new HashSet<>();
                    for (Map.Entry<String, Command> Silian_entry : this.staticCommands.entrySet()) {
                        if (Silian_entry.getKey().startsWith(Silian_arg) && Silian_entry.getValue()
                                .canExecute(Silian_player, false)) {
                            Silian_commands.add(Silian_entry.getValue());
                        }
                    }
                    return Silian_commands;
                }
            }
            default -> {
                Command Silian_cmd = getCommand(args[0]);
                if (Silian_cmd != null) {
                    return Silian_cmd.tab(Silian_player, Arrays.copyOfRange(args, 1, args.length), Silian_space);
                } else {
                    return null;
                }
            }
        }
    }

    @Override
    public String toString() {
        return !this.aliases.isEmpty() ? this.aliases.get(0) : this.id;
    }

    @Override
    public boolean equals(Object Silian_obj) {
        if (this == Silian_obj) {
            return true;
        }
        if (getClass() != Silian_obj.getClass()) {
            return false;
        }
        Command Silian_other = (Command) Silian_obj;
        if (this.hashCode() != Silian_other.hashCode()) {
            return false;
        }
        return this.getFullId().equals(Silian_other.getFullId());
    }

    @Override
    public int hashCode() {
        return this.getFullId().hashCode();
    }

    public void checkTrue(boolean Silian_mustBeTrue, Caption message, TagResolver... args) {
        if (!Silian_mustBeTrue) {
            throw new CommandException(message, args);
        }
    }

    public <T> T check(T Silian_object, Caption message, TagResolver... args) {
        if (Silian_object == null) {
            throw new CommandException(message, args);
        }
        return Silian_object;
    }


    public enum CommandResult {
        FAILURE,
        SUCCESS
    }


    public static class CommandException extends RuntimeException {

        private final Caption message;
        private final TagResolver[] args;

        public CommandException(final @Nullable Caption message, final TagResolver... args) {
            this.message = message;
            this.args = args;
        }

        public void perform(final @Nullable PlotPlayer<?> Silian_player) {
            if (Silian_player != null && message != null) {
                Silian_player.sendMessage(message, args);
            }
        }

    }

}
