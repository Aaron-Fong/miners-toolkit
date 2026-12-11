package com.example.minerstoolkit;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 矿工助手 (Miner's Toolkit) — 主入口。
 *
 * <p>服务端与客户端共用的初始化入口:注册物品、创造模式标签页以及指令。
 */
public class MinerToolkit implements ModInitializer {
	public static final String MOD_ID = "minerstoolkit";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModItems.register();
		ModCommands.register();
		LOGGER.info("[Miner's Toolkit] 已加载 (MC {} / Fabric API {})", ModItems.minecraftVersion(), ModItems.fabricApiVersion());
	}

	/** 把路径包装成本 mod 的命名空间标识符。 */
	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
