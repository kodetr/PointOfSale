/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package Main;

import backup.BackupDatabase;
import com.smattme.MysqlExportService;
import java.awt.Desktop;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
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
import java.security.SecureRandom;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;

/**
 *
 * @author labtanwir
 */
public class Form_Backup_Pemilik extends javax.swing.JPanel {

    String pathURLRestore;
    String pathURLLokasiSave;

    String HOST = "localhost";
    String PORT = "8889";
    String DB = "PointOfSale";
    String USERNAME = "root";
    String PASSWORD = "root";
//    String folderParth = pathURLLokasiSave + "/";
    String base64IV = "irF7x7eSyLEO1/rXLzVYfg==";

    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int DATA_LENGTH = 20;
    private static SecureRandom random = new SecureRandom();

    /**
     * Creates new form Form_Backup_Pemilik
     */
    public Form_Backup_Pemilik() {
        initComponents();
    }

    public static void openFolder(String folderPath) {
        // Buat objek File dari path folder
        File folder = new File(folderPath);

        // Periksa apakah Desktop API didukung
        if (!Desktop.isDesktopSupported()) {
            System.err.println("Desktop tidak didukung pada sistem ini.");
            return;
        }

        // Dapatkan instance Desktop
        Desktop desktop = Desktop.getDesktop();

        // Periksa apakah folder ada dan merupakan direktori
        if (folder.exists() && folder.isDirectory()) {
            try {
                // Buka folder
                desktop.open(folder);
                System.out.println("Folder berhasil dibuka: " + folderPath);
            } catch (IOException e) {
                System.err.println("Gagal membuka folder: " + e.getMessage());
            }
        } else {
            System.err.println("Folder tidak ditemukan atau bukan direktori: " + folderPath);
        }
    }

    private void backupDatabase() {
        List<String> command = new ArrayList<>();

        // Sesuaikan path mysqldump berdasarkan sistem operasi Anda
        if (System.getProperty("os.name").toLowerCase().contains("win")) {
            command.add("C:/MAMP/bin/mysql/bin/mysqldump.exe");
        } else {
            command.add("/Applications/MAMP/Library/bin/mysqldump");
        }

        command.add("-u" + USERNAME);
        command.add("-p" + PASSWORD);
        command.add(DB);
        command.add("-r");
        command.add(pathURLLokasiSave + "/backup.sql");

        ProcessBuilder pb = new ProcessBuilder(command);

        try {
            Process process = pb.start();

            // Menangkap output dan error dari proses
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(line);
            }

            BufferedReader errorReader = new BufferedReader(new InputStreamReader(process.getErrorStream()));
            while ((line = errorReader.readLine()) != null) {
                System.err.println(line);
            }

            int processComplete = process.waitFor();
            if (processComplete == 0) {
                txtSaveFolder.setText(pathURLLokasiSave + "/backup.sql");
                encrypted();
            } else {
                JOptionPane.showMessageDialog(null, "Database gagal di backup");
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Database gagal di backup");
        }
    }

