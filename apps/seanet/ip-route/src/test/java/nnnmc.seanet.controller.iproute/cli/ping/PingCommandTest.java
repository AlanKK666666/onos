package nnnmc.seanet.controller.iproute.cli.ping;

import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.service.PingService;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author puhaiyang
 * @since 2024/8/5 10:16
 */
@RunWith(EasyMockRunner.class)
public class PingCommandTest extends IpRouteBaseTest {
    private Logger logger;

    private PingCommand pingCommand;

    @Mock(type = MockType.NICE)
    protected PingService pingService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(PingCommandTest.class);
        pingCommand = new PingCommand();
        pingCommand.pingService = pingService;
    }

    @Test
    public void doExecuteTest() {
        pingCommand.uri = "pof:000000000000000a";
        pingCommand.ipString = "2003::2";
        pingCommand.doExecute();
    }

}
