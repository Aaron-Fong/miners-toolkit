package com.example.minerstoolkit.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

import net.minecraft.client.KeyMapping;

import com.example.minerstoolkit.MinerToolkit;

/**
 * 模组按键绑定。
 */
public final class ModKeyMappings {
	/** 切换坐标面板的开关。 */
	public static final KeyMapping TOGGLE_HUD = new KeyMapping(
			"key.minerstoolkit.toggle_hud",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_F6,
			KeyMapping.Category.MISC);

	private ModKeyMappings() {
	}

	public static void register() {
		KeyMappingHelper.registerKeyMapping(TOGGLE_HUD);
		MinerToolkit.LOGGER.debug("[Miner's Toolkit] 按键已注册: {}", TOGGLE_HUD.getName());
	}
}
