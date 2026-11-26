package com.tyton.worlds_unknown.mixin;

import com.tyton.worlds_unknown.reseed.Reseed;
import net.minecraft.world.gen.GeneratorOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GeneratorOptions.class)
public class GeneratorOptionsMixin {
    @Inject(method = "getSeed", at = @At("HEAD"), cancellable = true)
    private void reseed$seed(CallbackInfoReturnable<Long> cir) {
        Long s = Reseed.seed;
        if (s != null) cir.setReturnValue(s);
    }
}
