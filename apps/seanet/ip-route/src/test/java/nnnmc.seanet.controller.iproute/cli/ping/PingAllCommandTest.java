package nnnmc.seanet.controller.iproute.cli.ping;

import com.google.common.collect.Maps;
import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.cli.rib.RibAddCommand;
import nnnmc.seanet.controller.iproute.service.PingService;
import nnnmc.seanet.controller.iproute.service.RibService;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;

/**
 * @author puhaiyang
 * @since 2024/8/5 10:16
 */
@RunWith(EasyMockRunner.class)
public class PingAllCommandTest extends IpRouteBaseTest {
    private Logger logger;

    private PingAllCommand pingAllCommand;

    @Mock(type = MockType.NICE)
    protected PingService pingService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(PingAllCommandTest.class);
        pingAllCommand = new PingAllCommand();
        pingAllCommand.pingService = pingService;
    }

    @Test
    public void doExecuteTest() {
        pingAllCommand.doExecute();
    }
}
