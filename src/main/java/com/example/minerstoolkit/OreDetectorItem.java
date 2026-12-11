package com.example.minerstoolkit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * 矿脉探测器 — 右键后扫描玩家周围已加载区块里的矿物,报告最近的矿物分布。
 *
 * <p>26.x 的 {@code getBlockState} 不再同步生成区块,未加载区块会按空气处理,
 * 于是"地表扫地下矿脉"会大量漏报。因此这里只扫描<b>已加载</b>的区块,
 * 并在结果里如实说明覆盖范围(已加载 / 已跳过多少个区块)。
 */
public class OreDetectorItem extends Item {
	/** 水平扫描半径(方块)。 */
	private static final int SCAN_RADIUS = 32;
	/** 垂直扫描高度(方块)。 */
	private static final int SCAN_HEIGHT = 24;
	/** 最多报告的矿物种类数量。 */
	private static final int MAX_REPORTED_ORES = 5;

	/** 会被探测器识别的矿物方块。 */
	private static final Map<Block, String> SCANNABLE_ORES = new LinkedHashMap<>();

	static {
		SCANNABLE_ORES.put(Blocks.COAL_ORE, "ore.minecraft.coal");
		SCANNABLE_ORES.put(Blocks.DEEPSLATE_COAL_ORE, "ore.minecraft.coal");
		SCANNABLE_ORES.put(Blocks.IRON_ORE, "ore.minecraft.iron");
		SCANNABLE_ORES.put(Blocks.DEEPSLATE_IRON_ORE, "ore.minecraft.iron");
		SCANNABLE_ORES.put(Blocks.COPPER_ORE, "ore.minecraft.copper");
		SCANNABLE_ORES.put(Blocks.DEEPSLATE_COPPER_ORE, "ore.minecraft.copper");
		SCANNABLE_ORES.put(Blocks.GOLD_ORE, "ore.minecraft.gold");
		SCANNABLE_ORES.put(Blocks.DEEPSLATE_GOLD_ORE, "ore.minecraft.gold");
		SCANNABLE_ORES.put(Blocks.REDSTONE_ORE, "ore.minecraft.redstone");
		SCANNABLE_ORES.put(Blocks.DEEPSLATE_REDSTONE_ORE, "ore.minecraft.redstone");
		SCANNABLE_ORES.put(Blocks.LAPIS_ORE, "ore.minecraft.lapis");
		SCANNABLE_ORES.put(Blocks.DEEPSLATE_LAPIS_ORE, "ore.minecraft.lapis");
		SCANNABLE_ORES.put(Blocks.DIAMOND_ORE, "ore.minecraft.diamond");
		SCANNABLE_ORES.put(Blocks.DEEPSLATE_DIAMOND_ORE, "ore.minecraft.diamond");
		SCANNABLE_ORES.put(Blocks.EMERALD_ORE, "ore.minecraft.emerald");
		SCANNABLE_ORES.put(Blocks.DEEPSLATE_EMERALD_ORE, "ore.minecraft.emerald");
		SCANNABLE_ORES.put(Blocks.NETHER_QUARTZ_ORE, "ore.minecraft.nether_quartz");
		SCANNABLE_ORES.put(Blocks.ANCIENT_DEBRIS, "ore.minecraft.ancient_debris");
	}

	public OreDetectorItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		ScanResult result = scan(level, player.blockPosition(), player.getX(), player.getZ());
		player.sendSystemMessage(Component.translatable("message.minerstoolkit.scan_start"));

		if (result.hits().isEmpty()) {
			player.sendSystemMessage(Component.translatable("message.minerstoolkit.scan_empty")
					.withStyle(ChatFormatting.YELLOW));
		} else {
			int reported = 0;

			for (Map.Entry<String, List<OreHit>> entry : groupByOre(result.hits()).entrySet()) {
				if (reported >= MAX_REPORTED_ORES) {
					break;
				}

				reported++;
				List<OreHit> group = entry.getValue();
				OreHit nearest = group.get(0);
				int vertical = nearest.pos().getY() - (int) Math.floor(player.getY());

				player.sendOverlayMessage(Component.translatable("message.minerstoolkit.scan_found",
						Component.translatable(entry.getKey()),
						group.size(),
						nearest.horizontalDistance(),
						Component.translatable(directionKey(nearest.direction())),
						vertical));
			}
		}

