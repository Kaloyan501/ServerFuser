package com.kaloyandonev.serverfuser.helpers.transfer.sync;

import com.kaloyandonev.serverfuser.Constants;
import com.kaloyandonev.serverfuser.Interconnect.InterconnectClient;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.Messages.Packet;
import com.kaloyandonev.serverfuser.Messages.Time;
import com.kaloyandonev.serverfuser.Messages.Weather;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.IOException;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.DEDICATED_SERVER)
public final class TimeWeatherSync {
    private static final int TIME_EVERY = 100;
    private static final int WEATHER_EVERY = 600;

    private static int ticks;
    private static boolean haveLast, lastRaining, lastThundering;

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        if (!InterconnectClient.isAuthority() || !InterconnectClient.isConnected()) {
            haveLast = false;
            ticks = 0;
            return;
        }

        ServerLevel ow = e.getServer().overworld();
        ServerLevelData data = (ServerLevelData) ow.getLevelData();

        boolean weatherChanged = !haveLast
                || data.isRaining() != lastRaining
                || data.isThundering() != lastThundering;

        if (!haveLast || ticks % TIME_EVERY == 0)
            send(new Time(ow.getGameTime(), ow.getDayTime()));
        if (weatherChanged || ticks % WEATHER_EVERY == 0)
            send(new Weather(data.isRaining(), data.isThundering(),
                    data.getRainTime(), data.getThunderTime(), data.getClearWeatherTime()));

        lastRaining = data.isRaining();
        lastThundering = data.isThundering();
        haveLast = true;
        ticks++;
    }

    private static void send(Packet p) {
        try { InterconnectClient.send(Packets.encode(p)); }
        catch (IOException ex) { Constants.LOG.error("[sync] encode failed: {}", ex.toString()); }
    }
}
