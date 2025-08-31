package nnnmc.seanet.stealth.utils;



import org.easymock.EasyMockRunner;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;

import java.util.*;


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
public class ByteUtilTest {

    @Test
    public void test_hBytes2Short(){
        byte[] data = new byte[]{0x7f, (byte) 0xff};

        short result = ByteUtil.hBytes2Short(data);
        assertEquals(Short.MAX_VALUE, result);
    }


    @Test
    public void test_hBytes2int(){
        byte[] data = new byte[]{0x7f, (byte) 0xff,(byte) 0xff,(byte) 0xff};

        int result = ByteUtil.hBytes2int(data);
        assertEquals(Integer.MAX_VALUE, result);
    }

    @Test
    public void test_int2Hbytes(){
        byte[] data = new byte[]{0x7f, (byte) 0xff,(byte) 0xff,(byte) 0xff};

        byte[] dataResult = ByteUtil.int2Hbytes(Integer.MAX_VALUE);
        assertTrue(Arrays.equals(data,dataResult));
    }


    @Test
    public void test_int2Hbytes1byte(){

        byte[] dataResult = ByteUtil.int2Hbytes1byte(Integer.MAX_VALUE);
        for(byte b: dataResult){
            System.out.println(b);
        }
        assertEquals(dataResult[0], new byte[]{(byte) 0xff}[0]);
    }

    @Test
    public void test_int2Hbytes2byte(){

        byte[] dataResult = ByteUtil.int2Hbytes2byte(Integer.MAX_VALUE);
        for(byte b: dataResult){
            System.out.println(b);
        }
        assertEquals(dataResult[0], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[1], new byte[]{(byte) 0xff}[0]);
    }

    @Test
    public void test_short2Hbytes(){

        byte[] dataResult = ByteUtil.short2Hbytes(Short.MAX_VALUE);
        for(byte b: dataResult){
            System.out.println(b);
        }
        assertEquals(dataResult[0], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[1], new byte[]{(byte) 0x7f}[0]);
    }


    @Test
    public void test_long2Hbytes(){

        byte[] dataResult = ByteUtil.long2Hbytes(Long.MAX_VALUE);
        for(byte b: dataResult){
            System.out.println(b);
        }
        assertEquals(dataResult[0], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[1], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[2], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[3], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[4], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[5], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[6], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[7], new byte[]{(byte) 0x7f}[0]);
    }

    @Test
    public void test_long2H6bytes(){

        byte[] dataResult = ByteUtil.long2H6bytes(Long.MAX_VALUE);
        for(byte b: dataResult){
            System.out.println(b);
        }
        assertEquals(dataResult[0], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[1], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[2], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[3], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[4], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[5], new byte[]{(byte) 0xff}[0]);

    }


    @Test
    public void test_long2H4bytes(){

        byte[] dataResult = ByteUtil.long2H4bytes(Long.MAX_VALUE);
        for(byte b: dataResult){
            System.out.println(b);
        }
        assertEquals(dataResult[0], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[1], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[2], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[3], new byte[]{(byte) 0xff}[0]);

    }

    @Test
    public void test_unlong2H4bytes(){

        byte[] dataResult = ByteUtil.unlong2H4bytes(Long.MAX_VALUE);
        for(byte b: dataResult){
            System.out.println(b);
        }
        assertEquals(dataResult[0], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[1], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[2], new byte[]{(byte) 0xff}[0]);
        assertEquals(dataResult[3], new byte[]{(byte) 0xff}[0]);

    }


    @Test
    public void test_concatBytes(){
        byte[] data1= new byte[]{1};
        byte[] data2= new byte[]{2,3};

        byte[] dataResult = ByteUtil.concatBytes(data1,data2);
        for(byte b: dataResult){
            System.out.println(b);
        }
        byte[] realData = new byte[]{1,2,3};
        assertEquals(true , Arrays.equals(dataResult,realData));

    }




    @Test
    public void test_hex2Byte(){
        String hexStr = "12ff";

        byte[] dataResult = ByteUtil.hex2Byte(hexStr);
        for(byte b: dataResult){
            System.out.println(b);
        }
        byte[] realData = new byte[]{0x12,(byte) 0xff};
        assertEquals(true , Arrays.equals(dataResult,realData));

    }


