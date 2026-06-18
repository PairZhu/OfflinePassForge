package dev.offlinepass.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.offlinepass.OfflinePassMod;
import dev.offlinepass.session.ForcedOfflineNames;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = OfflinePassMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class OfflinePassCommands {
    private OfflinePassCommands() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("offlinepass")
                .requires(source -> source.hasPermission(3))
                .then(Commands.literal("forcedoffline")
                        .then(Commands.literal("add")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(context -> add(context.getSource(), StringArgumentType.getString(context, "name")))))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(context -> remove(context.getSource(), StringArgumentType.getString(context, "name")))))
                        .then(Commands.literal("list")
                                .executes(context -> list(context.getSource())))
                        .then(Commands.literal("reload")
                                .executes(context -> reload(context.getSource())))));
    }

    private static int add(CommandSourceStack source, String name) {
        boolean added = ForcedOfflineNames.add(name);
        Component message = added
                ? Component.translatable("command.offlinepass.forced_offline.added", name)
                : Component.translatable("command.offlinepass.forced_offline.already_added", name);
        source.sendSuccess(() -> message, true);
        return added ? 1 : 0;
    }

    private static int remove(CommandSourceStack source, String name) {
        boolean removed = ForcedOfflineNames.remove(name);
        Component message = removed
                ? Component.translatable("command.offlinepass.forced_offline.removed", name)
                : Component.translatable("command.offlinepass.forced_offline.not_found", name);
        source.sendSuccess(() -> message, true);
        return removed ? 1 : 0;
    }

    private static int list(CommandSourceStack source) {
        List<String> names = ForcedOfflineNames.list();
        Component message = names.isEmpty()
                ? Component.translatable("command.offlinepass.forced_offline.list.empty")
                : Component.translatable("command.offlinepass.forced_offline.list.entries", String.join(", ", names));
        source.sendSuccess(() -> message, false);
        return names.size();
    }

    private static int reload(CommandSourceStack source) {
        ForcedOfflineNames.load();
        source.sendSuccess(() -> Component.translatable("command.offlinepass.forced_offline.reloaded"), true);
        return 1;
    }
}
