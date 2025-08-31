package nnnmc.seanet.controller.iproute.rest;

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
public class MonitorWebResourceTest {
    private Logger logger;
    private MonitorWebResource monitorWebResource;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(MonitorWebResourceTest.class);
        monitorWebResource = new MonitorWebResource();
    }
    @Test
    public void emptyTest() {
        // Similar setup as the previous test, but testing another method
    }
}
