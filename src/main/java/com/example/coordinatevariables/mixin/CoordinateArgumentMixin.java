package com.example.coordinatevariables.mixin;

import com.example.coordinatevariables.CoordinateVariableParser;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.ColumnPosArgument;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.coordinates.RotationArgument;
import net.minecraft.commands.arguments.coordinates.Vec2Argument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Teaches every vanilla coordinate argument type to accept a coordinate
 * variable. All five classes have the same {@code parse(StringReader)} method,
 * so one multi-target mixin is enough to cover positions, block positions,
 * column positions, 2D vectors, and rotations.
 */
@Mixin({
        Vec3Argument.class,
        BlockPosArgument.class,
        Vec2Argument.class,
        ColumnPosArgument.class,
        RotationArgument.class
})
public abstract class CoordinateArgumentMixin {
    @Inject(
            method = "parse(Lcom/mojang/brigadier/StringReader;)Lnet/minecraft/commands/arguments/coordinates/Coordinates;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void coordinate_variables$parseVariable(
            StringReader reader,
            CallbackInfoReturnable<Coordinates> callback
    ) throws CommandSyntaxException {
        Coordinates variable = CoordinateVariableParser.tryParse(reader);
        if (variable != null) {
            callback.setReturnValue(variable);
        }
    }
}
