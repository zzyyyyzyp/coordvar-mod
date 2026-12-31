package com.example.coordinatevariables.command;

import com.example.coordinatevariables.CoordinateVariableStore;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.SuggestionProviders;

/**
 * Minecraft 26.4's serializable command tree requires server-backed custom
 * suggestions. This class is only loaded on 26.4+ (see
 * {@link CoordinateVariableCommands}); older versions use the plain Brigadier
 * fallback in that class.
 */
public final class NameSuggestions {
    private NameSuggestions() {
    }

    public static SuggestionProvider<CommandSourceStack> create() {
        return SuggestionProviders.serverOnly((server, context, builder) -> {
            try {
                String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
                for (String name : CoordinateVariableStore.get(server).names()) {
                    if (name.toLowerCase(Locale.ROOT).startsWith(remaining)) {
                        builder.suggest(name);
                    }
                }
            } catch (RuntimeException ignored) {
                // Suggestions must never make the command tree fail to open.
            }
            return builder.buildFuture();
        });
    }
}
