package dev.threesixty;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ThreeSixtyMod implements ClientModInitializer {
	public static final String MOD_ID = "threesixty";
	public static final Logger LOGGER = LoggerFactory.getLogger("360 Degrees");

	private static KeyBinding menuKey;

	@Override
	public void onInitializeClient() {
		ThreeSixtyConfig.load();

		// Клавиша "L" — открыть меню
		menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.threesixty.menu",
				InputUtil.Type.KEYSYM,
				GLFW.GLFW_KEY_L,
				"category.threesixty"
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.wasPressed()) {
				if (client.currentScreen == null) {
					client.setScreen(new ThreeSixtyScreen());
				}
			}
		});

		// Удар по сущности (мечом или рукой — неважно, чем бьём)
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (world.isClient && player == mc.player) {
				SpinController.onHit(entity);
			}
			return ActionResult.PASS;
		});

		// Каждый кадр — плавное вращение и наводка
		WorldRenderEvents.START.register(ctx -> SpinController.frame(MinecraftClient.getInstance()));
	}
}
