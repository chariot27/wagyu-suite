package com.wagyu.core.proxy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import javax.security.auth.x500.X500Principal;

import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.OperatorCreationException;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;

import java.security.Security;
import java.security.cert.CertificateException;

public class CertificateManager {
    private static final Logger logger = LoggerFactory.getLogger(CertificateManager.class);
    private static final String CA_ALIAS = "wagyu-ca";
    private static final String CA_PASSWORD = "wagyu-ca-password";
    private static final String CA_FILE = "wagyu-ca.p12";
    private static final String CA_CERT_FILE = "wagyu-ca-cert.pem";

    private KeyStore caKeyStore;
    private KeyPair caKeyPair;
    private X509Certificate caCertificate;
    private final ConcurrentMap<String, KeyPair> hostKeyPairs = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, X509Certificate> hostCertificates = new ConcurrentHashMap<>();

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    public CertificateManager() throws Exception {
        initializeCA();
    }

    private void initializeCA() throws Exception {
        caKeyStore = KeyStore.getInstance("PKCS12", "BC");
        caKeyStore.load(null, CA_PASSWORD.toCharArray());

        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
        keyGen.initialize(2048, new SecureRandom());
        caKeyPair = keyGen.generateKeyPair();

        X500Principal principal = new X500Principal("CN=Wagyu Suite CA, O=Wagyu Suite, C=US");
        caCertificate = generateCertificate(
                principal,
                caKeyPair.getPublic(),
                caKeyPair.getPrivate(),
                BigInteger.valueOf(System.currentTimeMillis()),
                new Date(System.currentTimeMillis() - 365L * 24 * 60 * 60 * 1000),
                new Date(System.currentTimeMillis() + 10L * 365 * 24 * 60 * 60 * 1000),
                null,
                true
        );

        caKeyStore.setKeyEntry(CA_ALIAS, caKeyPair.getPrivate(), CA_PASSWORD.toCharArray(),
                new Certificate[]{caCertificate});
        logger.info("CA certificate initialized successfully");
    }

    public void saveCA() throws Exception {
        try (FileOutputStream fos = new FileOutputStream(CA_FILE)) {
            caKeyStore.store(fos, CA_PASSWORD.toCharArray());
            logger.info("CA certificate saved to {}", CA_FILE);
        }
    }

    public void exportCACert() throws IOException, CertificateException {
        try (FileOutputStream fos = new FileOutputStream(CA_CERT_FILE)) {
            fos.write(caCertificate.getEncoded());
            logger.info("CA certificate exported to {}", CA_CERT_FILE);
        }
    }

    public X509Certificate getCertificateForHost(String hostname) throws Exception {
        return hostCertificates.computeIfAbsent(hostname, host -> {
            try {
                KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
                keyGen.initialize(2048, new SecureRandom());
                KeyPair hostKeyPair = keyGen.generateKeyPair();
                hostKeyPairs.put(host, hostKeyPair);

                X500Principal principal = new X500Principal("CN=" + host);
                X509Certificate cert = generateCertificate(
                        principal,
                        hostKeyPair.getPublic(),
                        caKeyPair.getPrivate(),
                        BigInteger.valueOf(System.currentTimeMillis() + host.hashCode()),
                        new Date(System.currentTimeMillis() - 24 * 60 * 60 * 1000),
                        new Date(System.currentTimeMillis() + 365L * 24 * 60 * 60 * 1000),
                        caCertificate.getSubjectX500Principal(),
                        false
                );
                return cert;
            } catch (Exception e) {
                throw new RuntimeException("Failed to generate certificate for " + host, e);
            }
        });
    }

    public KeyStore createKeyStoreForHost(String hostname) throws Exception {
        X509Certificate cert = getCertificateForHost(hostname);
        KeyPair keyPair = hostKeyPairs.get(hostname);

        KeyStore keyStore = KeyStore.getInstance("PKCS12", "BC");
        keyStore.load(null, null);
        keyStore.setKeyEntry(hostname, keyPair.getPrivate(), "".toCharArray(),
                new Certificate[]{cert, caCertificate});
        return keyStore;
    }

    private X509Certificate generateCertificate(
            X500Principal principal,
            PublicKey publicKey,
            PrivateKey issuerPrivateKey,
            BigInteger serialNumber,
            Date notBefore,
            Date notAfter,
            X500Principal issuerPrincipal,
            boolean isCA
    ) throws OperatorCreationException, CertificateException {
        X500Name issuerName = issuerPrincipal != null
                ? new X500Name(issuerPrincipal.getName())
                : new X500Name(principal.getName());

        X509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(
                issuerName,
                serialNumber,
                notBefore,
                notAfter,
                new X500Name(principal.getName()),
                publicKey
        );

        ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA")
                .setProvider("BC")
                .build(issuerPrivateKey);

        X509CertificateHolder holder = builder.build(signer);
        return new JcaX509CertificateConverter()
                .setProvider("BC")
                .getCertificate(holder);
    }

    public KeyStore getCaKeyStore() {
        return caKeyStore;
    }

    public String getCaPassword() {
        return CA_PASSWORD;
    }
}
