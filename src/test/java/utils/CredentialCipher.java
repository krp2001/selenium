package utils;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * Optional password encryption for the {@code Login} sheet.
 *
 * <p>A password stored in the sheet can be either plain text, or an AES-GCM
 * encrypted value prefixed with {@code enc:}. When it's encrypted, the framework
 * decrypts it at run time using a secret passphrase read from the
 * {@code NEU_CIPHER_KEY} environment variable (never stored in the project).
 *
 * <p>To encrypt your password, set {@code NEU_CIPHER_KEY} to a passphrase and run
 * {@code encrypt-password.bat "your-password"}; paste the {@code enc:...} output
 * into the Login sheet's Password cell.
 */
public final class CredentialCipher {

    private static final String PREFIX = "enc:";
    private static final String ENV_KEY = "NEU_CIPHER_KEY";
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_LENGTH = 12;

    private CredentialCipher() {
        // static utility
    }

    /** @return true if the value is an encrypted ({@code enc:}) password. */
    public static boolean isEncrypted(String value) {
        return value != null && value.startsWith(PREFIX);
    }

    /**
     * Returns the usable password: plain text is returned unchanged; an
     * {@code enc:} value is decrypted using {@code NEU_CIPHER_KEY}.
     */
    public static String resolve(String value) {
        if (!isEncrypted(value)) {
            return value;
        }
        String passphrase = System.getenv(ENV_KEY);
        if (passphrase == null || passphrase.isEmpty()) {
            throw new IllegalStateException("The password is encrypted but the " + ENV_KEY
                    + " environment variable is not set. Set it to your secret passphrase and re-run.");
        }
        return decrypt(value.substring(PREFIX.length()), passphrase);
    }

    /** Encrypts {@code plaintext} with {@code passphrase}, returning an {@code enc:} string. */
    public static String encrypt(String plaintext, String passphrase) {
        try {
            byte[] iv = new byte[IV_LENGTH];
            new SecureRandom().nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, keyFrom(passphrase), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);
            return PREFIX + Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            throw new RuntimeException("Failed to encrypt password: " + e.getMessage(), e);
        }
    }

    private static String decrypt(String base64, String passphrase) {
        try {
            byte[] combined = Base64.getDecoder().decode(base64);
            byte[] iv = Arrays.copyOfRange(combined, 0, IV_LENGTH);
            byte[] ciphertext = Arrays.copyOfRange(combined, IV_LENGTH, combined.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, keyFrom(passphrase), new GCMParameterSpec(GCM_TAG_BITS, iv));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Failed to decrypt the password (wrong " + ENV_KEY + "?): "
                    + e.getMessage(), e);
        }
    }

    private static SecretKeySpec keyFrom(String passphrase) throws Exception {
        byte[] key = MessageDigest.getInstance("SHA-256").digest(passphrase.getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(key, "AES");
    }

    /** CLI: {@code java utils.CredentialCipher <password>} prints the enc: value (uses NEU_CIPHER_KEY). */
    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: pass the password to encrypt as an argument (in quotes).");
            return;
        }
        String passphrase = System.getenv(ENV_KEY);
        if (passphrase == null || passphrase.isEmpty()) {
            System.out.println("Set the " + ENV_KEY + " environment variable to your secret passphrase first.");
            return;
        }
        System.out.println();
        System.out.println("Paste this into the Login sheet's Password cell:");
        System.out.println(encrypt(args[0], passphrase));
    }
}
