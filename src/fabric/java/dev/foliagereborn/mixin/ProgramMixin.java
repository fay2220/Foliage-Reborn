package dev.foliagereborn.mixin;

import com.mojang.blaze3d.shaders.Program;
import dev.foliagereborn.WindShader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Program.class)
abstract class ProgramMixin {
    // The third String is the decoded source, after the two String parameters.
    @ModifyVariable(method = {"compileShaderInternal", "method_34416"}, at = @At("STORE"), ordinal = 2, remap = false)
    private static String foliageReborn$vertexSource(String source, Program.Type type, String name) {
        return type == Program.Type.VERTEX && name.equals("rendertype_cutout_mipped")
                ? WindShader.inject(source, false) : source;
    }
}
