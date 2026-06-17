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
                ? Component.literal("OfflinePass: 已强制 " + name + " 使用离线身份。")
                : Component.literal("OfflinePass: " + name + " 已经在强制离线名单中。");
        source.sendSuccess(() -> message, true);
        return added ? 1 : 0;
    }

    private static int remove(CommandSourceStack source, String name) {
        boolean removed = ForcedOfflineNames.remove(name);
        Component message = removed
                ? Component.literal("OfflinePass: 已取消 " + name + " 的强制离线身份。")
                : Component.literal("OfflinePass: " + name + " 不在强制离线名单中。");
        source.sendSuccess(() -> message, true);
        return removed ? 1 : 0;
    }

    private static int list(CommandSourceStack source) {
        List<String> names = ForcedOfflineNames.list();
        String text = names.isEmpty() ? "OfflinePass: 强制离线名单为空。" : "OfflinePass: 强制离线名单: " + String.join(", ", names);
        source.sendSuccess(() -> Component.literal(text), false);
        return names.size();
    }

    private static int reload(CommandSourceStack source) {
        ForcedOfflineNames.load();
        source.sendSuccess(() -> Component.literal("OfflinePass: 已重新加载强制离线名单。"), true);
        return 1;
    }
}
