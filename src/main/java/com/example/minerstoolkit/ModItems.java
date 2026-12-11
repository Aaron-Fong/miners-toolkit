package com.example.minerstoolkit;

import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 本 mod 的物品与创造模式标签页注册。
 */
public final class ModItems {
	/** 矿脉探测器:右键扫描玩家周围半径内的矿物。 */
	public static final OreDetectorItem ORE_DETECTOR = new OreDetectorItem(new Item.Properties()
			// 26.x 起物品是数据驱动的,必须在 Properties 上声明注册 id,
			// 否则 Item 构造器会直接抛出异常。
			.setId(ResourceKey.create(Registries.ITEM, MinerToolkit.id("ore_detector")))
			.stacksTo(1));

	/** 专属于本 mod 的创造模式标签页。 */
	public static final CreativeModeTab TAB = CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
			.title(Component.translatable("itemGroup.minerstoolkit"))
			.icon(() -> new ItemStack(ORE_DETECTOR))
			.displayItems((parameters, output) -> output.accept(ORE_DETECTOR))
			.build();

	private ModItems() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.ITEM, MinerToolkit.id("ore_detector"), ORE_DETECTOR);
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MinerToolkit.id("main"), TAB);
	}

	public static String minecraftVersion() {
		return FabricLoader.getInstance().getModContainer("minecraft")
				.map(container -> container.getMetadata().getVersion().getFriendlyString())
				.orElse("unknown");
	}

	/** 本 mod 自身的版本号(从 fabric.mod.json 读取,避免硬编码后过期)。 */
	public static String modVersion() {
		return FabricLoader.getInstance().getModContainer(MinerToolkit.MOD_ID)
				.map(container -> container.getMetadata().getVersion().getFriendlyString())
				.orElse("unknown");
	}

	public static String fabricApiVersion() {
		return FabricLoader.getInstance().getModContainer("fabric-api")
				.map(container -> container.getMetadata().getVersion().getFriendlyString())
				.orElse("unknown");
	}
}
