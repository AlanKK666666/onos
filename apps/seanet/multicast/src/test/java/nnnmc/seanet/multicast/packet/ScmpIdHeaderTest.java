package nnnmc.seanet.multicast.packet;

import junit.framework.TestCase;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import org.junit.Assert;
import org.junit.Test;
import org.onlab.packet.DeserializationException;
import org.onlab.packet.IPacket;
import org.onlab.packet.Ip6Address;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

import static org.junit.Assert.assertEquals;

public class ScmpIdHeaderTest extends TestCase {
    Ip6Address ip = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    @Test
    public void testScmpIdHeader() {
        ScmpIdHeader scmpIdHeader = ScmpIdHeader.buildScmpHeader(MulticastCtlMsgType.JOIN_DIRECT);
        assertNotNull(scmpIdHeader);
        scmpIdHeader.addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,(byte) 0))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.SOURCE_PE_IP,ip.toOctets()));

        ScmpIdHeader scmpIdHeader2 = scmpIdHeader.clone();
        assertTrue(scmpIdHeader.equals(scmpIdHeader2));

        assertNotSame(0,scmpIdHeader.hashCode());

        ScmpHeader scmpHeader = scmpIdHeader.getScmpHeader();
        assertNotNull(scmpHeader);
        scmpHeader.setChecksum(1111);
        assertEquals(1111,scmpHeader.getChecksum());
        testScmpHeader(scmpHeader);
    }

    private void testScmpHeader(ScmpHeader scmpHeader){
        try {
            byte[] data = scmpHeader.serialize();

            IPacket iPacket = ScmpHeader.deserializer().deserialize(data,0,data.length);
            assertNotNull(iPacket);
        } catch (DeserializationException e) {
            e.printStackTrace();
        }
        //test ScmpHeader()
        try {
            Class<?> newClass = Class.forName("nnnmc.seanet.multicast.packet.ScmpHeader");

            Constructor<?> constructor = newClass.getDeclaredConstructor();

            constructor.setAccessible(true);

            ScmpHeader newScmpHeader = (ScmpHeader) constructor.newInstance();

            assertNotNull(newScmpHeader);
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | NoSuchMethodException | InvocationTargetException e) {
            e.printStackTrace();
        }
    }
}