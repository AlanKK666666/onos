package nnnmc.seanet.controller.iproute.task;

import org.easymock.EasyMockRunner;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class StartMonitoringIpTimerTaskTest {
    private Logger logger;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(StartMonitoringIpTimerTaskTest.class);
    }
    @Test
    public void emptyTest() {
        // Similar setup as the previous test, but testing another method
    }
}
