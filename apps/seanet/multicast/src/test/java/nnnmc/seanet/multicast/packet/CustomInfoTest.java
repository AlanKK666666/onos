package nnnmc.seanet.multicast.packet;

import junit.framework.TestCase;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

@RunWith(EasyMockRunner.class)
public class CustomInfoTest{
    @Test
    public void test_MsgContext() {
        byte[] value = {4};
        byte[] newValue = {5};
        CustomInfo customInfo = CustomInfo.valueOf((short) 0x3, value[0]);
        assertEquals(customInfo.getLength(), 1);
        assertTrue(customInfo.getType().equals(CustomInfoType.TREE_LEVEL));
        assertEquals(customInfo.getValue().length, 1);
        assertArrayEquals(customInfo.getValue(),value);

        customInfo.setValue(newValue);
        assertArrayEquals(customInfo.getValue(),newValue);
    }
}