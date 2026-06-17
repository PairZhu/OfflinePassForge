package dev.offlinepass.mixin;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import dev.offlinepass.config.OfflinePassConfig;
import dev.offlinepass.session.LoginKind;
import dev.offlinepass.session.LoginRegistry;
import dev.offlinepass.session.MojangProfileLookup;
import dev.offlinepass.session.OfflineNameAllowlist;
import dev.offlinepass.session.PremiumStatus;
import dev.offlinepass.session.PremiumStatusCache;
import dev.offlinepass.session.ProtectedNames;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.login.ClientboundLoginDisconnectPacket;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Mixin(ServerLoginPacketListenerImpl.class)
public abstract class AllowOfflineLoginMixin {
    private static final Logger OFFLINEPASS_LOGGER = LogUtils.getLogger();
    private String offlinepass$username;

    @Shadow
    @Final
    private MinecraftServer server;

    @Shadow
    @Final
    private Connection connection;

    @Shadow
    private GameProfile gameProfile;

    @Inject(method = "handleHello(Lnet/minecraft/network/protocol/login/ServerboundHelloPacket;)V", at = @At("HEAD"))
    private void offlinepass$captureUsername(ServerboundHelloPacket packet, CallbackInfo ci) {
        offlinepass$username = packet.name();
        OFFLINEPASS_LOGGER.info("OfflinePass saw hello from {}", offlinepass$username);
    }

