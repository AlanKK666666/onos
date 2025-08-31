package nnnmc.seanet.idp;

import nnnmc.seanet.idp.consts.PropertyConst;
import org.easymock.EasyMockRunner;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(EasyMockRunner.class)
public class IdpAppTest {

    @Test
    public void test_PropertyConst(){
        Assert.assertTrue(25 == PropertyConst.SEA_ID_TABLE_ID);
        Assert.assertTrue(3071 == PropertyConst.TABLE30_IDP_INDEX_OFFSET_MAX);
        Assert.assertTrue(2348 == PropertyConst.TABLE30_IDP_INDEX_OFFSET);
        Assert.assertTrue(30 == PropertyConst.IP_CHANGE_TABLE_ID);
        Assert.assertTrue(10090 == PropertyConst.IDP_SEA_EP_PORT_DEFAULT);
        Assert.assertTrue(10061 == PropertyConst.IDP_SEA_EP_LEVEL1_PORT_DEFAULT);
        Assert.assertTrue(0 == PropertyConst.IDP_SEA_EP_LEVEL_DEFAULT);
        Assert.assertTrue(3 == PropertyConst.IDP_SEA_EP_TRY_MAX_DEFAULT);
        Assert.assertTrue(1000 == PropertyConst.IDP_SEA_EP_TRY_INTV_DEFAULT);
        Assert.assertTrue(120000 == PropertyConst.IDP_CACHE_UPDATE_INTV_DEFAULT);
        Assert.assertTrue(3600 == PropertyConst.IDP_FLOW_SOFT_TIMEOUT_DEFAULT);
        Assert.assertTrue(3600000 == PropertyConst.IDP_CACHE_TIMEOUT_DEFAULT);
        Assert.assertTrue(1000 == PropertyConst.IDP_CACHE_HIT_COUNT_ALERT_DEFAULT);
        Assert.assertTrue(60035 == PropertyConst.IDP_SOCKET_PORT);
        Assert.assertTrue("IdpApp" == PropertyConst.APP_NAME);
    }
}
