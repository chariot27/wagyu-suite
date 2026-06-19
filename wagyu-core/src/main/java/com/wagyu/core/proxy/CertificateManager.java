package com.wagyu.core.proxy;

import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.BasicConstraints;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.GeneralName;
import org.bouncycastle.asn1.x509.GeneralNames;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.OperatorCreationException;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.security.auth.x500.X500Principal;
import java.io.*;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.*;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.stereotype.Component;

/**
 * Manages the Wagyu Suite CA certificate and per-host certificates for HTTPS interception.
 * <p>
 * On first startup, generates a CA and persists it to ~/.wagyu/wagyu-ca.p12.
 * On subsequent startups, loads the existing CA from disk.
 * Per-host certificates include SubjectAlternativeName (SAN) extensions
 * for compatibility with modern browsers.
 */
@Component
public class CertificateManager {
    private static final Logger logger = LoggerFactory.getLogger(CertificateManager.class);
    private static final String CA_ALIAS = "wagyu-ca";
    private static final String CA_PASSWORD = "wagyu-ca-password";

    private final Path caDir;
    private final Path caFilePath;
    private final Path caCertPath;

    private KeyStore caKeyStore;
    private KeyPair caKeyPair;
    private X509Certificate caCertificate;
    private final ConcurrentMap<String, KeyPair> hostKeyPairs = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, X509Certificate> hostCertificates = new ConcurrentHashMap<>();

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    public CertificateManager() throws Exception {
        // Store CA in user home directory
        this.caDir = Path.of(System.getProperty("user.home"), ".wagyu");
        this.caFilePath = caDir.resolve("wagyu-ca.p12");
        this.caCertPath = caDir.resolve("wagyu-ca-cert.pem");
        Files.createDirectories(caDir);

        initializeCA();
    }

    private void initializeCA() throws Exception {
        if (Files.exists(caFilePath)) {
            // Load existing CA from disk
            loadCA();
            logger.info("Loaded existing CA certificate from {}", caFilePath);
        } else {
            // Generate new CA and persist
            generateNewCA();
            saveCA();
            exportCACert();
            logger.info("Generated and saved new CA certificate to {}", caFilePath);
        }
    }

    private void loadCA() throws Exception {
        caKeyStore = KeyStore.getInstance("PKCS12", "BC");
        try (FileInputStream fis = new FileInputStream(caFilePath.toFile())) {
            caKeyStore.load(fis, CA_PASSWORD.toCharArray());
        }
        PrivateKey privateKey = (PrivateKey) caKeyStore.getKey(CA_ALIAS, CA_PASSWORD.toCharArray());
        caCertificate = (X509Certificate) caKeyStore.getCertificate(CA_ALIAS);
        PublicKey publicKey = caCertificate.getPublicKey();
        caKeyPair = new KeyPair(publicKey, privateKey);
    }

    private void generateNewCA() throws Exception {
        caKeyStore = KeyStore.getInstance("PKCS12", "BC");
        caKeyStore.load(null, CA_PASSWORD.toCharArray());

        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
        keyGen.initialize(2048, new SecureRandom());
        caKeyPair = keyGen.generateKeyPair();

        X500Principal principal = new X500Principal("CN=Wagyu Suite CA, O=Wagyu Suite, C=US");

        // Build CA cert with BasicConstraints
        X509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(
                new X500Name(principal.getName()),
                BigInteger.valueOf(System.currentTimeMillis()),
                new Date(System.currentTimeMillis() - 365L * 24 * 60 * 60 * 1000),
                new Date(System.currentTimeMillis() + 10L * 365 * 24 * 60 * 60 * 1000),
                new X500Name(principal.getName()),
                caKeyPair.getPublic()
        );
        builder.addExtension(Extension.basicConstraints, true, new BasicConstraints(true));
        
        // CA Key Usage
        builder.addExtension(Extension.keyUsage, true, new org.bouncycastle.asn1.x509.KeyUsage(
                org.bouncycastle.asn1.x509.KeyUsage.keyCertSign | org.bouncycastle.asn1.x509.KeyUsage.cRLSign));

        ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA")
                .setProvider("BC")
                .build(caKeyPair.getPrivate());

        X509CertificateHolder holder = builder.build(signer);
        caCertificate = new JcaX509CertificateConverter()
                .setProvider("BC")
                .getCertificate(holder);

        caKeyStore.setKeyEntry(CA_ALIAS, caKeyPair.getPrivate(), CA_PASSWORD.toCharArray(),
                new Certificate[]{caCertificate});
    }

    public void saveCA() throws Exception {
        try (FileOutputStream fos = new FileOutputStream(caFilePath.toFile())) {
            caKeyStore.store(fos, CA_PASSWORD.toCharArray());
            logger.info("CA certificate saved to {}", caFilePath);
        }
    }

    public void exportCACert() throws IOException, CertificateException {
        try (FileOutputStream fos = new FileOutputStream(caCertPath.toFile())) {
            fos.write(caCertificate.getEncoded());
            logger.info("CA certificate exported to {}", caCertPath);
        }
    }

    /**
     * Generates a per-host certificate signed by the CA, with SubjectAlternativeName (SAN).
     */
    public X509Certificate getCertificateForHost(String hostname) throws Exception {
        return hostCertificates.computeIfAbsent(hostname, host -> {
            try {
                KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
                keyGen.initialize(2048, new SecureRandom());
                KeyPair hostKeyPair = keyGen.generateKeyPair();
                hostKeyPairs.put(host, hostKeyPair);

                X500Principal subject = new X500Principal("CN=" + host);
                X509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(
                        new X500Name(caCertificate.getSubjectX500Principal().getName()),
                        BigInteger.valueOf(System.currentTimeMillis() + host.hashCode()),
                        new Date(System.currentTimeMillis() - 24 * 60 * 60 * 1000),
                        new Date(System.currentTimeMillis() + 365L * 24 * 60 * 60 * 1000),
                        new X500Name(subject.getName()),
                        hostKeyPair.getPublic()
                );

                // Add SubjectAlternativeName (SAN) — required by modern browsers
                GeneralNames subjectAltNames = new GeneralNames(
                        new GeneralName(GeneralName.dNSName, host)
                );
                builder.addExtension(Extension.subjectAlternativeName, false, subjectAltNames);

                // Add KeyUsage and ExtendedKeyUsage
                builder.addExtension(Extension.keyUsage, true, new org.bouncycastle.asn1.x509.KeyUsage(
                        org.bouncycastle.asn1.x509.KeyUsage.digitalSignature | org.bouncycastle.asn1.x509.KeyUsage.keyEncipherment));
                builder.addExtension(Extension.extendedKeyUsage, false, new org.bouncycastle.asn1.x509.ExtendedKeyUsage(
                        org.bouncycastle.asn1.x509.KeyPurposeId.id_kp_serverAuth));

                ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA")
                        .setProvider("BC")
                        .build(caKeyPair.getPrivate());

                X509CertificateHolder holder = builder.build(signer);
                return new JcaX509CertificateConverter()
                        .setProvider("BC")
                        .getCertificate(holder);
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

    public KeyStore getCaKeyStore() {
        return caKeyStore;
    }

    public String getCaPassword() {
        return CA_PASSWORD;
    }

    public Path getCaCertPath() {
        return caCertPath;
    }
}
