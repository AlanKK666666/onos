package nnnmc.seanet.controller.iproute.cli.rib;

import com.google.common.collect.Sets;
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

import java.util.HashSet;

import static org.easymock.EasyMock.anyObject;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;

/**
 * @author puhaiyang
 * @since 2024/8/5 10:16
 */
@RunWith(EasyMockRunner.class)
public class RibListCommandTest extends IpRouteBaseTest {
    private Logger logger;

    private RibListCommand ribListCommand;

    @Mock(type = MockType.NICE)
    protected RibService ribService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(RibListCommandTest.class);
        ribListCommand = new RibListCommand();
        ribListCommand.ribService = ribService;
    }

    @Test
    public void emptyTest() {
        // Similar setup as the previous test, but testing another method
    }

    @Test
    public void doExecuteTest() {
        expect(ribService.list(anyObject())).andReturn(Sets.newHashSet()).anyTimes();
        replay(ribService);
        ribListCommand.doExecute();
    }
}