    public static void restoreDatabase(String sqlFilePath, String database, String user, String password) throws InterruptedException {
        try {
            // Path ke executable mysql
            // Absolute path to the MySQL executable in MAMP
            String mysqlPath = "/Applications/MAMP/Library/bin/mysql";

            String[] execudecmd = new String[]{mysqlPath, "--user=" + user, "--password=" + password, database, "-e", " source " + sqlFilePath};

            Process runtimeprocess = Runtime.getRuntime().exec(execudecmd);
            int processcomplete = runtimeprocess.waitFor();

            if (processcomplete == 0) {
                JOptionPane.showMessageDialog(null, "Database berhasil di Restore");

            } else {
                JOptionPane.showMessageDialog(null, "Database gagal di Restore");

            }
        } catch (IOException ex) {
            Logger.getLogger(Form_Backup_Pemilik.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    public static boolean isValidInput(String input) {
        // Memeriksa apakah panjang input minimal 16 karakter
        return input != null && input.length() >= 16;
    }

    private void encrypted() {
        try {
//            KeyPairGenerator keyPairGen = KeyPairGenerator.getInstance("DH");
//            keyPairGen.initialize(2048);

            KeyPair keyPairA = generateKeyPair();
            KeyPair keyPairB = generateKeyPair();

            saveKeyPair(keyPairA, tfKeyA.getText().trim());
            saveKeyPair(keyPairB, tfKeyB.getText().trim());

            // Load key pairs from files
            KeyPair loadedKeyPairA = loadKeyPair(tfKeyA.getText().trim());
            KeyPair loadedKeyPairB = loadKeyPair(tfKeyB.getText().trim());

            // Generate shared secret keys
            SecretKey sharedSecretA = generateSharedSecret(loadedKeyPairA.getPrivate(), loadedKeyPairB.getPublic());
            SecretKey sharedSecretB = generateSharedSecret(loadedKeyPairB.getPrivate(), loadedKeyPairA.getPublic());

            // Ensure the shared secrets are the same
            if (!Arrays.equals(sharedSecretA.getEncoded(), sharedSecretB.getEncoded())) {
                throw new Exception("Shared secrets do not match.");
            }

            // Files to encrypt and decrypt
            String inputFile = pathURLLokasiSave + "/backup.sql";
            String encryptedFile = pathURLLokasiSave + "/encrypted.sql";

            // Manually specified IV for decryption
            byte[] iv = Base64.getDecoder().decode(base64IV);

            // Encrypt the file
            encryptFile(inputFile, encryptedFile, sharedSecretA, iv);

            JOptionPane.showMessageDialog(null, "Database berhasil di backup");

        } catch (Exception ex) {
            Logger.getLogger(Form_Backup_Pemilik.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(null, ex);
        }
    }

    private void decrypted() {
        try {
            KeyPairGenerator keyPairGen = KeyPairGenerator.getInstance("DH");
            keyPairGen.initialize(2048);

            // Load key pairs from files
            KeyPair loadedKeyPairA = loadKeyPair("" + tfKeyARestore.getText().trim());
            KeyPair loadedKeyPairB = loadKeyPair("" + tfKeyBRestore.getText().trim());

            // Generate shared secret keys
            SecretKey sharedSecretA = generateSharedSecret(loadedKeyPairA.getPrivate(), loadedKeyPairB.getPublic());
            SecretKey sharedSecretB = generateSharedSecret(loadedKeyPairB.getPrivate(), loadedKeyPairA.getPublic());

            // Ensure the shared secrets are the same
            if (!Arrays.equals(sharedSecretA.getEncoded(), sharedSecretB.getEncoded())) {
                throw new Exception("Shared secrets do not match.");
            }

            // Files to encrypt and decrypt
            String encryptedFile = pathURLRestore;
            String decryptedFile = pathURLLokasiSave + "/pathURLLokasiSavedecrypted.sql";

            // Manually specified IV for decryption
            byte[] iv = Base64.getDecoder().decode(base64IV);

            // Decrypt the file
            decryptFile(encryptedFile, decryptedFile, sharedSecretB, iv);

            JOptionPane.showMessageDialog(null, "Database berhasil di restore");
        } catch (Exception ex) {
            Logger.getLogger(Form_Backup_Pemilik.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(null, "Key salah");
        }

    }

    public static String generateRandom(int length) {
        StringBuilder charData = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            int index = random.nextInt(CHARACTERS.length());
            charData.append(CHARACTERS.charAt(index));
        }
        return charData.toString();
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel2 = new javax.swing.JLabel();
        jTabbedPane1 = new javax.swing.JTabbedPane();
        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        jButton1 = new javax.swing.JButton();
        txtLocation = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        tfKeyA = new javax.swing.JTextField();
        tfKeyB = new javax.swing.JTextField();
        jLabel4 = new javax.swing.JLabel();
        txtSaveFolder = new javax.swing.JTextField();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jButton2 = new javax.swing.JButton();
        jButton5 = new javax.swing.JButton();
        jLabel12 = new javax.swing.JLabel();
        txtLokasiSave = new javax.swing.JLabel();
        jButton6 = new javax.swing.JButton();
        jButton7 = new javax.swing.JButton();
        jButton8 = new javax.swing.JButton();
        jButton9 = new javax.swing.JButton();
        jPanel2 = new javax.swing.JPanel();
        jButton3 = new javax.swing.JButton();
        jLabel7 = new javax.swing.JLabel();
        txtLokasiDatabase = new javax.swing.JLabel();
        jButton4 = new javax.swing.JButton();
        jLabel8 = new javax.swing.JLabel();
        tfKeyARestore = new javax.swing.JTextField();
        jLabel9 = new javax.swing.JLabel();
        jLabel10 = new javax.swing.JLabel();
        tfKeyBRestore = new javax.swing.JTextField();
        jLabel11 = new javax.swing.JLabel();
        jButton10 = new javax.swing.JButton();
        jButton11 = new javax.swing.JButton();

        setBackground(new java.awt.Color(210, 218, 255));

        jLabel2.setFont(new java.awt.Font("SansSerif", 1, 24)); // NOI18N
        jLabel2.setText("Backup & Restore");

        jTabbedPane1.setBackground(new java.awt.Color(210, 218, 255));

        jPanel1.setBackground(new java.awt.Color(210, 218, 255));

        jLabel1.setText("Lokasi Save ");

        jButton1.setFont(new java.awt.Font("Helvetica Neue", 1, 18)); // NOI18N
        jButton1.setText("Backup");
        jButton1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton1ActionPerformed(evt);
            }
        });

        jLabel3.setText("Key A");

        jLabel4.setText("Key B");

        jLabel5.setForeground(new java.awt.Color(255, 51, 102));
        jLabel5.setText("Minimal 16 key");

        jLabel6.setForeground(new java.awt.Color(255, 51, 102));
        jLabel6.setText("Minimal 16 key");

        jButton2.setText("Open Folder");
        jButton2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton2ActionPerformed(evt);
            }
        });

        jButton5.setText("Open Lokasi Penyimpanan");
        jButton5.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton5ActionPerformed(evt);
            }
        });

        jLabel12.setText("Lokasi Save Database ");

        jButton6.setText("Gen Key A");
        jButton6.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton6ActionPerformed(evt);
            }
        });

        jButton7.setText("Gen Key B");
        jButton7.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton7ActionPerformed(evt);
            }
        });

        jButton8.setText("Copy Key A");
        jButton8.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton8ActionPerformed(evt);
            }
        });

        jButton9.setText("Copy Key B");
        jButton9.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton9ActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(jButton1, javax.swing.GroupLayout.PREFERRED_SIZE, 229, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                            .addComponent(jLabel3)
                                            .addGap(55, 55, 55)
                                            .addComponent(tfKeyA, javax.swing.GroupLayout.PREFERRED_SIZE, 228, javax.swing.GroupLayout.PREFERRED_SIZE))
                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                            .addComponent(jLabel4)
                                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                            .addComponent(tfKeyB, javax.swing.GroupLayout.PREFERRED_SIZE, 228, javax.swing.GroupLayout.PREFERRED_SIZE))))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(jPanel1Layout.createSequentialGroup()
                                        .addComponent(jLabel6)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jButton7)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jButton9))
                                    .addGroup(jPanel1Layout.createSequentialGroup()
                                        .addComponent(jLabel5)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jButton6)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jButton8))))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel1)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(txtSaveFolder, javax.swing.GroupLayout.PREFERRED_SIZE, 443, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(jButton2)))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(txtLocation, javax.swing.GroupLayout.PREFERRED_SIZE, 604, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(jButton5)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(jLabel12)
                        .addGap(18, 18, 18)
                        .addComponent(txtLokasiSave, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGap(520, 520, 520)))
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(24, 24, 24)
                .addComponent(jButton5)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel12, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(txtLokasiSave, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(tfKeyA, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(jLabel5)
                                .addComponent(jButton6)
                                .addComponent(jButton8))
                            .addComponent(jLabel3))
                        .addGap(12, 12, 12)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(tfKeyB, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(jLabel6)
                                .addComponent(jButton7)
                                .addComponent(jButton9))
                            .addComponent(jLabel4))
                        .addGap(18, 18, 18)
                        .addComponent(jButton1, javax.swing.GroupLayout.PREFERRED_SIZE, 99, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(35, 35, 35)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel1)
                            .addComponent(txtSaveFolder, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jButton2)))
                    .addComponent(txtLocation, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 17, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(96, 96, 96))
        );

        jTabbedPane1.addTab("Backup", jPanel1);

        jPanel2.setBackground(new java.awt.Color(210, 218, 255));

        jButton3.setFont(new java.awt.Font("Helvetica Neue", 1, 18)); // NOI18N
        jButton3.setText("Restore");
        jButton3.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton3ActionPerformed(evt);
            }
        });

        jLabel7.setText("Lokasi Database ");

        jButton4.setText("Open FIle SQL");
        jButton4.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton4ActionPerformed(evt);
            }
        });

        jLabel8.setText("Key A");

        jLabel9.setForeground(new java.awt.Color(255, 51, 102));
        jLabel9.setText("Minimal 16 key");

        jLabel10.setText("Key B");

        jLabel11.setForeground(new java.awt.Color(255, 51, 102));
        jLabel11.setText("Minimal 16 key");

        jButton10.setText("Paste Key A");
        jButton10.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton10ActionPerformed(evt);
            }
        });

        jButton11.setText("Paste Key B");
        jButton11.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton11ActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                            .addGroup(jPanel2Layout.createSequentialGroup()
                                .addComponent(jLabel8)
                                .addGap(55, 55, 55)
                                .addComponent(tfKeyARestore, javax.swing.GroupLayout.PREFERRED_SIZE, 228, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel2Layout.createSequentialGroup()
                                .addComponent(jLabel10)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jButton3, javax.swing.GroupLayout.PREFERRED_SIZE, 211, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(tfKeyBRestore, javax.swing.GroupLayout.PREFERRED_SIZE, 228, javax.swing.GroupLayout.PREFERRED_SIZE))))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel2Layout.createSequentialGroup()
                                .addComponent(jLabel9)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jButton10))
                            .addGroup(jPanel2Layout.createSequentialGroup()
                                .addComponent(jLabel11)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jButton11))))
                    .addComponent(jButton4)
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addComponent(jLabel7)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(txtLokasiDatabase, javax.swing.GroupLayout.PREFERRED_SIZE, 529, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(90, Short.MAX_VALUE))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                .addGap(29, 29, 29)
                .addComponent(jButton4)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel7, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addComponent(txtLokasiDatabase, javax.swing.GroupLayout.PREFERRED_SIZE, 17, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addGap(18, 18, 18)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(tfKeyARestore, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jLabel9)
                        .addComponent(jButton10))
                    .addComponent(jLabel8))
                .addGap(12, 12, 12)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(tfKeyBRestore, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jLabel11)
                        .addComponent(jButton11))
                    .addComponent(jLabel10))
                .addGap(18, 18, 18)
                .addComponent(jButton3, javax.swing.GroupLayout.PREFERRED_SIZE, 104, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(201, 201, 201))
        );

        jTabbedPane1.addTab("Restore", jPanel2);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(22, 22, 22)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jTabbedPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 733, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel2))
                .addContainerGap(19, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(22, 22, 22)
                .addComponent(jLabel2)
                .addGap(18, 18, 18)
                .addComponent(jTabbedPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 458, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(18, Short.MAX_VALUE))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed

        if (pathURLLokasiSave != null) {
            // Validasi panjang input
            if (isValidInput(tfKeyA.getText()) && isValidInput(tfKeyB.getText())) {
                backupDatabase();
            } else {
                JOptionPane.showMessageDialog(null, "Inputan Key A dan Key B minimal 16 karakter");
            }
        } else {
            JOptionPane.showMessageDialog(null, "Lokasi penyimpanan belum dimasukan");
        }

    }//GEN-LAST:event_jButton1ActionPerformed

    private void jButton2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton2ActionPerformed
        if (pathURLLokasiSave != null) {
            openFolder(pathURLLokasiSave + '/');
        } else {
            JOptionPane.showMessageDialog(null, "Lokasi penyimpanan belum dimasukan");
        }
    }//GEN-LAST:event_jButton2ActionPerformed

    private void jButton3ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton3ActionPerformed

        if (pathURLRestore != null) {
            if (isValidInput(tfKeyARestore.getText()) && isValidInput(tfKeyBRestore.getText())) {
                try {
                    restoreDatabase(pathURLRestore, DB, USERNAME, PASSWORD);
                } catch (InterruptedException ex) {
                    Logger.getLogger(Form_Backup_Pemilik.class.getName()).log(Level.SEVERE, null, ex);
                }
            } else {
                JOptionPane.showMessageDialog(null, "Inputan Key A dan Key B minimal 16 karakter");
            }
        } else {
            JOptionPane.showMessageDialog(null, "File Database belum dimasukan");
        }

    }//GEN-LAST:event_jButton3ActionPerformed

    private void jButton4ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton4ActionPerformed
        // TODO add your handling code here:
        JFileChooser fileChooser = new JFileChooser();
        int result = fileChooser.showOpenDialog(Form_Backup_Pemilik.this);

        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
