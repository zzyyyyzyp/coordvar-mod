package com.example.coordinatevariables.command;

import com.example.coordinatevariables.CoordinateValue;
import com.example.coordinatevariables.CoordinateVariableExceptions;
import com.example.coordinatevariables.CoordinateVariableName;
import com.example.coordinatevariables.CoordinateVariableStore;
import com.example.coordinatevariables.CoordinateVariableStore.StorageException;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.phys.Vec3;

/**
 * Registers {@code /coordvar} and all of its subcommands.
 */
public final class CoordinateVariableCommands {
    public static final String ROOT = "coordvar";
    private static final String NAME_ARGUMENT = "name";
    private static final String POSITION_ARGUMENT = "pos";

    private static final List<String> SET_ALIASES = List.of("set", "create", "add", "modify", "update");
    private static final List<String> REMOVE_ALIASES = List.of("remove", "delete", "del");

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static final Predicate<CommandSourceStack> MODIFY_PERMISSION =
            (Predicate) Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER));

    private static final SuggestionProvider<CommandSourceStack> NAME_SUGGESTIONS = findNameSuggestions();

    private CoordinateVariableCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(buildRoot());
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildRoot() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(ROOT)
                .executes(context -> help(context.getSource()));

        for (String alias : SET_ALIASES) {
            root.then(Commands.literal(alias)
                    .requires(MODIFY_PERMISSION)
                    .then(nameArgument()
                            .then(Commands.argument(POSITION_ARGUMENT, CommandArgumentCompat.position())
                                    .executes(CoordinateVariableCommands::set))));
        }

        for (String alias : REMOVE_ALIASES) {
            root.then(Commands.literal(alias)
                    .requires(MODIFY_PERMISSION)
                    .then(nameArgument()
                            .executes(CoordinateVariableCommands::remove)));
        }

        root.then(Commands.literal("get")
                .then(nameArgument()
                        .executes(CoordinateVariableCommands::get)));
        root.then(Commands.literal("list").executes(CoordinateVariableCommands::list));
        root.then(Commands.literal("help").executes(context -> help(context.getSource())));
        return root;
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> nameArgument() {
        RequiredArgumentBuilder<CommandSourceStack, String> argument =
                Commands.argument(NAME_ARGUMENT, CommandArgumentCompat.word());
        return argument.suggests(NAME_SUGGESTIONS);
    }

    @SuppressWarnings("unchecked")
    private static SuggestionProvider<CommandSourceStack> findNameSuggestions() {
        try {
            // This class only exists in Minecraft 26.4 and newer.
            Class.forName("net.minecraft.commands.suggestions.SuggestionProviders");
            Method create = NameSuggestions.class.getMethod("create");
            return (SuggestionProvider<CommandSourceStack>) create.invoke(null);
        } catch (ClassNotFoundException ignored) {
            // 26.1-26.3 use ordinary Brigadier suggestion providers.
            return (context, builder) -> {
                try {
                    String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
                    for (String name : CoordinateVariableStore.get(context.getSource().getServer()).names()) {
                        if (name.toLowerCase(Locale.ROOT).startsWith(remaining)) {
                            builder.suggest(name);
                        }
                    }
                } catch (RuntimeException ignoredFailure) {
                    // Suggestions must never make the command tree fail to open.
                }
                return builder.buildFuture();
            };
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable("commands.coordinate_variables.help"), false);
        return 1;
    }

    private static int set(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        String name = validNameArgument(context);
        Vec3 position = Vec3Argument.getVec3(context, POSITION_ARGUMENT);
        if (!isFinite(position)) {
            throw CoordinateVariableExceptions.nonFiniteCoordinate();
        }

        try {
            boolean created = CoordinateVariableStore.get(source.getServer())
                    .put(name, position.x, position.y, position.z);
            CoordinateValue value = new CoordinateValue(position.x, position.y, position.z);
            String messageKey = created
                    ? "commands.coordinate_variables.created"
                    : "commands.coordinate_variables.updated";
            source.sendSuccess(() -> Component.translatable(messageKey, "$" + name, value.display()), false);
            return 1;
        } catch (StorageException e) {
            return storageFailure(source, e);
        }
    }

    private static int remove(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        String name = validNameArgument(context);

        try {
            CoordinateValue removed = CoordinateVariableStore.get(source.getServer()).remove(name);
            if (removed == null) {
                throw CoordinateVariableExceptions.unknown(name);
            }
            source.sendSuccess(() -> Component.translatable(
                    "commands.coordinate_variables.removed", "$" + name, removed.display()), false);
            return 1;
        } catch (StorageException e) {
            return storageFailure(source, e);
        }
    }

    private static int get(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        String name = validNameArgument(context);

        try {
            CoordinateValue value = CoordinateVariableStore.get(source.getServer()).get(name);
            if (value == null) {
                throw CoordinateVariableExceptions.unknown(name);
            }
            source.sendSuccess(() -> Component.translatable(
                    "commands.coordinate_variables.get", "$" + name, value.display()), false);
            return 1;
        } catch (StorageException e) {
            return storageFailure(source, e);
        }
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        try {
            CoordinateVariableStore store = CoordinateVariableStore.get(source.getServer());
            List<String> names = store.names();
            if (names.isEmpty()) {
                source.sendSuccess(() -> Component.translatable("commands.coordinate_variables.list.empty"), false);
                return 1;
            }

            MutableComponent output = Component.translatable("commands.coordinate_variables.list.header", names.size());
            for (String name : names) {
                CoordinateValue value = store.get(name);
                output.append("\n").append(Component.translatable(
                        "commands.coordinate_variables.list.entry", "$" + name, value.display()));
            }
            source.sendSuccess(() -> output, false);
            return names.size();
        } catch (StorageException e) {
            return storageFailure(source, e);
        }
    }

    private static String validNameArgument(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = CommandArgumentCompat.getString(context, NAME_ARGUMENT);
        if (!CoordinateVariableName.isValid(name)) {
            throw CoordinateVariableExceptions.invalidName(name);
        }
        return name;
    }

    private static boolean isFinite(Vec3 position) {
        return Double.isFinite(position.x) && Double.isFinite(position.y) && Double.isFinite(position.z);
    }

    private static int storageFailure(CommandSourceStack source, StorageException exception) {
        source.sendFailure(Component.translatable(
                "commands.coordinate_variables.error.io",
                exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage()));
        return 0;
    }
}
