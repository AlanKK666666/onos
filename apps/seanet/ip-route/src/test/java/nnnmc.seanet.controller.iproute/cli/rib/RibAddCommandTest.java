package nnnmc.seanet.controller.iproute.cli.rib;

import com.google.common.collect.Maps;
import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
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
public class RibAddCommandTest extends IpRouteBaseTest {
    private Logger logger;

    private RibAddCommand ribAddCommand;

    @Mock(type = MockType.NICE)
    protected RibService ribService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(RibAddCommandTest.class);
        ribAddCommand = new RibAddCommand();
        ribAddCommand.ribService = ribService;
    }

    @Test
    public void doRegionExecuteTest() {
        ribAddCommand.doRegionExecute();
    }

    @Test
    public void doCenterExecuteTest1() {
        ribAddCommand.doCenterExecute(new HashMap<>());
    }

    @Test
    public void doCenterExecuteTest2() {
        HashMap<String, String> map = Maps.newHashMap();
        map.put("192.168.1.2", "fail");
        ribAddCommand.uri = "pof:000000000000000a";
        ribAddCommand.prefixString = "2001::1/96";
        ribAddCommand.nextHopString = "2003::2";
        ribAddCommand.doCenterExecute(map);
    }
}
