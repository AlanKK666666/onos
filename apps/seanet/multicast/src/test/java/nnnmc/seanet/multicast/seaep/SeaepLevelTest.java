package nnnmc.seanet.multicast.seaep;

import junit.framework.TestCase;

import static org.junit.Assert.assertArrayEquals;

public class SeaepLevelTest extends TestCase {

    public void testGetValueArray() {
        int[] expectedArray = {0, 1, 2, 3};
        int[] resultArray = SeaepLevel.getValueArray();

        assertArrayEquals(expectedArray, resultArray);
    }
}