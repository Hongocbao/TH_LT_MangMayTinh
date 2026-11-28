package quanlytaikhoan;

import java.sql.ResultSet;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phan 4: Kiem tra tu dong cac chuc nang ket noi CSDL, dang ky, dang nhap,
 * quan ly danh sach nguoi su dung va kiem tra quyen truy cap (Doc / Viet / Ca hai).
 * Su dung H2 in-memory o che do tuong thich MySQL de test doc lap khong phu thuoc server.
 */
public class DBAccessTest {

    @BeforeAll
    static void setupTestDatabase() {
        MyConnection.setCustomConnection(
                "org.h2.Driver",
                "jdbc:h2:mem:quanlytaikhoan;MODE=MySQL;DB_CLOSE_DELAY=-1",
                "sa",
                ""
        );

        try (DBAccess acc = new DBAccess()) {
            assertTrue(acc.isConnected(), "Phai ket noi duoc toi CSDL kiem thu");
            int res = acc.Update(
                    "CREATE TABLE IF NOT EXISTS taikhoan ("
                    + "username VARCHAR(50) PRIMARY KEY, "
                    + "password VARCHAR(100) NOT NULL, "
                    + "path VARCHAR(255) NOT NULL, "
                    + "per INT NOT NULL)"
            );
            assertNotEquals(-1, res, "Tao bang taikhoan phai thanh cong");
        }
    }

    @BeforeEach
    void cleanTable() {
        try (DBAccess acc = new DBAccess()) {
            acc.Update("DELETE FROM taikhoan");
        }
    }

    @AfterAll
    static void restoreConfig() {
        MyConnection.clearCustomConnection();
    }

    @Test
    void testRegisterAndLoginWithWindowsPath() {
        try (DBAccess acc = new DBAccess()) {
            User u = new User("nguyenvana", "pass123", "C:\\Users\\Public\\Documents", User.PERMISSION_FULL);
            assertTrue(acc.registerUser(u), "Dang ky user moi phai thanh cong");

            // Khong cho dang ky trung username
            assertFalse(acc.registerUser(u), "Khong duoc phep dang ky trung username");

            // Dang nhap dung
            User loggedIn = acc.login("nguyenvana", "pass123");
            assertNotNull(loggedIn, "Dang nhap voi thong tin dung phai thanh cong");
            assertEquals("nguyenvana", loggedIn.getUsername());
            assertEquals("C:\\Users\\Public\\Documents", loggedIn.getPath());
            assertEquals(User.PERMISSION_FULL, loggedIn.getPer());

            // Dang nhap sai mat khau
            assertNull(acc.login("nguyenvana", "wrongpass"), "Dang nhap sai mat khau phai that bai");
            assertNull(acc.login("khongtontai", "pass123"), "Dang nhap tai khoan khong ton tai phai that bai");
        }
    }

    @Test
    void testAccessPermissionsFromDatabase() {
        try (DBAccess acc = new DBAccess()) {
            assertTrue(acc.registerUser(new User("u_read", "123", "C:\\Data\\read", User.PERMISSION_READ)));
            assertTrue(acc.registerUser(new User("u_write", "123", "C:\\Data\\write", User.PERMISSION_WRITE)));
            assertTrue(acc.registerUser(new User("u_full", "123", "C:\\Data\\full", User.PERMISSION_FULL)));

            // Quyen Doc (per = 0): chi doc, khong viet, khong full
            assertEquals(User.PERMISSION_READ, acc.getPermission("u_read"));
            assertTrue(acc.canRead("u_read"));
            assertFalse(acc.canWrite("u_read"));
            assertFalse(acc.hasFullAccess("u_read"));
            assertTrue(acc.checkAccess("u_read", User.PERMISSION_READ));
            assertFalse(acc.checkAccess("u_read", User.PERMISSION_WRITE));

            // Quyen Viet (per = 1): chi viet, khong doc, khong full
            assertEquals(User.PERMISSION_WRITE, acc.getPermission("u_write"));
            assertFalse(acc.canRead("u_write"));
            assertTrue(acc.canWrite("u_write"));
            assertFalse(acc.hasFullAccess("u_write"));
            assertFalse(acc.checkAccess("u_write", User.PERMISSION_READ));
            assertTrue(acc.checkAccess("u_write", User.PERMISSION_WRITE));

            // Quyen Ca hai (per = 2): duoc doc, duoc viet, va full
            assertEquals(User.PERMISSION_FULL, acc.getPermission("u_full"));
            assertTrue(acc.canRead("u_full"));
            assertTrue(acc.canWrite("u_full"));
            assertTrue(acc.hasFullAccess("u_full"));
            assertTrue(acc.checkAccess("u_full", User.PERMISSION_FULL));

            // User khong ton tai
            assertEquals(-1, acc.getPermission("ghost"));
            assertFalse(acc.canRead("ghost"));
            assertFalse(acc.canWrite("ghost"));
        }
    }

