package nnnmc.seanet.idp.alarm;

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
public class IdpAlarmTypeTest {

    @Test
    public void test_query_no_resp() {
        IdpAlarmType idpAlarmType = IdpAlarmType.IdpGNRSQueryNoResp;
        int ret = idpAlarmType.getAlarmId();
        assertEquals(ret,IdpAlarmType.IdpGNRSQueryNoResp.getAlarmId());
        String retStr = idpAlarmType.getAlarmKey();
        assertEquals(retStr,IdpAlarmType.IdpGNRSQueryNoResp.getAlarmKey());
        retStr = idpAlarmType.getAlarmCategory();
        assertEquals(retStr,IdpAlarmType.IdpGNRSQueryNoResp.getAlarmCategory());
        retStr = idpAlarmType.getAlarmTitle();
        assertEquals(retStr,IdpAlarmType.IdpGNRSQueryNoResp.getAlarmTitle());
    }

    @Test
    public void test_flow_rule_faild() {
        IdpAlarmType idpAlarmType = IdpAlarmType.IdpFlowRuleFailed;
        int ret = idpAlarmType.getAlarmId();
        assertEquals(ret,IdpAlarmType.IdpFlowRuleFailed.getAlarmId());
        String retStr = idpAlarmType.getAlarmKey();
        assertEquals(retStr,IdpAlarmType.IdpFlowRuleFailed.getAlarmKey());
        retStr = idpAlarmType.getAlarmCategory();
        assertEquals(retStr,IdpAlarmType.IdpFlowRuleFailed.getAlarmCategory());
        retStr = idpAlarmType.getAlarmTitle();
        assertEquals(retStr,IdpAlarmType.IdpFlowRuleFailed.getAlarmTitle());
    }

}
