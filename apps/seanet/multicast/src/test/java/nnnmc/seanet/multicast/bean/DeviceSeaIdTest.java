package nnnmc.seanet.multicast.bean;

import junit.framework.TestCase;
import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.net.DeviceId;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(EasyMockRunner.class)
public class DeviceSeaIdTest {
    @Test
    public void test_DeviceSeaId(){
        byte[] seaidByte = new byte[20];
        seaidByte[0]=0x01;
        seaidByte[1]=0x02;
        SeaId seaId = SeaId.valueOf(seaidByte);
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        DeviceSeaId deviceSeaId = DeviceSeaId.valueOf(deviceId,seaId);
        assertTrue(deviceSeaId.getDeviceId().equals(deviceId));
        assertTrue(deviceSeaId.getSeaId().equals(seaId));
    }
}