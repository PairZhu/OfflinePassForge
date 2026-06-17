package dev.offlinepass.event;

import dev.offlinepass.OfflinePassMod;
import dev.offlinepass.session.LoginKind;
import dev.offlinepass.session.LoginRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OfflinePassMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlayerLoginEvents {
    private PlayerLoginEvents() {
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        LoginKind kind = LoginRegistry.get(player.getUUID());
        if (kind == null) {
            kind = LoginKind.ONLINE;
            LoginRegistry.mark(player.getGameProfile().getName(), player.getUUID(), kind);
        }

        Component message = kind == LoginKind.ONLINE
                ? Component.literal("OfflinePass: 你当前以正版身份登录。").withStyle(ChatFormatting.GREEN)
                : Component.literal("OfflinePass: 你当前以离线身份登录。").withStyle(ChatFormatting.YELLOW);
        player.sendSystemMessage(message);
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LoginRegistry.remove(player.getGameProfile().getName(), player.getUUID());
        }
    }
}
