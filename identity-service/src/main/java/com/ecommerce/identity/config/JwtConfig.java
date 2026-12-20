package com.ecommerce.identity.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Provides the RSA-256 {@link KeyPair} used by {@link com.ecommerce.identity.service.JwtService}
 * to sign tokens and by {@link com.ecommerce.identity.controller.JwksController} to publish the public key.
 */
@Configuration
public class JwtConfig {

    private static final Logger log = LoggerFactory.getLogger(JwtConfig.class);

    @Value("${jwt.rsa.private-key:}")
    private String privateKeyBase64;

    @Value("${jwt.rsa.public-key:}")
    private String publicKeyBase64;

    @Bean
    public KeyPair rsaKeyPair() {
        if (!privateKeyBase64.isBlank() && !publicKeyBase64.isBlank()) {
            try {
                byte[] privateBytes = Base64.getDecoder().decode(stripPemHeaders(privateKeyBase64));
                byte[] publicBytes = Base64.getDecoder().decode(stripPemHeaders(publicKeyBase64));

                KeyFactory keyFactory = KeyFactory.getInstance("RSA");
                PrivateKey privateKey = keyFactory.generatePrivate(new PKCS8EncodedKeySpec(privateBytes));
                PublicKey publicKey = keyFactory.generatePublic(new X509EncodedKeySpec(publicBytes));

                log.info("Loaded configured RSA keypair for JWT signing");
                return new KeyPair(publicKey, privateKey);
            } catch (Exception ex) {
                throw new IllegalStateException("Failed to load configured RSA keypair", ex);
            }
        }

        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair keyPair = generator.generateKeyPair();
            log.warn("No JWT RSA keys configured; generated an ephemeral 2048-bit RSA keypair for local development");
            return keyPair;
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("RSA algorithm is not available in this JVM", ex);
        }
    }

    @Bean
    public RSAPublicKey rsaPublicKey(KeyPair rsaKeyPair) {
        return (RSAPublicKey) rsaKeyPair.getPublic();
    }

    @Bean
    public RSAPrivateKey rsaPrivateKey(KeyPair rsaKeyPair) {
        return (RSAPrivateKey) rsaKeyPair.getPrivate();
    }

    private String stripPemHeaders(String value) {
        return value
                .replaceAll("-----BEGIN [A-Z ]+-----", "")
                .replaceAll("-----END [A-Z ]+-----", "")
                .replaceAll("\\s+", "");
    }
}
