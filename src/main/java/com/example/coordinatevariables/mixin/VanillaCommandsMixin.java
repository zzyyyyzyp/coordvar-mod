package com.example.coordinatevariables.mixin;

import com.example.coordinatevariables.command.CoordinateVariableCommands;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.HelpCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the mod's command tree whenever Minecraft builds its vanilla command
 * dispatcher.
 *
 * <p>Minecraft 26.1-26.3 register their commands directly from the
 * {@code Commands} constructor, while 26.4 moved that logic into
 * {@code Commands.registerVanillaCommands}. {@code HelpCommand.register} is
 * called by both code paths and has the same signature across all 26.x
 * releases, which makes it a stable registration hook for the whole range.</p>
 */
@Mixin(HelpCommand.class)
public abstract class VanillaCommandsMixin {
    @Inject(
            method = "register(Lcom/mojang/brigadier/CommandDispatcher;)V",
            at = @At("TAIL")
    )
    private static void coordinate_variables$registerCommands(
            CommandDispatcher<CommandSourceStack> dispatcher,
            CallbackInfo callback
    ) {
        CoordinateVariableCommands.register(dispatcher);
    }
}
