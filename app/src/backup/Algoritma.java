/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package backup;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 *
 * @author labtanwir
 */
public class Algoritma {
  
    public static final String ALGORITHM = "AES"; // Rijndael is the basis for AES
    private static final String TRANSFORMATION = "AES/CBC/PKCS5Padding";

    public static void encrypt(String inputFile, String outputFile, SecretKey key, IvParameterSpec iv) throws Exception {
        doCrypto(Cipher.ENCRYPT_MODE, inputFile, outputFile, key, iv);
    }

    public static void decrypt(String inputFile, String outputFile, SecretKey key, IvParameterSpec iv) throws Exception {
        doCrypto(Cipher.DECRYPT_MODE, inputFile, outputFile, key, iv);
    }

    private static void doCrypto(int cipherMode, String inputFile, String outputFile, SecretKey key, IvParameterSpec iv) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(cipherMode, key, iv);

        try (FileInputStream inputStream = new FileInputStream(inputFile); FileOutputStream outputStream = new FileOutputStream(outputFile)) {

            byte[] inputBytes = new byte[64];
            int bytesRead;
            while ((bytesRead = inputStream.read(inputBytes)) != -1) {
                byte[] outputBytes = cipher.update(inputBytes, 0, bytesRead);
                if (outputBytes != null) {
                    outputStream.write(outputBytes);
                }
            }
            byte[] outputBytes = cipher.doFinal();
            if (outputBytes != null) {
                outputStream.write(outputBytes);
            }
        }
    }

    public static void saveKeyAndIv(SecretKey key, IvParameterSpec iv, String keyFilePath, String ivFilePath) throws IOException {
        try (FileOutputStream keyOut = new FileOutputStream(keyFilePath); FileOutputStream ivOut = new FileOutputStream(ivFilePath)) {
            keyOut.write(Base64.getEncoder().encode(key.getEncoded()));
            ivOut.write(Base64.getEncoder().encode(iv.getIV()));
        }
    }

    public static SecretKey loadKey(String keyFilePath) throws Exception {
        byte[] keyBytes = readFile(keyFilePath);
        byte[] decodedKey = Base64.getDecoder().decode(keyBytes);
        return new javax.crypto.spec.SecretKeySpec(decodedKey, 0, decodedKey.length, ALGORITHM);
    }

    public static IvParameterSpec loadIv(String ivFilePath) throws Exception {
        byte[] ivBytes = readFile(ivFilePath);
        byte[] decodedIv = Base64.getDecoder().decode(ivBytes);
        return new IvParameterSpec(decodedIv);
    }

    private static byte[] readFile(String filePath) throws IOException {
        try (FileInputStream inputStream = new FileInputStream(filePath)) {
            return inputStream.readAllBytes();
        }
    }

    public static SecretKey generateSharedSecret(PrivateKey privateKey, PublicKey publicKey)
            throws NoSuchAlgorithmException, InvalidKeyException {
        KeyAgreement keyAgree = KeyAgreement.getInstance("DH");
        keyAgree.init(privateKey);
        keyAgree.doPhase(publicKey, true);
        byte[] sharedSecret = keyAgree.generateSecret();
        return new SecretKeySpec(sharedSecret, 0, 16, "AES");
    }
    
    public static KeyPair loadKeyPair(String prefix) throws Exception {
        byte[] publicKeyBytes = Files.readAllBytes(Paths.get(prefix + "_public.key"));
        byte[] privateKeyBytes = Files.readAllBytes(Paths.get(prefix + "_private.key"));

        KeyFactory keyFactory = KeyFactory.getInstance("DH");
        PublicKey publicKey = keyFactory.generatePublic(new X509EncodedKeySpec(publicKeyBytes));
        PrivateKey privateKey = keyFactory.generatePrivate(new PKCS8EncodedKeySpec(privateKeyBytes));

        return new KeyPair(publicKey, privateKey);
    }
}
