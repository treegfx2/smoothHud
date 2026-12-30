package dev.smoothhud.mixin;

import dev.smoothhud.ConfigManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Gui.class)
public abstract class InGameHudMixin {
	@Final
    @Shadow
    private Minecraft minecraft;

	@Unique
	private float currentX = 0;
	@Unique
	private long lastTickTime = -1;
	@Unique
	private boolean reset = true;
	@Unique
	private static Player lastPlayer = null;

	@Inject(
			method = "renderItemHotbar",
			at = @At("HEAD")
	)
	private void onRenderHotbar(CallbackInfo info) {
		Entity cameraEntity = this.minecraft.getCameraEntity();
		if (cameraEntity instanceof Player player) {
			// reset stale variables after player recreation
			if (player != lastPlayer) { reset = true; lastPlayer = player; }

			long now = System.currentTimeMillis();
			float targetX = Math.clamp(player.getInventory().getSelectedSlot(), 0, 8) * 20;

			if (reset) {
				lastTickTime = now;
				currentX = targetX;
				reset = false;
			}

			float deltaTime = Math.min((now - lastTickTime) / 1000f, 0.1f);
			lastTickTime = now;

			float deltaX = targetX - currentX;

			if (Math.abs(deltaX) < 0.1f) {
				currentX = targetX;
			} else {
				float t = Math.min(deltaTime * ConfigManager.getConfig().speed, 1f);
				currentX += deltaX * t;
			}
		}
	}

	@ModifyArgs(
			method = "renderItemHotbar",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Ljava/util/function/Function;Lnet/minecraft/resources/ResourceLocation;IIII)V",
					ordinal = 1
			)
	)
	private void mod(Args args) {
		int baseX = (this.minecraft.getWindow().getGuiScaledWidth() / 2) - 91 - 1;

		args.set(2, Math.round(baseX + currentX));
	}
}