    @Inject(
            method = "handleHello(Lnet/minecraft/network/protocol/login/ServerboundHelloPacket;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;usesAuthentication()Z"),
            cancellable = true
    )
    private void offlinepass$maybeAllowOfflineHello(ServerboundHelloPacket packet, CallbackInfo ci) {
        if (server == null || !server.usesAuthentication()) {
            return;
        }

        String username = packet.name();
        if (!OfflinePassConfig.shouldPass(offlinepass$username)) {
            OFFLINEPASS_LOGGER.info("OfflinePass denied hello fallback for {} because this offline username is not allowed", offlinepass$username);
            offlinepass$deny(Component.literal("OfflinePass: 该离线用户名未被允许登录。"), ci);
            return;
        }

        if (ProtectedNames.isProtected(username)) {
            OFFLINEPASS_LOGGER.info("OfflinePass lets protected name {} continue with online authentication", username);
            return;
        }

        if (OfflineNameAllowlist.contains(username)) {
            OFFLINEPASS_LOGGER.info("OfflinePass allows cached offline use of premium-looking name {}", username);
            if (offlinepass$acceptOffline(username)) {
                ci.cancel();
            }
            return;
        }

        PremiumStatus status = PremiumStatusCache.get(username);
        if (status == PremiumStatus.UNKNOWN) {
            try {
                status = MojangProfileLookup.lookup(username);
                if (status != PremiumStatus.UNKNOWN) {
                    PremiumStatusCache.set(username, status);
                }
            } catch (IOException e) {
                OFFLINEPASS_LOGGER.warn("OfflinePass could not query Mojang profile status for {}; continuing with online authentication", username, e);
                return;
            }
        }

        if (status == PremiumStatus.PREMIUM) {
            OFFLINEPASS_LOGGER.info("OfflinePass detected premium name {}; trying online authentication first", username);
            return;
        }

        ServerPlayer existing = server.getPlayerList().getPlayerByName(username);
        if (existing != null && LoginRegistry.get(existing.getUUID()) == LoginKind.ONLINE) {
            OFFLINEPASS_LOGGER.info("OfflinePass denied hello fallback for {} because an online session is already present", username);
            offlinepass$deny(Component.literal("OfflinePass: 同名正版账号当前在线，禁止离线账号登录。"), ci);
            return;
        }

        if (offlinepass$acceptOffline(username)) {
            ci.cancel();
        }
    }

    @Inject(method = "handleAcceptedLogin", at = @At("HEAD"))
    private void offlinepass$preferOnlineIdentity(CallbackInfo ci) {
        if (gameProfile == null || gameProfile.getId() == null) {
            return;
        }

        String username = gameProfile.getName();
        if (LoginRegistry.get(gameProfile.getId()) == LoginKind.OFFLINE) {
            return;
        }

        LoginRegistry.mark(username, gameProfile.getId(), LoginKind.ONLINE);
        PremiumStatusCache.set(username, PremiumStatus.PREMIUM);
        ProtectedNames.protect(username);

        ServerPlayer existing = server.getPlayerList().getPlayerByName(username);
        if (existing != null && LoginRegistry.get(existing.getUUID()) == LoginKind.OFFLINE) {
            existing.connection.disconnect(Component.literal("正版账号 " + username + " 已登录，同名离线会话已断开。"));
        }
    }

    @Inject(method = "disconnect", at = @At("HEAD"), cancellable = true)
    private void offlinepass$allowFailedSession(Component reason, CallbackInfo ci) {
        if (server == null || !server.usesAuthentication()) {
            return;
        }

        String reasonText = reason == null ? "" : reason.getString();
        OFFLINEPASS_LOGGER.info("OfflinePass saw login disconnect reason: {}", reasonText);

        String normalizedReason = reasonText.toLowerCase(java.util.Locale.ROOT);
        if (!normalizedReason.contains("verify") && !normalizedReason.contains("session") && !normalizedReason.contains("disconnect")) {
            return;
        }

        String username = gameProfile != null ? gameProfile.getName() : offlinepass$username;
        if (!OfflinePassConfig.shouldPass(username)) {
            OFFLINEPASS_LOGGER.info("OfflinePass ignored failed login for {}", username);
            offlinepass$deny(Component.literal("OfflinePass: 该离线用户名未被允许登录。"), ci);
            return;
        }

        if (ProtectedNames.isProtected(username)) {
            OFFLINEPASS_LOGGER.info("OfflinePass denied offline login for {} because this name has authenticated online before", username);
            offlinepass$deny(Component.literal("OfflinePass: 该用户名已经有正版账号登录记录，禁止同名离线账号登录。"), ci);
            return;
        }

        ServerPlayer existing = server.getPlayerList().getPlayerByName(username);
        if (existing != null && LoginRegistry.get(existing.getUUID()) == LoginKind.ONLINE) {
            OFFLINEPASS_LOGGER.info("OfflinePass denied offline login for {} because an online session is already present", username);
            offlinepass$deny(Component.literal("OfflinePass: 同名正版账号当前在线，禁止离线账号登录。"), ci);
            return;
        }

        if (offlinepass$acceptOffline(username)) {
            ci.cancel();
        }
    }

    private boolean offlinepass$acceptOffline(String username) {
        Object state = readField(this, "state", "f_10019_", "h");
        if (state == null) {
            OFFLINEPASS_LOGGER.warn("OfflinePass could not read login state for {}", username);
            return false;
        }

        Object negotiating = enumConstant(state.getClass(), "NEGOTIATING");
        if (negotiating == null) {
            OFFLINEPASS_LOGGER.warn("OfflinePass could not resolve NEGOTIATING login state for {}", username);
            return false;
        }

        UUID uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + username).getBytes(StandardCharsets.UTF_8));
        gameProfile = new GameProfile(uuid, username);
        if (!writeField(this, negotiating, "state", "f_10019_", "h")) {
            OFFLINEPASS_LOGGER.warn("OfflinePass could not update login state for {}", username);
            return false;
        }

        LoginRegistry.mark(username, uuid, LoginKind.OFFLINE);

        if (OfflinePassConfig.logAllowedPlayers()) {
            OFFLINEPASS_LOGGER.info("OfflinePass allowed {} ({}) through online-mode auth and entered Forge negotiation", username, uuid);
        }

        return true;
    }

    @Inject(method = "onDisconnect", at = @At("HEAD"))
    private void offlinepass$logDisconnect(Component reason, CallbackInfo ci) {
        OFFLINEPASS_LOGGER.info("OfflinePass saw final disconnect for {}: {}", gameProfile, reason == null ? "" : reason.getString());
        if (gameProfile != null && gameProfile.getId() == null && gameProfile.getName() != null
                && !ProtectedNames.isProtected(gameProfile.getName())
                && PremiumStatusCache.get(gameProfile.getName()) == PremiumStatus.PREMIUM) {
            OfflineNameAllowlist.add(gameProfile.getName());
            OFFLINEPASS_LOGGER.info("OfflinePass recorded {} for offline fallback on the next login attempt", gameProfile.getName());
        }
    }

    private void offlinepass$deny(Component reason, CallbackInfo ci) {
        connection.send(new ClientboundLoginDisconnectPacket(reason));
        connection.disconnect(reason);
        ci.cancel();
    }

    private static Object enumConstant(Class<?> enumType, String name) {
        try {
            return Enum.valueOf((Class) enumType.asSubclass(Enum.class), name);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static Object readField(Object target, String... names) {
        Field field = findField(target.getClass(), names);
        if (field == null) {
            return null;
        }

        try {
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static boolean writeField(Object target, Object value, String... names) {
        Field field = findField(target.getClass(), names);
        if (field == null) {
            return false;
        }

        try {
            field.setAccessible(true);
            field.set(target, value);
            return true;
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }

    private static Field findField(Class<?> type, String... names) {
        for (String name : names) {
            try {
                return type.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }
}
