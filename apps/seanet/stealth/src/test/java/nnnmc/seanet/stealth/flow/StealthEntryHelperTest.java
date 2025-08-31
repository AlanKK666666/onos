package nnnmc.seanet.stealth.flow;


import nnnmc.seanet.stealth.config.StealthConfigObject;
import nnnmc.seanet.stealth.utils.ByteUtil;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.IndexTableId;


import static org.junit.Assert.*;


/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
@RunWith(EasyMockRunner.class)
public class StealthEntryHelperTest {


    @Mock(type = MockType.NICE)
    private ApplicationId appId;

    @Test
    public void test_getTable20FlowMeta(){
        byte[] meta = StealthEntryHelper.getTable20FlowMeta(10,10,10);
        assertEquals(10,meta[3]);
        assertEquals(10,meta[4]);
        byte[] next = new byte[2];
        System.arraycopy(meta,5,next,0,2);
        assertEquals(10, ByteUtil.hBytes2Short(next));
    }



    @Test
    public void test_getTable25FlowMeta(){

        byte[] meta = StealthEntryHelper.getTable25FlowMeta();
        assertEquals(6,meta.length);
        assertEquals(1,meta[1]);
        byte[] offset = new byte[2];
        System.arraycopy(meta,4,offset,0,2);
        assertEquals(2048, ByteUtil.hBytes2Short(offset));

    }
    @Test
    public void test_getTable30FlowMeta(){
        IpAddress ipAddress = IpAddress.valueOf("240e:39a:e20:1fb1:89d4:fa48:6228:52b3");
        byte[] meta = StealthEntryHelper.getTable30FlowMeta(ipAddress);
        byte[] ips = new byte[16];
        System.arraycopy(meta,0,ips,0,16);
        assertEquals(ipAddress,IpAddress.valueOf(IpAddress.Version.INET6,ips));
    }


    @Test
    public void test_getStealthTable20Entry(){
        ApplicationId appId = new DefaultApplicationId(1, "stealth");
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        StealthConfigObject stealthConfigObject = new StealthConfigObject(
                "59acc53a05802a08ff27bad92f830efc0aaca5ca",
        10, 10, 10
        );
        FlowRule flowRule = StealthEntryHelper.getStealthTable20Entry(
                appId,
                deviceId,
                stealthConfigObject
        );
        Integer tableId = ((IndexTableId)flowRule.table()).id();
        assertTrue(Integer.valueOf(20).equals(tableId));
    }

    @Test
    public void test_getStealthTable25Entry(){
        ApplicationId appId = new DefaultApplicationId(1, "stealth");
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        StealthConfigObject stealthConfigObject = new StealthConfigObject(
                "59acc53a05802a08ff27bad92f830efc0aaca5ca",
        10, 10, 10
        );
        FlowRule flowRule = StealthEntryHelper.getStealthTable25Entry(
                appId,
                deviceId,
                stealthConfigObject
        );
        Integer tableId = ((IndexTableId)flowRule.table()).id();
        assertTrue(Integer.valueOf(25).equals(tableId));
    }



    @Test
    public void test_getStealthTable30Entry(){
        ApplicationId appId = new DefaultApplicationId(1, "stealth");
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        StealthConfigObject stealthConfigObject = new StealthConfigObject(
                "59acc53a05802a08ff27bad92f830efc0aaca5ca",
                10, 10, 10
        );
        FlowRule flowRule = StealthEntryHelper.getStealthTable30Entry(
                appId,
                deviceId,
                IpAddress.valueOf("240e:39a:e20:1fb1:89d4:fa48:6228:52b3"),
                2049
        );
        Integer tableId = ((IndexTableId)flowRule.table()).id();
        assertTrue(Integer.valueOf(30).equals(tableId));
    }
}