		player.sendSystemMessage(Component.translatable("message.minerstoolkit.scan_coverage",
				result.loadedChunks().size(),
				result.skippedChunks().size())
				.withStyle(ChatFormatting.GRAY));

		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
			Consumer<Component> tooltip, TooltipFlag flag) {
		tooltip.accept(Component.translatable("item.minerstoolkit.ore_detector.tip1")
				.withStyle(ChatFormatting.GRAY));
		tooltip.accept(Component.translatable("item.minerstoolkit.ore_detector.tip2")
				.withStyle(ChatFormatting.DARK_GRAY));
		tooltip.accept(Component.translatable("item.minerstoolkit.ore_detector.tip3")
				.withStyle(ChatFormatting.DARK_GRAY));
	}

	/**
	 * 在玩家周围的立方体范围内扫描矿物方块。
	 *
	 * <p>按列(固定 X/Z)判断区块是否已加载:同一个区块的整根垂直柱只查一次,
	 * 避免每读一个方块都走一次区块查询。
	 */
	private static ScanResult scan(Level level, BlockPos origin, double playerX, double playerZ) {
		List<OreHit> hits = new ArrayList<>();
		Set<Long> loadedChunks = new HashSet<>();
		Set<Long> skippedChunks = new HashSet<>();

		int minY = Math.max(level.getMinY(), origin.getY() - SCAN_HEIGHT);
		int maxY = Math.min(level.getMaxY() - 1, origin.getY() + SCAN_HEIGHT);

		// isLoaded 会连同 Y 是否在世界高度内一起判断,所以这里要传一个一定合法的 Y,
		// 否则玩家正好站在世界顶端/底端时会把"越界"误当成"区块没加载"。
		int boundsY = Math.max(level.getMinY(), Math.min(level.getMaxY() - 1, origin.getY()));

		for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
			for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
				int x = origin.getX() + dx;
				int z = origin.getZ() + dz;
				long chunkKey = chunkKey(x, z);

				// 只扫已加载的区块:未加载区域按空气处理会漏报地下矿脉。
				if (!level.isLoaded(new BlockPos(x, boundsY, z))) {
					skippedChunks.add(chunkKey);
					continue;
				}

				loadedChunks.add(chunkKey);

				for (int y = minY; y <= maxY; y++) {
					BlockPos pos = new BlockPos(x, y, z);
					String oreKey = SCANNABLE_ORES.get(level.getBlockState(pos).getBlock());

					if (oreKey == null) {
						continue;
					}

					hits.add(new OreHit(pos, oreKey, playerX, playerZ));
				}
			}
		}

		hits.sort(Comparator.comparingDouble(OreHit::horizontalDistance));
		return new ScanResult(hits, loadedChunks, skippedChunks);
	}

	/** 把区块坐标压成一个 long,用来去重统计。 */
	private static long chunkKey(int blockX, int blockZ) {
		return ((long) (blockX >> 4) << 32) | (blockZ >> 4 & 0xFFFFFFFFL);
	}

	/** 把扫描结果按矿物种类分组,保持「先遇到的矿物排在前面」的顺序。 */
	private static Map<String, List<OreHit>> groupByOre(List<OreHit> hits) {
		Map<String, List<OreHit>> grouped = new LinkedHashMap<>();

		for (OreHit hit : hits) {
			grouped.computeIfAbsent(hit.oreKey(), key -> new ArrayList<>()).add(hit);
		}

		return grouped;
	}

	/** 根据水平偏移量判断大致朝向(南/北/东/西)。 */
	private static Direction horizontalDirection(double dx, double dz) {
		if (Math.abs(dx) > Math.abs(dz)) {
			return dx > 0 ? Direction.EAST : Direction.WEST;
		}

		return dz > 0 ? Direction.SOUTH : Direction.NORTH;
	}

	private static String directionKey(Direction direction) {
		return switch (direction) {
			case NORTH -> "direction.minecraft.north";
			case SOUTH -> "direction.minecraft.south";
			case WEST -> "direction.minecraft.west";
			case EAST -> "direction.minecraft.east";
			default -> "direction.minecraft.up";
		};
	}

	/** 一次扫描的完整结果:命中的矿物 + 覆盖到的区块 + 被跳过的区块。 */
	private record ScanResult(List<OreHit> hits, Set<Long> loadedChunks, Set<Long> skippedChunks) {
	}

	/** 一次矿物命中记录。 */
	private record OreHit(BlockPos pos, String oreKey, double playerX, double playerZ) {
		double horizontalDistance() {
			double dx = pos.getX() + 0.5 - playerX;
			double dz = pos.getZ() + 0.5 - playerZ;
			return Math.sqrt(dx * dx + dz * dz);
		}

		Direction direction() {
			double dx = pos.getX() + 0.5 - playerX;
			double dz = pos.getZ() + 0.5 - playerZ;
			return horizontalDirection(dx, dz);
		}
	}
}
