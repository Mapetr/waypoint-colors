package moe.mapetr.waypointcolors;

import com.mojang.brigadier.arguments.StringArgumentType;
import moe.mapetr.waypointcolors.config.SimpleConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

public class Waypointcolors implements ModInitializer {
    private String provider(String filename) {
        return "#WaypointColors config\n";
    }

    SimpleConfig CONFIG = SimpleConfig.of("config").provider(this::provider).request();

    @Override
    public void onInitialize() {
        ServerEntityEvents.ENTITY_LOAD.register(((entity, serverWorld) -> {
            if (entity instanceof PlayerEntity playerEntity) {
                playerEntity.getWaypointConfig().color = java.util.Optional.of(CONFIG.getOrDefault(playerEntity.getUuidAsString(), playerEntity.getWaypointConfig().color.orElse(0x000000)));
            }
        }));

        CommandRegistrationCallback.EVENT.register(((commandDispatcher, commandRegistryAccess, registrationEnvironment) -> {
            commandDispatcher.register(CommandManager.literal("waypointcolor")
                    .requires(serverCommandSource -> serverCommandSource.hasPermissionLevel(2))
                    .then(CommandManager.argument("name", EntityArgumentType.player())
                            .then(CommandManager.argument("color", StringArgumentType.string())
                                    .executes(commandContext -> {
                                        var source = commandContext.getSource();
                                        try {
                                            ServerPlayerEntity player = EntityArgumentType.getPlayer(commandContext, "name");

                                            if (player == null) {
                                                source.sendError(Text.literal("No such player"));
                                                return 0;
                                            }

                                            String hexColor = StringArgumentType.getString(commandContext, "color");
                                            if (!hexColor.matches("^[A-Fa-f0-9]{6}$")) {
                                                source.sendError(Text.literal("Invalid hex color! Use format RRGGBB."));
                                                return 0;
                                            }
                                            int colorInt = Integer.parseInt(hexColor, 16);

                                            player.getWaypointConfig().color = java.util.Optional.of(colorInt);
                                            CONFIG.set(player.getUuidAsString(), colorInt);

                                            MutableText colorMessage = Text.literal(hexColor.toUpperCase())
                                                    .setStyle(Style.EMPTY.withColor(colorInt));
                                            MutableText message = Text.literal("Changed ")
                                                    .append(source.getName())
                                                    .append(" color to ")
                                                    .append(colorMessage);

                                            source.sendMessage(message);
                                        } catch (Exception e) {
                                            source.sendError(Text.literal(e.toString()));
                                        }
                                        return 1;
                                    }))
                            .executes(commandContext -> {
                                commandContext.getSource().sendError(Text.literal("Missing hex color"));
                                return 0;
                            }))
                    .executes(commandContext -> {
                        commandContext.getSource().sendError(Text.literal("Missing player name"));
                        return 0;
                    }));
        }));
    }
}
