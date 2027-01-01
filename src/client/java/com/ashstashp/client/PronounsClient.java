package com.ashstashp.client;

import com.ashstashp.Pronouns;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;

import java.io.IOException;
import java.util.Collection;

public class PronounsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {

		try {
			LocalPronouns.load();
		} catch (IOException e) {
			Pronouns.LOGGER.error(e.toString());
		}
		try {
			CachedSettings.load();
		} catch (IOException e) {
			Pronouns.LOGGER.error(e.toString());
		}

        /* This entrypoint is suitable for setting up client-specific logic, such as rendering. */
//		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> {
//			Collection<PlayerInfo> players = listener.getOnlinePlayers();
//		});

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			dispatcher.register(ClientCommands.literal("pronouns")
					.then(ClientCommands.literal("set")
							.then(ClientCommands.argument("user", StringArgumentType.word())
									.suggests(((context, builder) -> SuggestionContext.suggest(
											Minecraft.getInstance().getConnection().getOnlinePlayers().stream()
													.map(info -> info.getProfile().name())
													.toList(), builder)
									))
									.then(ClientCommands.argument("pronouns", StringArgumentType.greedyString())
											.executes(context -> {
													String user = StringArgumentType.getString(context, "user");
													String pronouns = StringArgumentType.getString(context, "pronouns").toLowerCase();
													PlayerInfo info = Minecraft.getInstance().getConnection().getPlayerInfo(user);
													if (info == null) {context.getSource().sendError(Component.literal("User Not Found: " + user)); return 0;}
													try {
														LocalPronouns.add(info.getProfile().id(), pronouns);
													} catch (IOException e) {
                                                        context.getSource().sendError(Component.literal(e.toString()));
														return 0;
                                                    }
													context.getSource().sendFeedback(Component.literal("Set ").withColor(0xFFFFFF).append(Component.literal(user).withColor(0xFF9900)).append(Component.literal(" pronouns to ").withColor(0xFFFFFF)).append(Component.literal(pronouns).withColor(0x0099FF)));
													return 1;
													}
											)
									)
							)
					).then(ClientCommands.literal("remove")
							.then(ClientCommands.argument("user", StringArgumentType.word())
									.suggests(((context, builder) -> SuggestionContext.suggest(
											Minecraft.getInstance().getConnection().getOnlinePlayers().stream()
													.map(info -> info.getProfile().name())
													.toList(), builder)
									))
									.executes(context -> {
										String user = StringArgumentType.getString(context, "user");
										PlayerInfo info = Minecraft.getInstance().getConnection().getPlayerInfo(user);
										if (info == null) {
											context.getSource().sendError(Component.literal("User Not Found: " + user));
											return 0;
										}
										try {
											LocalPronouns.remove(info.getProfile().id());
										} catch (IOException e) {
											context.getSource().sendError(Component.literal(e.toString()));
											return 0;
										}
										context.getSource().sendFeedback(Component.literal("Removed ").withColor(0xFFFFFF).append(Component.literal(user).withColor(0x0099FF)).append(Component.literal(" pronouns from local storage.").withColor(0xFFFFFF)));
										return 1;
									})
							)
					).then(ClientCommands.literal("refresh")
							.executes(context -> {
								PronounDataCache.clear(); // Also clears local cache
								try {
									Collection<PlayerInfo> players = context.getSource().getClient().getConnection().getOnlinePlayers();
									LocalPronouns.load();
									for (PlayerInfo player : players) {
										PronounDataCache.addPendingId(player.getProfile().id());
									}
									PronounDataCache.flush();

									return 1;
								} catch (NullPointerException | IOException e) {
									Pronouns.LOGGER.error(e.toString());
									return 0;
								}
							})
					).then(ClientCommands.literal("showMessages")
							.then(ClientCommands.argument("value", BoolArgumentType.bool())
									.executes(context -> {
										boolean value = BoolArgumentType.getBool(context, "value");
										try {
											CachedSettings.set("chat", value);
										} catch (IOException e) {
											Pronouns.LOGGER.error(e.toString());
											return 0;
										}
										if (value) context.getSource().sendFeedback(Component.literal("Chat will display user pronouns when joining."));
										else context.getSource().sendFeedback(Component.literal("Chat will no longer display user pronouns when joining."));
										return 1;
									})
							)
					).then(ClientCommands.literal("sendRequests")
							.then(ClientCommands.argument("value", BoolArgumentType.bool())
								.executes(context -> {
									boolean value = BoolArgumentType.getBool(context, "value");
									try {
										CachedSettings.set("requests", value);
									} catch (IOException e) {
										Pronouns.LOGGER.error(e.toString());
										return 0;
									}
									if (value) context.getSource().sendFeedback(Component.literal("Enabling PronounDB requests."));
									else context.getSource().sendFeedback(Component.literal("Disabling PronounDB requests."));
									return 1;
								})
							)
					)
			);
		});
	}
}