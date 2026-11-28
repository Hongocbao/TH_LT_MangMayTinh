package quanlytaikhoan;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Phan 1: Lop ket noi co so du lieu (MyConnection) theo giao trinh CMP381 - Bai 1.
 * Ho tro ca MySQL va Microsoft SQL Server (bao gom Named Instance nhu MSI-Bao\SQLEXPRESS
 * va tuy chon Windows Authentication / SQL Server Authentication).
 */
public class MyConnection {

    private static final String CONFIG_FILE_PATH = "config/db.properties";

    private static String dbType = "sqlserver";
    private static String host = "MSI-Bao\\SQLEXPRESS";
    private static String port = "";
    private static String dbName = "quanlytaikhoan";
    private static String user = "sa";
    private static String password = "";
    private static boolean integratedSecurity = false;

    // Ghi de tuy chinh danh cho kiem thu tu dong (Unit Test)
    private static String customJdbcUrl = null;
    private static String customDriverClass = null;

    private String lastError = "";

    static {
        loadConfig();
    }

    public static synchronized void loadConfig() {
        File configFile = new File(CONFIG_FILE_PATH);
        if (!configFile.exists()) {
            return;
        }
        Properties props = new Properties();
        try (InputStreamReader reader = new InputStreamReader(
                new FileInputStream(configFile), StandardCharsets.UTF_8)) {
            props.load(reader);
            dbType = props.getProperty("db.type", "sqlserver").trim().toLowerCase();
            host = props.getProperty("db.host", "MSI-Bao\\SQLEXPRESS").trim();
            port = props.getProperty("db.port", "mysql".equals(dbType) ? "3306" : "").trim();
            dbName = props.getProperty("db.name", "quanlytaikhoan").trim();
            user = props.getProperty("db.user", "mysql".equals(dbType) ? "root" : "sa").trim();
            password = props.getProperty("db.password", "");
            integratedSecurity = Boolean.parseBoolean(props.getProperty("db.integratedSecurity", "false").trim());
        } catch (IOException e) {
            System.err.println("Khong the doc file cau hinh " + CONFIG_FILE_PATH + ": " + e.getMessage());
        }
    }

    public static synchronized void updateConfig(
            String type, String newHost, String newPort,
            String newDbName, String newUser, String newPassword, boolean saveToFile) throws IOException {
        updateConfig(type, newHost, newPort, newDbName, newUser, newPassword, false, saveToFile);
    }

    public static synchronized void updateConfig(
            String type, String newHost, String newPort,
            String newDbName, String newUser, String newPassword,
            boolean useIntegratedSecurity, boolean saveToFile) throws IOException {
        customJdbcUrl = null;
        customDriverClass = null;
        dbType = type.trim().toLowerCase();
        host = newHost.trim();
        port = newPort == null ? "" : newPort.trim();
        dbName = newDbName.trim();
        user = newUser == null ? "" : newUser.trim();
        password = newPassword == null ? "" : newPassword;
        integratedSecurity = "sqlserver".equalsIgnoreCase(dbType) && useIntegratedSecurity;

        if (saveToFile) {
            File configFile = new File(CONFIG_FILE_PATH);
            File parent = configFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            Properties props = new Properties();
            props.setProperty("db.type", dbType);
            props.setProperty("db.host", host);
            props.setProperty("db.port", port);
            props.setProperty("db.name", dbName);
            props.setProperty("db.user", user);
            props.setProperty("db.password", password);
            props.setProperty("db.integratedSecurity", String.valueOf(integratedSecurity));
            try (OutputStreamWriter writer = new OutputStreamWriter(
                    new FileOutputStream(configFile), StandardCharsets.UTF_8)) {
                props.store(writer, "Cau hinh ket noi CSDL cho CMP381 - Bai 1 (quanlytaikhoan)");
            }
        }
    }

    /**
     * Dung trong Unit Test (vi du H2 in-memory o che do MySQL).
     */
    public static synchronized void setCustomConnection(String driverClass, String jdbcUrl, String dbUser, String dbPassword) {
        customDriverClass = driverClass;
        customJdbcUrl = jdbcUrl;
        user = dbUser;
        password = dbPassword;
        integratedSecurity = false;
    }

    public static synchronized void clearCustomConnection() {
        customDriverClass = null;
        customJdbcUrl = null;
        loadConfig();
    }

    public static String getDbType() {
        return dbType;
    }

    public static String getHost() {
        return host;
    }

    public static String getPort() {
        return port;
    }

    public static String getDbName() {
        return dbName;
    }

