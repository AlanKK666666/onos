package nnnmc.seanet.multicast.listener;

import nnnmc.seanet.multicast.OsgiPropertyConstants;
import nnnmc.seanet.multicast.bean.AppConfig;
import org.junit.Test;
import org.onosproject.net.DeviceId;
import org.redisson.api.map.event.EntryEvent;

import java.util.Optional;

import static org.junit.Assert.*;

public class ConfigCreateListenerTest {

    ConfigCreateListener configCreateListener = new ConfigCreateListener();

    @Test
    public void onCreated() {
        String deviceStr = "pof:0000000000000999";
        Optional<String> sourcePeConfig = AppConfig.getSourcePeConfig();
        configCreateListener.onCreated(new EntryEvent<>() {
            @Override
            public String getKey() {
                return OsgiPropertyConstants.sourcePE;
            }

            @Override
            public String getValue() {
                return deviceStr;
            }
        });

        assertTrue(AppConfig.isSourcePe(DeviceId.deviceId(deviceStr)));
        assertEquals(AppConfig.getSourcePeConfig().orElse(""), deviceStr);

        configCreateListener.onCreated(new EntryEvent<>() {
            @Override
            public String getKey() {
                return OsgiPropertyConstants.sourcePE;
            }

            @Override
            public String getValue() {
                return sourcePeConfig.orElse("");
            }
        });
    }
}