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
public class RibWebResourceTest {
    private Logger logger;

    private RibWebResource ribWebResource;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(RibWebResourceTest.class);
        ribWebResource = new RibWebResource();
    }
    @Test
    public void emptyTest() {
        // Similar setup as the previous test, but testing another method
    }
}
