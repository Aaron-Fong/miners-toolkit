package com.example.minerstoolkit;

import com.mojang.brigadier.context.CommandContext;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.player.Player;

/**
 * 模组指令: {@code /mtk} 查看模组信息与当前位置。
 */
public final class ModCommands {
	private ModCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			dispatcher.register(Commands.literal("mtk")
					.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_MODERATOR))
					.executes(ModCommands::info)
					.then(Commands.literal("info").executes(ModCommands::info))
					.then(Commands.literal("pos").executes(ModCommands::position)));
		});
	}

	private static int info(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();

		source.sendSuccess(() -> Component.translatable("message.minerstoolkit.info_title")
				.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
		source.sendSuccess(() -> Component.translatable("message.minerstoolkit.info_mod",
				Component.literal("Miner's Toolkit").withStyle(ChatFormatting.YELLOW),
				Component.literal(ModItems.modVersion()).withStyle(ChatFormatting.GRAY)), false);
		source.sendSuccess(() -> Component.translatable("message.minerstoolkit.info_mc",
				Component.literal(ModItems.minecraftVersion()).withStyle(ChatFormatting.GRAY)), false);
		source.sendSuccess(() -> Component.translatable("message.minerstoolkit.info_api",
				Component.literal(ModItems.fabricApiVersion()).withStyle(ChatFormatting.GRAY)), false);

		return 1;
	}

	private static int position(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();

		if (source.getEntity() instanceof Player player) {
			source.sendSuccess(() -> Component.translatable("message.minerstoolkit.pos",
					Component.literal(String.format("%.1f / %.1f / %.1f",
							player.getX(), player.getY(), player.getZ())).withStyle(ChatFormatting.GREEN),
					Component.literal(player.getDirection().getName()).withStyle(ChatFormatting.AQUA)), false);
			return 1;
		}

		source.sendFailure(Component.translatable("message.minerstoolkit.pos_only_player"));
		return 0;
	}
}
