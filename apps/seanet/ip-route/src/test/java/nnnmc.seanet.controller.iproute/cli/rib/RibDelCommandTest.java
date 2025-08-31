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
public class RibDelCommandTest extends IpRouteBaseTest {
    private Logger logger;
    @Mock(type = MockType.NICE)
    protected RibService ribService;

    private RibDelCommand ribDelCommand;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(RibDelCommandTest.class);
        ribDelCommand = new RibDelCommand();
        ribDelCommand.ribService = ribService;
    }

    @Test
    public void emptyTest() {
        // Similar setup as the previous test, but testing another method
    }

    @Test
    public void doRegionExecuteTest() {
        ribDelCommand.uri = "pof:000000000000000a";
        ribDelCommand.prefixString = "2001::1/96";
        ribDelCommand.doRegionExecute();
    }

    @Test
    public void doCenterExecuteTest() {
        HashMap<String, String> map = Maps.newHashMap();
        map.put("192.168.1.2", "fail");
        ribDelCommand.uri = "pof:000000000000000a";
        ribDelCommand.prefixString = "2001::1/96";
        ribDelCommand.doCenterExecute(map);
    }
}
