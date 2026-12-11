package com.example.minerstoolkit.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Font;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;

/**
 * 屏幕顶部居中的坐标信息面板:坐标、朝向、生物群系、注视方块、时间与 FPS。
 *
 * <p>坐标取 {@code Entity.getX()} 这类无参取值,与原版 F3 调试面板完全一致 ——
 * 26.x 里 {@code Entity.getX(double)} 并不是插值坐标(它是 {@code position.x + 包围盒宽 * p}),
 * 用它反而会与 F3 显示出两套不一致的数字。
 */
public class CoordinateHud implements HudElement {
	/** 面板是否显示。 */
	private static boolean visible = true;

	private static final int MARGIN = 4;
	private static final int LINE_HEIGHT = 10;
	private static final int TEXT_COLOR = 0xFFFFFFFF;

	/** 区块尚未加载时群系显示的占位文本。 */
	private static final String BIOME_UNKNOWN = "未知";

	/** 切换面板显示状态,返回切换后的状态。 */
	public static boolean toggle() {
		visible = !visible;
		return visible;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		if (!visible) {
			return;
		}

		Minecraft mc = Minecraft.getInstance();

		if (mc.player == null || mc.level == null || mc.font == null) {
			return;
		}

		Font font = mc.font;

		Component[] lines = {
				Component.literal(String.format("X %.1f   Y %.1f   Z %.1f",
						mc.player.getX(), mc.player.getY(), mc.player.getZ()))
						.withStyle(style -> style.withColor(0xFF7CE0FF)),
				Component.literal("朝向: " + directionName(mc.player.getDirection())
						+ "   生物群系: " + biomeName(mc))
						.withStyle(style -> style.withColor(0xFFB0B0B0)),
				Component.literal("注视: " + lookedBlockName(mc)
						+ "   时间: " + timeOfDay(mc))
						.withStyle(style -> style.withColor(0xFFB0B0B0)),
				Component.literal("FPS " + mc.getFps())
						.withStyle(style -> style.withColor(0xFF80C080))
		};

		// 顶部居中:用最长的一行算宽度,再整体水平居中(避免与左上角的 F3 调试面板重叠)。
		int widest = 0;

		for (Component line : lines) {
			widest = Math.max(widest, font.width(line));
		}

		int x = Math.max(MARGIN, (graphics.guiWidth() - widest) / 2);
		int y = MARGIN;

		for (int i = 0; i < lines.length; i++) {
			graphics.text(font, lines[i], x, y + i * LINE_HEIGHT, TEXT_COLOR);
		}
	}

	/** 玩家当前朝向的中文名。 */
	private static String directionName(Direction direction) {
		return switch (direction) {
			case NORTH -> "北";
			case SOUTH -> "南";
			case WEST -> "西";
			case EAST -> "东";
			case UP -> "上";
			case DOWN -> "下";
		};
	}

	/**
	 * 玩家所在生物群系的可翻译名称。
	 *
	 * <p>26.x 的客户端只有在区块已加载、并且收到服务端下发的群系数据时才有真实群系;
	 * 区块没加载时 {@code getBiome} 会退回到 {@code getUncachedNoiseBiome},而后者在客户端
	 * 是硬编码返回 {@code Biomes.PLAINS} —— 那会把"平原"当成真实群系显示出来。
	 * 所以这里先判断区块是否加载,没加载就显示"未知",绝不显示错误的群系名。
	 */
	private static String biomeName(Minecraft mc) {
		BlockPos pos = mc.player.blockPosition();

		if (!mc.level.isLoaded(pos)) {
			return BIOME_UNKNOWN;
		}

		Holder<Biome> biome = mc.level.getBiome(pos);

		if (biome.unwrapKey().isEmpty()) {
			return BIOME_UNKNOWN;
		}

		var key = biome.unwrapKey().get().identifier();
		return Component.translatable("biome." + key.getNamespace() + "." + key.getPath()).getString();
	}

	/** 玩家准星所指方块的名字。 */
	private static String lookedBlockName(Minecraft mc) {
		HitResult hit = mc.hitResult;

		if (hit instanceof BlockHitResult blockHit && mc.level != null) {
			BlockState state = mc.level.getBlockState(blockHit.getBlockPos());
			return state.getBlock().getName().getString();
		}

		return "-";
	}

	/** 把世界时钟换算成 HH:MM。 */
	private static String timeOfDay(Minecraft mc) {
		long ticks = mc.level.getDefaultClockTime() % 24000L;

		if (ticks < 0) {
			ticks += 24000L;
		}

		int hours = (int) (ticks / 1000L);
		int minutes = (int) ((ticks % 1000L) * 60L / 1000L);
		return String.format("%02d:%02d", hours, minutes);
	}
}