    @Test
    void testTextbookUpdateAndQueryMethods() throws Exception {
        try (DBAccess acc = new DBAccess()) {
            int inserted = acc.Update(
                    "INSERT INTO taikhoan(username, password, path, per) "
                    + "VALUES ('hutech_sv', '123456', 'D:/FTP/sv', 2)"
            );
            assertEquals(1, inserted, "Phuong thuc Update(String) phai chen thanh cong 1 dong");

            try (ResultSet rs = acc.Query("SELECT * FROM taikhoan WHERE username = 'hutech_sv'")) {
                assertNotNull(rs);
                assertTrue(rs.next());
                assertEquals("hutech_sv", rs.getString("username"));
                assertEquals("123456", rs.getString("password"));
                assertEquals("D:/FTP/sv", rs.getString("path"));
                assertEquals(2, rs.getInt("per"));
            }
        }
    }

    @Test
    void testSearchUpdatePermissionAndDeleteUser() {
        try (DBAccess acc = new DBAccess()) {
            acc.registerUser(new User("an_nguyen", "111", "C:\\a", User.PERMISSION_READ));
            acc.registerUser(new User("binh_vo", "222", "C:\\b", User.PERMISSION_WRITE));
            acc.registerUser(new User("an_le", "333", "C:\\c", User.PERMISSION_FULL));

            List<User> all = acc.getAllUsers();
            assertEquals(3, all.size());

            List<User> searchAn = acc.searchUsers("an", null);
            assertEquals(2, searchAn.size());

            List<User> filterWrite = acc.searchUsers("", User.PERMISSION_WRITE);
            assertEquals(1, filterWrite.size());
            assertEquals("binh_vo", filterWrite.get(0).getUsername());

            assertTrue(acc.updateUserPermission("an_nguyen", User.PERMISSION_FULL));
            assertTrue(acc.hasFullAccess("an_nguyen"));

            assertTrue(acc.deleteUser("binh_vo"));
            assertEquals(2, acc.getAllUsers().size());
        }
    }

    @Test
    void testMyConnectionBuildsMysqlAndSqlServerUrls() throws Exception {
        MyConnection.updateConfig("mysql", "localhost", "3306", "quanlytaikhoan", "root", "", false);
        assertTrue(MyConnection.buildJdbcUrl().startsWith("jdbc:mysql://localhost:3306/quanlytaikhoan"));
        assertEquals("com.mysql.cj.jdbc.Driver", MyConnection.getDriverClassName());

        MyConnection.updateConfig("sqlserver", "MSI-Bao\\SQLEXPRESS", "", "quanlytaikhoan", "sa", "123456", false, false);
        assertTrue(MyConnection.buildJdbcUrl().startsWith("jdbc:sqlserver://MSI-Bao\\SQLEXPRESS;databaseName=quanlytaikhoan"));
        assertFalse(MyConnection.buildJdbcUrl().contains("integratedSecurity=true"));
        assertEquals("com.microsoft.sqlserver.jdbc.SQLServerDriver", MyConnection.getDriverClassName());

        MyConnection.updateConfig("sqlserver", "MSI-Bao\\SQLEXPRESS", "1433", "quanlytaikhoan", "", "", true, false);
        assertTrue(MyConnection.buildJdbcUrl().startsWith("jdbc:sqlserver://MSI-Bao:1433;databaseName=quanlytaikhoan"));
        assertTrue(MyConnection.buildJdbcUrl().contains("integratedSecurity=true"));

        // Khoi phuc lai H2 custom connection cho cac test khac (neu chay song song/sau do)
        MyConnection.setCustomConnection(
                "org.h2.Driver",
                "jdbc:h2:mem:quanlytaikhoan;MODE=MySQL;DB_CLOSE_DELAY=-1",
                "sa",
                ""
        );
    }
}
