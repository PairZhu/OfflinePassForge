package dev.offlinepass;

import dev.offlinepass.config.OfflinePassConfig;
import dev.offlinepass.session.OfflineNameAllowlist;
import dev.offlinepass.session.PremiumStatusCache;
import dev.offlinepass.session.ProtectedNames;
import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(OfflinePassMod.MOD_ID)
public final class OfflinePassMod {
    public static final String MOD_ID = "offlinepass";
    private static final Logger LOGGER = LogUtils.getLogger();

    public OfflinePassMod() {
        OfflinePassConfig.load();
        OfflineNameAllowlist.load();
        ProtectedNames.load();
        PremiumStatusCache.load();
        LOGGER.info("OfflinePass loaded");
    }
}
