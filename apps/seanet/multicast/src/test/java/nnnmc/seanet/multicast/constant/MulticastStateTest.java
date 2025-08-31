package nnnmc.seanet.multicast.constant;

import junit.framework.TestCase;
import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;

@RunWith(EasyMockRunner.class)
public class MulticastStateTest {
    @Test
    public void test_state() {
        assertEquals(MulticastState.SEND_JOIN.getSentMsgType().equals(MulticastCtlMsgType.JOIN_DIRECT),true);
        byte[] state = {1, 2, 3, 4, 5};
        byte msgType1 = 3;
        byte msgType2 = 7;
        assertEquals(MulticastState.canMatch(state,msgType1),true);
        assertEquals(MulticastState.canMatch(state,msgType2),false);
    }

}