package nnnmc.seanet.stealth.alarm;

import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
@RunWith(EasyMockRunner.class)
public class StealthAlarmTypeTest {

    @Test
    public void testAlarmId() {
        StealthAlarmType stealthAlarmType = StealthAlarmType.CvtrsGNRSQueryNoResp;
        int ret = stealthAlarmType.getAlarmId();
        assertEquals(ret,StealthAlarmType.CvtrsGNRSQueryNoResp.getAlarmId());
        String retStr = stealthAlarmType.getAlarmKey();
        assertEquals(retStr,StealthAlarmType.CvtrsGNRSQueryNoResp.getAlarmKey());
        retStr = stealthAlarmType.getAlarmCategory();
        assertEquals(retStr,StealthAlarmType.CvtrsGNRSQueryNoResp.getAlarmCategory());
        retStr = stealthAlarmType.getAlarmTitle();
        assertEquals(retStr,StealthAlarmType.CvtrsGNRSQueryNoResp.getAlarmTitle());
    }

}