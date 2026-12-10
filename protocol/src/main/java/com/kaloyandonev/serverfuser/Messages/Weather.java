package com.kaloyandonev.serverfuser.Messages;

import com.kaloyandonev.serverfuser.MessageTypes;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public record Weather(Boolean raining, Boolean thundering, int rainTime, int thunderTime, int clearWeatherTime) implements Packet{

    /**
     * Implementation of the Weather ServerFuser packet type meant to synchronize the weather across the shard array.
     * This packet follows the data structure of the level.dat weather data structure, or in newer versions the weather.dat file.
     * An up-to-date referene of this data structure can be found here: <a href="https://minecraft.wiki/w/Weather.dat">Minecraft Wiki [Weather]</a>
     * @param raining true if the world is currently experiencing rain, snow, or overcast weather.
     * @param thundering true if the rain/snow/overcast is a thunderstorm.
     * @param rainTime The number of ticks before [Boolean] raining is toggled.
     * @param thunderTime The number of ticks before [Boolean] thundering is toggled.
     * @param clearWeatherTime The number of ticks until "clear weather" has ended.
     */
    public Weather {

    }

    public byte id() {
        return MessageTypes.WEATHER;
    }

    public void write(DataOutputStream o) throws IOException {
        o.writeBoolean(raining);
        o.writeBoolean(thundering);
        o.writeInt(rainTime);
        o.writeInt(thunderTime);
        o.writeInt(clearWeatherTime);
    }

    public static Weather read(DataInputStream d) throws IOException {
        Boolean raining = d.readBoolean();
        Boolean thundering = d.readBoolean();
        int rainTime = d.readInt();
        int thunderTime = d.readInt();
        int clearWeatherTime = d.readInt();
        return new Weather(raining, thundering, rainTime, thunderTime, clearWeatherTime);
    }
}
