package nnnmc.seanet.controller.multipath.beans;



import org.easymock.EasyMockRunner;
import org.junit.runner.RunWith;

import org.junit.Assert;
import org.junit.Test;
/**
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
public class MultipathAlarmTypeTest {
    @Test
    public void test_MultipathAlarmType(){

        Assert.assertEquals(3601,MultipathAlarmType.ADD_FLOW_ENTRY_FAILED.getAlarmId());
        Assert.assertEquals(3603,MultipathAlarmType.SEAEP_QUERY_NO_RESP.getAlarmId());
        Assert.assertEquals(3604,MultipathAlarmType.SEAEP_REGISTER_NO_RESP.getAlarmId());

        Assert.assertEquals("org.onosproject.seanet.multipath",MultipathAlarmType.ADD_FLOW_ENTRY_FAILED.getAlarmCategory());
        Assert.assertEquals("org.onosproject.seanet.multipath",MultipathAlarmType.SEAEP_QUERY_NO_RESP.getAlarmCategory());
        Assert.assertEquals("org.onosproject.seanet.multipath",MultipathAlarmType.SEAEP_REGISTER_NO_RESP.getAlarmCategory());

        Assert.assertEquals("seanet.ctrl.alarm[MpathAddEntryFailed]",MultipathAlarmType.ADD_FLOW_ENTRY_FAILED.getAlarmKey());
        Assert.assertEquals("seanet.ctrl.alarm[MpathNRSQueryNoResp]",MultipathAlarmType.SEAEP_QUERY_NO_RESP.getAlarmKey());
        Assert.assertEquals("seanet.ctrl.alarm[MpathNRSRegNoResp]",MultipathAlarmType.SEAEP_REGISTER_NO_RESP.getAlarmKey());

        Assert.assertEquals("AddEntryFailed",MultipathAlarmType.ADD_FLOW_ENTRY_FAILED.getAlarmTitle());
        Assert.assertEquals("SeaepQueryNoResp",MultipathAlarmType.SEAEP_QUERY_NO_RESP.getAlarmTitle());
        Assert.assertEquals("SeaepRegNoResp",MultipathAlarmType.SEAEP_REGISTER_NO_RESP.getAlarmTitle());

    }

}
