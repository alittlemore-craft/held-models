package io.github.alittlemorecraft.held_models.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.alittlemorecraft.held_models.RodLine;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(
    targets = "com.li64.tide.registries.entities.misc.fishing.TideFishingHookRenderer",
    remap = false)
public abstract class TideLineMixin {
  @ModifyReturnValue(method = "getPlayerHandPos", at = @At("RETURN"))
  private Vec3 held_models$attachLine(
      Vec3 original, Player player, float swing, float partialTick) {
    if (!RodLine.active()) return original;
    var renderer = (RodLine) Minecraft.getInstance().gameRenderer.itemInHandRenderer;
    var tip = renderer.held_models$lineStart(player, partialTick);
    return tip == null ? original : tip;
  }
}
