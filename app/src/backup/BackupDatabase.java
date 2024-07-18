package backup;

import com.smattme.MysqlExportService;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;

/**
 *
 * @author labtanwir
 */
public class BackupDatabase {

    public static void backupDatabase() {
        //required properties for exporting of db
        Properties properties = new Properties();
        properties.setProperty(MysqlExportService.DB_NAME, "PointOfSale");
        properties.setProperty(MysqlExportService.DB_USERNAME, "root");
        properties.setProperty(MysqlExportService.DB_PASSWORD, "root");
        properties.setProperty(MysqlExportService.JDBC_CONNECTION_STRING, "jdbc:mysql://localhost:8889/PointOfSale");
        properties.setProperty(MysqlExportService.TEMP_DIR, new File("/Users/labtanwir/Documents/").getPath());

        try {
            MysqlExportService mysqlExportService = new MysqlExportService(properties);

            try {
                mysqlExportService.export();
                File backupFile = mysqlExportService.getGeneratedZipFile();
                if (backupFile != null && backupFile.exists()) {
                    System.out.println("Backup successful! File location: " + backupFile.getAbsolutePath());
                } else {
                    System.out.println("Backup failed! No file generated.");
                }
                System.out.println("Backup successful!");
            } catch (ClassNotFoundException ex) {
                Logger.getLogger(BackupDatabase.class.getName()).log(Level.SEVERE, null, ex);
            }

            JOptionPane.showMessageDialog(null, "Database berhasil di backup");
        } catch (IOException | SQLException e) {
            e.printStackTrace();
            System.out.println("Backup failed!");
            JOptionPane.showMessageDialog(null, "Database gagal di backup");
        }

    }

}
