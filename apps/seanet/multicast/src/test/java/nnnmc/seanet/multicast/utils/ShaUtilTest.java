package nnnmc.seanet.multicast.utils;

import junit.framework.TestCase;

public class ShaUtilTest extends TestCase {

    public void testGetSha1() {
        String input = "Hello, World!";
        String expectedSha1 = "0a0a9f2a6772942557ab5355d76af442f8f65e01"; // SHA-1 hash for "Hello, World!"

        String result = ShaUtil.getSha1(input);
        assertEquals(expectedSha1, result.toLowerCase()); // Ensure result is in lowercase
    }

    public void testGetSha256() {
        String input = "Hello, World!";
        String expectedSha1 = "dffd6021bb2bd5b0af676290809ec3a53191dd81c7f70a4b28688a362182986f"; // SHA-1 hash for "Hello, World!"

        String result = ShaUtil.getSha256(input);
        assertEquals(expectedSha1, result.toLowerCase()); // Ensure result is in lowercase
    }

    public void testGetSha512() {
        String input = "Hello, World!";
        String expectedSha1 = "374d794a95cdcfd8b35993185fef9ba368f160d8daf432d08ba9f1ed1e5abe6cc69291e0fa2fe0006a52570ef18c19def4e617c33ce52ef0a6e5fbe318cb0387"; // SHA-1 hash for "Hello, World!"

        String result = ShaUtil.getSha512(input);
        assertEquals(expectedSha1, result.toLowerCase()); // Ensure result is in lowercase

    }
}