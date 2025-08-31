package nnnmc.seanet.multicast.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;


/**
 * SHA工具类
 *
 * @since : 2023-11-29 10:20:10
 */
public class ShaUtil {
    private static final Logger log = LoggerFactory.getLogger(ShaUtil.class);

    private static final String SHA_1 = "SHA-1";
    private static final String SHA_224 = "SHA-224";
    private static final String SHA_256 = "SHA-256";
    private static final String SHA_384 = "SHA-384";
    private static final String SHA_512 = "SHA-512";

    private static final boolean UPPERCASE = false;

    public static String getSha1(String painText) {
        return getSha(painText, SHA_1);
    }
    public static byte[] getSha1Bytes(String painText) {
        return digest(painText, SHA_1);
    }


    public static String getSha256(String painText) {
        return getSha(painText, SHA_256);
    }

    public static String getSha512(String painText) {
        return getSha(painText, SHA_512);
    }

    /**
     * SHA加密
     *
     * @param plainText 要加密的数据
     * @param algorithm 要使用的算法（SHA-1,SHA-2224,SHA-256,SHA-384,SHA-512）
     * @return sha结果
     */
    private static String getSha(String plainText, String algorithm) {
        byte[] digest = digest(plainText, algorithm);
        String result = CommonUtil.toHexString(digest);
        return UPPERCASE ? result.toUpperCase() : result;
    }

    private static byte[] digest(String plainText, String algorithm) {
        byte[] bytes = plainText.getBytes(StandardCharsets.UTF_8);
        MessageDigest messageDigest;
        byte[] digest = new byte[0];
        try {
            // 获得SHA转换器
            messageDigest = MessageDigest.getInstance(algorithm);
            messageDigest.update(bytes);
            digest = messageDigest.digest();
        } catch (Exception e) {
            log.warn("digest error, oriStr: {}, algorithm: {}", plainText, algorithm);
        }
        return digest;
    }
}
