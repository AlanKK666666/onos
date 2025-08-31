package nnnmc.seanet.common.util;

import org.junit.Assert;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * CommonUtilTest，工具类test
 *
 * @author puhaiyang
 * @since 2023/11/21 19:42
 */
public class CommonUtilTest {
    private Logger logger = LoggerFactory.getLogger(CommonUtilTest.class);

    @Test
    public void testInt2bytes() {
        int i = 66;
        byte[] result = new byte[2];
        result[0] = (byte) ((i >> 8) & 0xFF);
        result[1] = (byte) (i & 0xFF);

        byte[] xx = {0, 66};
        Assert.assertArrayEquals(xx, result);
    }

}