package nnnmc.seanet.controller.multipath.beans;

import org.easymock.EasyMockRunner;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ip6Address;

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
public class SeaIdNaTest {

    @Test
    public void test_SeaIdNa(){
        SeaId auxSeaId = SeaId.valueOf("d6fcbe8495089d7525882f7a84b12e80e1ab8c46");
        Ip6Address na = Ip6Address.valueOf("240e:39a:e22:5551:6fd2:a66e:78ed:92a3");
        SeaIdNa seaIdNa = SeaIdNa.valueOf(auxSeaId,na);
        Assert.assertEquals(auxSeaId, seaIdNa.getSeaId());
        Assert.assertEquals(na, seaIdNa.getNa());

    }
}
