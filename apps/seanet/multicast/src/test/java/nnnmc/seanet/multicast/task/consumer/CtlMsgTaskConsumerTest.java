package nnnmc.seanet.multicast.task.consumer;

import junit.framework.TestCase;
import org.onosproject.net.DeviceId;

import java.util.HashSet;
import java.util.Set;

public class CtlMsgTaskConsumerTest extends TestCase {

    public void testAddSelectedDevice() {
        ReselectNodeConsumer resendConsumer = new JoinDirectConsumer();
        Set<DeviceId> deviceIds = new HashSet<>();
        resendConsumer.addSelectedDevice(deviceIds);
    }
}