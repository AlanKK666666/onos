package org.onosproject.netconf.server.impl;

import org.apache.sshd.server.auth.pubkey.PublickeyAuthenticator;
import org.apache.sshd.server.session.ServerSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * <pre>
 * netconf服务端基于公钥认证
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.1.0.0
 **/
public class NetconfPublicKeyAuthenticator implements PublickeyAuthenticator {
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(NetconfPublicKeyAuthenticator.class);

    private static final String PUBLIC_KEY_FILE = "/home/id_rsa.pub";


    @Override
    public boolean authenticate(String s, PublicKey publicKey, ServerSession serverSession) {
        try {
            String[] parts = readKeyFromFile(PUBLIC_KEY_FILE).split(" ");
            if (parts.length < 2) {
                throw new IllegalArgumentException("Invalid public key format");
            }
            byte[] decodedKey = Base64.getDecoder().decode(parts[1]);
            KeyFactory keyFactory = KeyFactory.getInstance(publicKey.getAlgorithm());
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(decodedKey);
            PublicKey expectPublicKey = keyFactory.generatePublic(keySpec);
            return publicKey.equals(expectPublicKey);
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
        return false;
    }

    private static String readKeyFromFile(String filePath) throws IOException {
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            StringBuilder keyBuilder = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                // Skip lines that do not contain the key
                if (line.contains("ssh-rsa")) {
                    keyBuilder.append(line);
                }
            }
            return keyBuilder.toString();
        }
    }
}
