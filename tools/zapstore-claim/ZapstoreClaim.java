/*
 * ZapstoreClaim - produce the material for a NIP-C1 identity proof.
 *
 * The Zapstore catalog only accepts a release whose APK signing certificate
 * has an active claim naming the publishing pubkey. The claim is a kind 30509
 * event signed by that pubkey, carrying a signature made by the certificate's
 * private key over the proof message:
 *
 *   Verifying at <created_at> until <expiry> that I control the following
 *   Nostr public key: <pubkey hex>
 *
 * The catalog recomputes that message from the event's tags and checks the
 * signature against the certificate it reads out of the APK, so the wording,
 * the hashing and the encoding all have to match exactly.
 *
 * The keystore never leaves the machine that runs this: the file is read from
 * disk, the signature is made in memory and only the public material is
 * printed. The signature is verified against the certificate before it is
 * printed, so a broken run cannot publish a claim the catalog would reject.
 *
 * Usage:
 *   java ZapstoreClaim.java <keystore> <store password> <key password> \
 *        <alias> <pubkey hex> [expiry years]
 *
 * The password arguments are visible in the process list. The workflow that
 * runs this passes them through the environment and reads them from a file
 * instead, so nothing sensitive ends up in an argument list.
 */

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.cert.Certificate;
import java.util.Base64;
import java.util.Enumeration;

public final class ZapstoreClaim {

    private static final long YEAR_SECONDS = 365L * 24 * 60 * 60;

    public static void main(String[] args) throws Exception {
        if (args.length < 5) {
            System.err.println(
                    "usage: ZapstoreClaim <keystore> <store password file> <key password file> "
                            + "<alias> <pubkey hex> [expiry years]");
            System.exit(2);
        }
        Path keystorePath = Path.of(args[0]);
        char[] storePassword = readSecret(args[1]);
        char[] keyPassword = readSecret(args[2]);
        String alias = args[3];
        String pubkeyHex = args[4].trim().toLowerCase();
        long expiryYears = args.length > 5 ? Long.parseLong(args[5].trim()) : 2;

        if (!pubkeyHex.matches("[0-9a-f]{64}")) {
            System.err.println("the pubkey is not 64 hex characters: " + args[4]);
            System.exit(2);
        }

        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(keystorePath)) {
            keyStore.load(in, storePassword);
        }

        if (alias.isEmpty() || !keyStore.containsAlias(alias)) {
            System.err.println("the keystore has no alias '" + alias + "'");
            System.err.println("aliases: " + aliases(keyStore));
            System.exit(2);
        }

        PrivateKey privateKey = (PrivateKey) keyStore.getKey(alias, keyPassword);
        if (privateKey == null) {
            System.err.println("the alias '" + alias + "' has no private key");
            System.exit(2);
        }
        Certificate certificate = keyStore.getCertificate(alias);
        if (certificate == null) {
            System.err.println("the alias '" + alias + "' has no certificate");
            System.exit(2);
        }

        byte[] der = certificate.getEncoded();
        String certificateHash = hex(sha256(der));

        long createdAt = System.currentTimeMillis() / 1000L;
        long expiry = createdAt + expiryYears * YEAR_SECONDS;
        String message = String.format(
                "Verifying at %d until %d that I control the following Nostr public key: %s",
                createdAt, expiry, pubkeyHex);

        Signature signer = signatureFor(privateKey);
        signer.initSign(privateKey);
        signer.update(message.getBytes(StandardCharsets.UTF_8));
        byte[] signatureBytes = signer.sign();
        String signature = Base64.getEncoder().encodeToString(signatureBytes);

        // Self-check: the catalog verifies the signature against the
        // certificate, so verify it here before anything is published.
        Signature verifier = signatureFor(privateKey);
        verifier.initVerify(certificate.getPublicKey());
        verifier.update(message.getBytes(StandardCharsets.UTF_8));
        if (!verifier.verify(signatureBytes)) {
            System.err.println("the generated signature does not verify against the certificate");
            System.exit(1);
        }

        System.out.println("CERT_HASH=" + certificateHash);
        System.out.println("SIGNATURE=" + signature);
        System.out.println("CREATED_AT=" + createdAt);
        System.out.println("EXPIRY=" + expiry);
    }

    /** Reads a secret from a file so it never appears in a process argument. */
    private static char[] readSecret(String path) throws Exception {
        String value = Files.readString(Path.of(path)).trim();
        return value.toCharArray();
    }

    private static Signature signatureFor(PrivateKey key) throws Exception {
        String algorithm = key.getAlgorithm().toUpperCase();
        if (algorithm.contains("RSA")) {
            return Signature.getInstance("SHA256withRSA");
        }
        if (algorithm.contains("EC") || algorithm.contains("ECDSA")) {
            return Signature.getInstance("SHA256withECDSA");
        }
        throw new IllegalArgumentException("unsupported key type: " + key.getAlgorithm());
    }

    private static byte[] sha256(byte[] data) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(data);
    }

    private static String hex(byte[] data) {
        StringBuilder out = new StringBuilder(data.length * 2);
        for (byte b : data) {
            out.append(String.format("%02x", b));
        }
        return out.toString();
    }

    private static String aliases(KeyStore keyStore) throws Exception {
        StringBuilder names = new StringBuilder();
        Enumeration<String> aliases = keyStore.aliases();
        while (aliases.hasMoreElements()) {
            if (names.length() > 0) {
                names.append(", ");
            }
            names.append(aliases.nextElement());
        }
        return names.toString();
    }
}
