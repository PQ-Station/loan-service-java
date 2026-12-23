package fixtures.loan.crypto;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** AES-256-GCM for fields at rest, HMAC-SHA256 for record integrity. */
public final class CryptoService {
    public static final String MASTER_KEY_ENV = "LOAN_MASTER_KEY";

    private static final String CIPHER = "AES/GCM/NoPadding";
    private static final String MAC = "HmacSHA256";
    private static final int MASTER_KEY_BYTES = 32;
    /** 96-bit nonce is the size GCM is specified for. */
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKey encKey;
    private final SecretKey macKey;
    private final SecureRandom random = new SecureRandom();

    public CryptoService(byte[] masterKey) {
        if (masterKey.length != MASTER_KEY_BYTES) {
            throw new IllegalArgumentException("master key must be " + MASTER_KEY_BYTES + " bytes");
        }
        this.encKey = new SecretKeySpec(derive(masterKey, "enc"), "AES");
        this.macKey = new SecretKeySpec(derive(masterKey, "mac"), MAC);
    }

    /** Reads a base64 key from the environment; without one, uses a throwaway key (data lost on restart). */
    public static CryptoService fromEnv() {
        String b64 = System.getenv(MASTER_KEY_ENV);
        if (b64 != null && !b64.isBlank()) {
            return new CryptoService(Base64.getDecoder().decode(b64.trim()));
        }
        byte[] key = new byte[MASTER_KEY_BYTES];
        new SecureRandom().nextBytes(key);
        return new CryptoService(key);
    }

    public String encrypt(String plain) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher c = Cipher.getInstance(CIPHER);
            c.init(Cipher.ENCRYPT_MODE, encKey, new GCMParameterSpec(TAG_BITS, iv));
            byte[] ct = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] out = new byte[IV_BYTES + ct.length];
            System.arraycopy(iv, 0, out, 0, IV_BYTES);
            System.arraycopy(ct, 0, out, IV_BYTES, ct.length);
            return Base64.getEncoder().encodeToString(out);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("encrypt failed", e);
        }
    }

    public String decrypt(String encoded) {
        try {
            byte[] in = Base64.getDecoder().decode(encoded);
            Cipher c = Cipher.getInstance(CIPHER);
            c.init(Cipher.DECRYPT_MODE, encKey, new GCMParameterSpec(TAG_BITS, in, 0, IV_BYTES));
            return new String(c.doFinal(in, IV_BYTES, in.length - IV_BYTES), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("decrypt failed (wrong key or tampered data)", e);
        }
    }

    public String sign(String payload) {
        return Base64.getEncoder().encodeToString(hmac(macKey, payload.getBytes(StandardCharsets.UTF_8)));
    }

    public boolean verify(String payload, String tag) {
        byte[] expected = hmac(macKey, payload.getBytes(StandardCharsets.UTF_8));
        byte[] actual;
        try {
            actual = Base64.getDecoder().decode(tag);
        } catch (IllegalArgumentException e) {
            return false;
        }
        return MessageDigest.isEqual(expected, actual);
    }

    private static byte[] derive(byte[] master, String label) {
        return hmac(new SecretKeySpec(master, MAC), label.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] hmac(SecretKey key, byte[] data) {
        try {
            Mac mac = Mac.getInstance(MAC);
            mac.init(key);
            return mac.doFinal(data);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("hmac failed", e);
        }
    }
}
