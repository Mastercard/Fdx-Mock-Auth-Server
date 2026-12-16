package com.mastercard.fdx.mock.oauth2.server.utils;

import com.nimbusds.jose.Algorithm;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwksUtilTest {

    @Test
    void generateJwk_rsaPrivateKey() throws Exception {
        RSAKey rsa = new RSAKeyGenerator(2048).keyID("orig").generate();
        JWK jwk = JwksUtil.generateJwk(KeyUse.SIGNATURE, JWSAlgorithm.RS256, rsa, "rsa-kid");
        assertTrue(jwk instanceof RSAKey);
        assertEquals("rsa-kid", jwk.getKeyID());
        assertEquals(KeyUse.SIGNATURE, jwk.getKeyUse());
        assertTrue(jwk.isPrivate());
    }

    @Test
    void generateJwk_rsaPublicOnly() throws Exception {
        RSAKey rsa = new RSAKeyGenerator(2048).keyID("orig").generate().toPublicJWK();
        JWK jwk = JwksUtil.generateJwk(KeyUse.SIGNATURE, JWSAlgorithm.RS256, rsa, "rsa-pub");
        assertTrue(jwk instanceof RSAKey);
        assertFalse(jwk.isPrivate());
    }

    @Test
    void generateJwk_ecPrivateKey() throws Exception {
        ECKey ec = new ECKeyGenerator(Curve.P_256).keyID("orig").generate();
        JWK jwk = JwksUtil.generateJwk(KeyUse.SIGNATURE, JWSAlgorithm.ES256, ec, "ec-kid");
        assertTrue(jwk instanceof ECKey);
        assertEquals("ec-kid", jwk.getKeyID());
        assertTrue(jwk.isPrivate());
    }

    @Test
    void generateJwk_ecPublicOnly() throws Exception {
        ECKey ec = new ECKeyGenerator(Curve.P_256).keyID("orig").generate().toPublicJWK();
        JWK jwk = JwksUtil.generateJwk(KeyUse.SIGNATURE, (Algorithm) JWSAlgorithm.ES256, ec, "ec-pub");
        assertTrue(jwk instanceof ECKey);
        assertFalse(jwk.isPrivate());
    }
}
