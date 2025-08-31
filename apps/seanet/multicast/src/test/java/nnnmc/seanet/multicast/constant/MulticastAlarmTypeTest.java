package nnnmc.seanet.multicast.constant;

import junit.framework.TestCase;
import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;

@RunWith(EasyMockRunner.class)
public class MulticastAlarmTypeTest {

    @Test
    public void testAlarmId() {
        MulticastAlarmType multicastAlarmType = MulticastAlarmType.FLOWRULE_ERROR;
        int ret = multicastAlarmType.getAlarmId();
        assertEquals(ret,MulticastAlarmType.FLOWRULE_ERROR.getAlarmId());
        String retStr = multicastAlarmType.getAlarmKey();
        assertEquals(retStr,MulticastAlarmType.FLOWRULE_ERROR.getAlarmKey());
        retStr = multicastAlarmType.getAlarmCategory();
        assertEquals(retStr,MulticastAlarmType.FLOWRULE_ERROR.getAlarmCategory());
        retStr = multicastAlarmType.getAlarmTitle();
        assertEquals(retStr,MulticastAlarmType.FLOWRULE_ERROR.getAlarmTitle());

    }

}