    public static String getUser() {
        return user;
    }

    public static String getPassword() {
        return password;
    }

    public static boolean isIntegratedSecurity() {
        return integratedSecurity;
    }

    public static String buildJdbcUrl() {
        if (customJdbcUrl != null && !customJdbcUrl.isEmpty()) {
            return customJdbcUrl;
        }
        if ("sqlserver".equalsIgnoreCase(dbType)) {
            StringBuilder url = new StringBuilder("jdbc:sqlserver://");
            if (host.contains("\\")) {
                // Named instance (vi du: MSI-Bao\SQLEXPRESS)
                if (port != null && !port.isEmpty()) {
                    // Neu da khai bao cong tinh (vi du 1433), dung host:port de ket noi truc tiep
                    String serverOnly = host.substring(0, host.indexOf('\\'));
                    url.append(serverOnly).append(":").append(port);
                } else {
                    // De trong port de SQL Browser tu dong phan giai Named Instance
                    url.append(host);
                }
            } else {
                url.append(host);
                if (port != null && !port.isEmpty()) {
                    url.append(":").append(port);
                }
            }
            url.append(";databaseName=").append(dbName)
                    .append(";encrypt=true;trustServerCertificate=true;");
            if (integratedSecurity) {
                url.append("integratedSecurity=true;");
            }
            return url.toString();
        }
        // MySQL
        String mysqlPort = (port == null || port.isEmpty()) ? "3306" : port;
        return "jdbc:mysql://" + host + ":" + mysqlPort + "/" + dbName
                + "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC&useSSL=false&allowPublicKeyRetrieval=true";
    }

    public static String getDriverClassName() {
        if (customDriverClass != null && !customDriverClass.isEmpty()) {
            return customDriverClass;
        }
        if ("sqlserver".equalsIgnoreCase(dbType)) {
            return "com.microsoft.sqlserver.jdbc.SQLServerDriver";
        }
        return "com.mysql.cj.jdbc.Driver";
    }

    public String getLastError() {
        return lastError;
    }

    /**
     * Phuong thuc getConnection() dung ten theo giao trinh CMP381 Bai 1.
     */
    public Connection getConnection() {
        lastError = "";
        try {
            Class.forName(getDriverClassName());
            DriverManager.setLoginTimeout(5);
            String url = buildJdbcUrl();
            if ("sqlserver".equalsIgnoreCase(dbType) && integratedSecurity && customJdbcUrl == null) {
                return DriverManager.getConnection(url);
            }
            return DriverManager.getConnection(url, user, password);
        } catch (ClassNotFoundException ex) {
            lastError = "Không tìm thấy JDBC Driver (" + getDriverClassName() + "): " + ex.getMessage();
            return null;
        } catch (SQLException ex) {
            lastError = "Không thể kết nối CSDL (" + dbType.toUpperCase() + " - " + dbName + "): " + ex.getMessage();
            return null;
        } catch (UnsatisfiedLinkError ex) {
            lastError = "Thiếu thư viện mssql-jdbc_auth-*.x64.dll cho Windows Authentication (hãy bỏ vào thư mục Th_B1/lib hoặc chuyển sang dùng SQL Login): " + ex.getMessage();
            return null;
        }
    }

    /**
     * Kiem tra nhanh trang thai ket noi CSDL va tra ve thong bao ket qua.
     */
    public static String testConnection() {
        MyConnection myConn = new MyConnection();
        try (Connection con = myConn.getConnection()) {
            if (con != null && !con.isClosed()) {
                return "OK: Kết nối thành công tới " + getConnectionSummary();
            }
            return "LỖI: " + myConn.getLastError();
        } catch (SQLException ex) {
            return "LỖI: " + ex.getMessage();
        }
    }

    public static String getConnectionSummary() {
        if (customJdbcUrl != null) {
            return "Custom JDBC (" + customJdbcUrl + ")";
        }
        String endpoint = (port != null && !port.isEmpty()) ? (host + ":" + port) : host;
        String authInfo = ("sqlserver".equalsIgnoreCase(dbType) && integratedSecurity)
                ? "Windows Auth"
                : ("user: " + user);
        return dbType.toUpperCase() + " | " + endpoint + "/" + dbName + " (" + authInfo + ")";
    }

    /**
     * Cho phep chay truc tiep MyConnection.java trong NetBeans (Shift+F6) de kiem tra ket noi.
     */
    public static void main(String[] args) {
        System.out.println("JDBC URL: " + buildJdbcUrl());
        System.out.println(testConnection());
    }
}
