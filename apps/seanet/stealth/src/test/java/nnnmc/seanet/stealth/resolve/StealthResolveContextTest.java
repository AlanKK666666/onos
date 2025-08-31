package nnnmc.seanet.stealth.resolve;

import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.task.ScheduleTask;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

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
public class StealthResolveContextTest {


    @Mock(type = MockType.NICE)
    ScheduleTask scheduleTask;


    String seaId = "1234567890";
    DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
    StealthResolveContext context = new StealthResolveContext((byte) 0,seaId);

    @Test
    public void test_getReqId(){


        assertEquals(context.getSeaId(), seaId);

        Set<IpAddress> ips = new HashSet<>();
        ips.add(IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236"));
        context.setIps(ips);

        assertEquals(context.getIps(), ips);

        assertTrue(context.timeOut()>0);

        assertTrue(context.getReqId() != 0);

        assertEquals(0, context.getQueryType());

    }


    @Test
    public void test_getDeviceId() {
        context = new StealthResolveContext((byte) 100, seaId, deviceId);
        assertEquals(100, context.getQueryType());
        assertEquals(deviceId, context.getDeviceId());
    }


    @Test
    public void test_getNa() {
        IpAddress na = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");
        context = new StealthResolveContext((byte) 100,seaId, na,deviceId);
        assertEquals(na, context.getNa());
        assertTrue(context.getStartTime()>0);

        context.setScheduleTask(scheduleTask);
        assertEquals(scheduleTask, context.getScheduleTask());
    }



    }