//            nameFile = removeExtension(selectedFile.getName());
//            pathURLRestore = selectedFile.getParent();
            pathURLRestore = selectedFile.getAbsolutePath();
            txtLokasiDatabase.setText(pathURLRestore);
        }
    }//GEN-LAST:event_jButton4ActionPerformed

    private void jButton5ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton5ActionPerformed

        // TODO add your handling code here:
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        int result = fileChooser.showOpenDialog(Form_Backup_Pemilik.this);

        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            pathURLLokasiSave = selectedFile.getAbsolutePath();
            txtLokasiSave.setText(pathURLLokasiSave);
        }
    }//GEN-LAST:event_jButton5ActionPerformed

    private void jButton6ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton6ActionPerformed

        String keyA = generateRandom(DATA_LENGTH);
        tfKeyA.setText(keyA);

    }//GEN-LAST:event_jButton6ActionPerformed

    private void jButton7ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton7ActionPerformed
        String keyB = generateRandom(DATA_LENGTH);
        tfKeyB.setText(keyB);
    }//GEN-LAST:event_jButton7ActionPerformed

    private void jButton8ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton8ActionPerformed
        // TODO add your handling code here:
        if (!tfKeyA.getText().isEmpty()) {
            StringSelection stringSelection = new StringSelection(tfKeyA.getText());
            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            clipboard.setContents(stringSelection, null);
            JOptionPane.showMessageDialog(null, "Copy Key A ");
        } else {
            JOptionPane.showMessageDialog(null, "Inputan key A belum dimasukan");
        }
    }//GEN-LAST:event_jButton8ActionPerformed

    private void jButton9ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton9ActionPerformed
        // TODO add your handling code here:
        if (!tfKeyB.getText().isEmpty()) {
            StringSelection stringSelection = new StringSelection(tfKeyB.getText());
            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            clipboard.setContents(stringSelection, null);
            JOptionPane.showMessageDialog(null, "Copy Key B ");
        } else {
            JOptionPane.showMessageDialog(null, "Inputan key B belum dimasukan");
        }
    }//GEN-LAST:event_jButton9ActionPerformed

    private void jButton10ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton10ActionPerformed
        // TODO add your handling code here:
        Clipboard c = Toolkit.getDefaultToolkit().getSystemClipboard();
        Transferable t = c.getContents(this);
        if (t == null) {
            return;
        }
        try {
            tfKeyARestore.setText((String) t.getTransferData(DataFlavor.stringFlavor));
        } catch (Exception e) {
            e.printStackTrace();
        }//try

    }//GEN-LAST:event_jButton10ActionPerformed

    private void jButton11ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton11ActionPerformed
        // TODO add your handling code here:
        Clipboard c = Toolkit.getDefaultToolkit().getSystemClipboard();
        Transferable t = c.getContents(this);
        if (t == null) {
            return;
        }
        try {
            tfKeyBRestore.setText((String) t.getTransferData(DataFlavor.stringFlavor));
        } catch (Exception e) {
            e.printStackTrace();
        }//try
    }//GEN-LAST:event_jButton11ActionPerformed

    public static KeyPair generateKeyPair() throws NoSuchAlgorithmException {
        KeyPairGenerator keyPairGen = KeyPairGenerator.getInstance("DH");
        keyPairGen.initialize(2048);
        return keyPairGen.generateKeyPair();
    }

    public static SecretKey generateSharedSecret(PrivateKey privateKey, PublicKey publicKey)
            throws NoSuchAlgorithmException, InvalidKeyException {
        KeyAgreement keyAgree = KeyAgreement.getInstance("DH");
        keyAgree.init(privateKey);
        keyAgree.doPhase(publicKey, true);
        byte[] sharedSecret = keyAgree.generateSecret();
        MessageDigest hash = MessageDigest.getInstance("SHA-256");
        byte[] sharedSecretHash = hash.digest(sharedSecret);
        return new SecretKeySpec(sharedSecretHash, 0, 16, "AES");
    }

    public static void encryptFile(String inputFile, String outputFile, SecretKey key)
            throws Exception {
        byte[] fileContent = Files.readAllBytes(Paths.get(inputFile));

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        byte[] iv = new byte[16];
        SecureRandom random = new SecureRandom();
        random.nextBytes(iv);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        cipher.init(Cipher.ENCRYPT_MODE, key, ivSpec);
        byte[] encryptedBytes = cipher.doFinal(fileContent);

        try (BufferedOutputStream outputStream = new BufferedOutputStream(new FileOutputStream(outputFile))) {
            outputStream.write(iv);
            outputStream.write(encryptedBytes);
        }
        System.out.println("File encrypted successfully. IV used: " + Base64.getEncoder().encodeToString(iv));

    }

    public static void decryptFile(String inputFile, String outputFile, SecretKey key)
            throws Exception {
        byte[] fileContent = Files.readAllBytes(Paths.get(inputFile));
        System.out.println("File content length: " + fileContent.length);

        IvParameterSpec ivSpec = new IvParameterSpec(Arrays.copyOfRange(fileContent, 0, 16));
        byte[] encryptedData = Arrays.copyOfRange(fileContent, 16, fileContent.length);
        System.out.println("IV: " + Base64.getEncoder().encodeToString(ivSpec.getIV()));
        System.out.println("Encrypted data length: " + encryptedData.length);

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, key, ivSpec);

        byte[] decryptedBytes = cipher.doFinal(encryptedData);
        System.out.println("Decrypted bytes length: " + decryptedBytes.length);

        try (BufferedOutputStream outputStream = new BufferedOutputStream(new FileOutputStream(outputFile))) {
            outputStream.write(decryptedBytes);
        }

        System.out.println("File decrypted successfully.");

    }

    public static void encryptFile(String inputFile, String outputFile, SecretKey key, byte[] iv)
            throws Exception {
        byte[] fileContent = Files.readAllBytes(Paths.get(inputFile));

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        cipher.init(Cipher.ENCRYPT_MODE, key, ivSpec);
        byte[] encryptedBytes = cipher.doFinal(fileContent);

        try (BufferedOutputStream outputStream = new BufferedOutputStream(new FileOutputStream(outputFile))) {
            outputStream.write(iv); // Write IV at the beginning of the file
            outputStream.write(encryptedBytes);
        }
        System.out.println("File encrypted successfully. IV used: " + Base64.getEncoder().encodeToString(iv));
    }

    public static void decryptFile(String inputFile, String outputFile, SecretKey key, byte[] iv)
            throws Exception {
        byte[] fileContent = Files.readAllBytes(Paths.get(inputFile));
        System.out.println("File content length: " + fileContent.length);

        IvParameterSpec ivSpec = new IvParameterSpec(iv);
        byte[] encryptedData = Arrays.copyOfRange(fileContent, 16, fileContent.length);
        System.out.println("IV: " + Base64.getEncoder().encodeToString(ivSpec.getIV()));
        System.out.println("Encrypted data length: " + encryptedData.length);

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, key, ivSpec);

        byte[] decryptedBytes = cipher.doFinal(encryptedData);
        System.out.println("Decrypted bytes length: " + decryptedBytes.length);

        try (BufferedOutputStream outputStream = new BufferedOutputStream(new FileOutputStream(outputFile))) {
            outputStream.write(decryptedBytes);
        }

        System.out.println("File decrypted successfully.");
    }

    public static void saveKeyPair(KeyPair keyPair, String prefix) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(prefix + "_public.key")) {
            fos.write(keyPair.getPublic().getEncoded());
        }
        try (FileOutputStream fos = new FileOutputStream(prefix + "_private.key")) {
            fos.write(keyPair.getPrivate().getEncoded());
        }
    }

    public static KeyPair loadKeyPair(String prefix) throws Exception {
        byte[] publicKeyBytes = Files.readAllBytes(Paths.get(prefix + "_public.key"));
        byte[] privateKeyBytes = Files.readAllBytes(Paths.get(prefix + "_private.key"));

        KeyFactory keyFactory = KeyFactory.getInstance("DH");
        PublicKey publicKey = keyFactory.generatePublic(new X509EncodedKeySpec(publicKeyBytes));
        PrivateKey privateKey = keyFactory.generatePrivate(new PKCS8EncodedKeySpec(privateKeyBytes));

        return new KeyPair(publicKey, privateKey);
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton10;
    private javax.swing.JButton jButton11;
    private javax.swing.JButton jButton2;
    private javax.swing.JButton jButton3;
    private javax.swing.JButton jButton4;
    private javax.swing.JButton jButton5;
    private javax.swing.JButton jButton6;
    private javax.swing.JButton jButton7;
    private javax.swing.JButton jButton8;
    private javax.swing.JButton jButton9;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JTabbedPane jTabbedPane1;
    private javax.swing.JTextField tfKeyA;
    private javax.swing.JTextField tfKeyARestore;
    private javax.swing.JTextField tfKeyB;
    private javax.swing.JTextField tfKeyBRestore;
    private javax.swing.JLabel txtLocation;
    private javax.swing.JLabel txtLokasiDatabase;
    private javax.swing.JLabel txtLokasiSave;
    private javax.swing.JTextField txtSaveFolder;
    // End of variables declaration//GEN-END:variables
}
