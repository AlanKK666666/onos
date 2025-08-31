package nnnmc.seanet.multicast.bean;

import junit.framework.TestCase;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastState;
import org.checkerframework.checker.units.qual.C;
import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Collection;

import static org.junit.Assert.*;

@RunWith(EasyMockRunner.class)
public class MulticastSeaIdInfoTest{
    @Test
    public void test_MulticastSeaIdInfo(){
        byte[] seaidByte = new byte[20];
        seaidByte[0]=0x01;
        seaidByte[1]=0x02;
        SeaId seaId = SeaId.valueOf(seaidByte);
        seaidByte[0]=0x02;
        SeaId seaId2 = SeaId.valueOf(seaidByte);
        DeviceId deviceId1 = DeviceId.deviceId("pof:0000000000000001");
        DeviceId deviceId2 = DeviceId.deviceId("pof:0000000000000002");
        MulticastSeaIdInfo multicastSeaIdInfo = new MulticastSeaIdInfo(deviceId1,seaId);
        assertTrue(multicastSeaIdInfo.getDeviceId().equals(deviceId1));
        multicastSeaIdInfo.setDeviceId(deviceId2);
        assertTrue(multicastSeaIdInfo.getDeviceId().equals(deviceId2));
        multicastSeaIdInfo.setSeaId(seaId2);
        assertTrue(multicastSeaIdInfo.getSeaId().equals(seaId2));

        assertTrue(multicastSeaIdInfo.getPrimary().equals(MulticastConstant.StreamType.PRIMARY));

        MulticastNode multicastNodePort = MulticastNode.getMulticastNode(PortNumber.portNumber(AppConfig.getCltManagerPort()),null);
        MulticastDownStream multicastDownStream = MulticastDownStream.valueOf(multicastNodePort, MulticastState.DownStreamState.SEND_GRAFT_OK);
        multicastSeaIdInfo.addDownStream(multicastNodePort);
        assertTrue(multicastSeaIdInfo.containsDownStream(MulticastState.DownStreamState.IDLE));
        multicastSeaIdInfo.removeDownStream(multicastNodePort);
        multicastSeaIdInfo.addDownStream(multicastNodePort, MulticastState.DownStreamState.SEND_GRAFT_OK);
        assertTrue(multicastSeaIdInfo.containsDownStream(multicastNodePort));

        MulticastSeaIdInfo multicastSeaIdInfo2 = new MulticastSeaIdInfo(deviceId2,seaId2);
        assertTrue(multicastSeaIdInfo.equals(multicastSeaIdInfo2));

        assertNotEquals(multicastSeaIdInfo.hashCode(),0);

        multicastSeaIdInfo.setIsp(Device.ISPType.CHINA_MOBILE);
        assertTrue(multicastSeaIdInfo.getIsp().equals(Device.ISPType.CHINA_MOBILE));

        Collection<MulticastDownStream> downStreams = new ArrayList<>();
        downStreams.add(multicastDownStream);
        multicastSeaIdInfo2.addDownStream(downStreams);
        assertTrue(multicastSeaIdInfo.containsDownStream(multicastNodePort));

        //test SeaId()
        try {
            Class<?> testClass = Class.forName("nnnmc.seanet.multicast.bean.MulticastSeaIdInfo");

            Constructor<?> constructor = testClass.getDeclaredConstructor();

            constructor.setAccessible(true);

            MulticastSeaIdInfo multicastSeaIdInfo3 = (MulticastSeaIdInfo) constructor.newInstance();

            assertNull(multicastSeaIdInfo3.getSeaId());

        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | NoSuchMethodException | InvocationTargetException e) {
            e.printStackTrace();
        }
    }
    @Test
    public void test_SeaId(){
        //test SeaId()
        try {
            Class<?> seaidClass = Class.forName("nnnmc.seanet.multicast.bean.SeaId");

            Constructor<?> constructor = seaidClass.getDeclaredConstructor();

            constructor.setAccessible(true);

            SeaId seaId3 = (SeaId) constructor.newInstance();

            assertNull(seaId3.getSeaIdStr());

        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | NoSuchMethodException | InvocationTargetException e) {
            e.printStackTrace();
        }
    }
}