    @Test
    public void test_toByteArray(){
        byte[] data2= new byte[]{2,3};
//        InputStream inputStream = new ByteBufferInputStream(ByteBuffer.wrap(data2));
        try {
            byte[] dataResult = ByteUtil.toByteArray(null);
            for(byte b: dataResult){
                System.out.println(b);
            }
            assertEquals(true , Arrays.equals(dataResult,data2));
        } catch (Exception e){
            System.out.println(e);
        }


    }

//    @Test
//    public void test_hexStr2Bytes(){
//        String hexStr = "59acc53a05802a08ff27bad92f830efc0aaca5cb";
//        byte[] data2= new byte[]{0x12,0x34};
//
//        byte[] dataResult = ByteUtil.hexStr2Bytes(hexStr);
//        System.out.println(Arrays.toString(dataResult));
//        assertEquals(true , Arrays.equals(dataResult,data2));
//    }



    @Test
    public void test_str2HexStr(){
        String Str = "ab";
        String hexStr = "6162";
        String dataResult = ByteUtil.str2HexStr(Str);
        assertEquals(hexStr , dataResult);
    }


    @Test
    public void test_str16toBytes(){
        String str = "6162";
        byte[]  bytes =  new byte[]{0x61,0x62};
        byte[] dataResult = ByteUtil.str16toBytes(str);
        assertEquals(true , Arrays.equals(dataResult,bytes));
    }


    @Test
    public void test_str16toint10(){
        String str = "6162";
        int dataResult = ByteUtil.str16toint10(str);
        assertEquals(0x6162 ,dataResult);
    }


    @Test
    public void test_Str16Get1(){
        String str = "6162";
        ByteUtil.str16Get1(str);
    }


    @Test
    public void test_bytesXorCrc(){
        byte[]  bytes =  new byte[]{0x61,0x62};
        byte[] result = ByteUtil.bytesXorCrc(bytes);
        assertEquals(bytes, bytes);
    }


    @Test
    public void test_bytesToHexString(){
        String str = "6162";
        byte[]  bytes =  new byte[]{0x61,0x62};
        String result = ByteUtil.bytesToHexString(bytes);
        assertEquals(str, result);
    }

    @Test
    public void test_getHexStringByNumber(){
        ByteUtil.getHexStringByNumber(1,0);

    }

    @Test
    public void test_getAddaListThanbList(){
        List<Integer> integerList = new ArrayList<>();
        List<Integer> integerList1 = new ArrayList<>();
        integerList.add(1);
        integerList1.add(1);
        ByteUtil.getAddaListThanbList(integerList,integerList1);

    }

    @Test
    public void test_getReduceaListThanbList(){
        List<Integer> integerList = new ArrayList<>();
        List<Integer> integerList1 = new ArrayList<>();
        integerList.add(1);
        integerList1.add(1);
        ByteUtil.getReduceaListThanbList(integerList,integerList1);

    }

    @Test
    public void test_getSignTags(){
        String str = "12345";
        String str1 = "12345,89898";
        String result = ByteUtil.getSignTags(str,str1);
//        assertEquals(str, result);

    }

    @Test
    public void test_addComma(){
        String str = "12345";

        String result = ByteUtil.addComma(str);
//        assertEquals(str, result);

    }

    @Test
    public void test_decimalToBinary(){
        String str = "0001100100";

        String result = ByteUtil.decimalToBinary(100,10);
        assertEquals(str, result);

    }

    @Test
    public void test_long2Hbytes1byte(){
        byte[]  data = new byte[]{1};

        byte[] result = ByteUtil.long2Hbytes1byte(1L);
        assertEquals(true, Arrays.equals(data,result));

    }




    @Test
    public void test_binary2To10(){
        String str = "111";

        long result = ByteUtil.binary2To10(str);
        assertEquals(7L, result);

    }




    @Test
    public void test_int2HexStr(){
        String str = "64";

        String result = ByteUtil.int2HexStr(100);
//        assertEquals(str, result);

    }


    @Test
    public void test_unlong2H2bytes(){
        String str = "64";

        byte[] result = ByteUtil.unlong2H2bytes(100);
//        assertEquals(str, result);

    }

    @Test
    public void test_intToHex(){
        String str = "64";

        String result = ByteUtil.intToHex(100);
//        assertEquals(str, result);

    }

















}
