package nnnmc.seanet.controller.multipath.beans;

import org.easymock.EasyMockRunner;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;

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
public class SeaIdTest {

    @Test
    public void test_SeaIdFlag() {
        SeaId auxSeaId = SeaId.valueOf("d6fcbe8495089d7525882f7a84b12e80e1ab8c46");

        Assert.assertEquals(0x1, SeaId.SeaIdLength.ONE_BYTE.getFlag());
        Assert.assertEquals(0x2, SeaId.SeaIdLength.TWO_BYTE.getFlag());
        Assert.assertEquals(0x3, SeaId.SeaIdLength.FOUR_BYTE.getFlag());
        Assert.assertEquals(0x4, SeaId.SeaIdLength.EIGHT_BYTE.getFlag());
        Assert.assertEquals(0x5, SeaId.SeaIdLength.SIXTEEN_BYTE.getFlag());
        Assert.assertEquals(0x6, SeaId.SeaIdLength.TWENTY_BYTE.getFlag());
        Assert.assertEquals(0x7, SeaId.SeaIdLength.THIRTY_TWO_BYTE.getFlag());

    }

    @Test
    public void test_SeaIdLen() {
        SeaId auxSeaId = SeaId.valueOf("d6fcbe8495089d7525882f7a84b12e80e1ab8c46");

        Assert.assertEquals(1, SeaId.SeaIdLength.ONE_BYTE.getLen());
        Assert.assertEquals(2, SeaId.SeaIdLength.TWO_BYTE.getLen());
        Assert.assertEquals(4, SeaId.SeaIdLength.FOUR_BYTE.getLen());
        Assert.assertEquals(8, SeaId.SeaIdLength.EIGHT_BYTE.getLen());
        Assert.assertEquals(16, SeaId.SeaIdLength.SIXTEEN_BYTE.getLen());
        Assert.assertEquals(20, SeaId.SeaIdLength.TWENTY_BYTE.getLen());
        Assert.assertEquals(32, SeaId.SeaIdLength.THIRTY_TWO_BYTE.getLen());

    }

    @Test
    public void test_SeaId() {
        String seaIdStr = "d6fcbe8495089d7525882f7a84b12e80e1ab8c46";
        SeaId auxSeaId = SeaId.valueOf(seaIdStr);
        Assert.assertEquals(seaIdStr, auxSeaId.getSeaIdStr());

        int hexlen = seaIdStr.length();
        byte[] result;
        if (hexlen % 2 == 1) {
            //奇数
            hexlen++;
            result = new byte[(hexlen / 2)];
            seaIdStr = "0" + seaIdStr;
        } else {
            //偶数
            result = new byte[(hexlen / 2)];
        }
        int j = 0;
        for (int i = 0; i < hexlen; i += 2) {
            result[j] = (byte) Integer.parseInt(seaIdStr.substring(i, i + 2), 16);
            j++;
        }
        System.out.printf("%s\n",Arrays.toString(result));
        System.out.printf("%s\n", Arrays.toString(auxSeaId.getSeaId()));
        Assert.assertTrue(Arrays.equals(result, auxSeaId.getSeaId()));
    }
}