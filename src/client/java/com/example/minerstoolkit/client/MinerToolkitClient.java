package com.example.minerstoolkit.client;

import net.fabricmc.api.ClientModInitializer;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import com.example.minerstoolkit.MinerToolkit;

/**
 * 客户端入口:注册按键与 HUD 元素。
 */
public class MinerToolkitClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModKeyMappings.register();

		HudElementRegistry.attachElementAfter(
				VanillaHudElements.BOSS_BAR,
				MinerToolkit.id("coordinate_hud"),
				new CoordinateHud());

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (ModKeyMappings.TOGGLE_HUD.consumeClick()) {
				boolean shown = CoordinateHud.toggle();
				MinerToolkit.LOGGER.info("[Miner's Toolkit] 坐标面板已{}", shown ? "显示" : "隐藏");
			}
		});

		MinerToolkit.LOGGER.info("[Miner's Toolkit] 客户端已初始化 (F6 可切换坐标面板)");
	}
}
