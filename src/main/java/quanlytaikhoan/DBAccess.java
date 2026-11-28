package quanlytaikhoan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Phan 1 & Phan 3: Lop truy xuat co so du lieu (DBAccess) theo giao trinh CMP381 - Bai 1.
 *
 * Bao gom:
 * 1. Hai phuong thuc chuan theo giao trinh HUTECH:
 *    - Update(String str): thuc thi cau lenh INSERT, UPDATE, DELETE
 *    - Query(String str) : thuc thi cau lenh SELECT tra ve ResultSet
 * 2. Cac phuong thuc nghiep vu an toan (PreparedStatement) cho:
 *    - Dang ky tai khoan (registerUser)
 *    - Dang nhap he thong (login)
 *    - Quan ly danh sach nguoi su dung (getAllUsers, searchUsers, updateUserPermission, deleteUser)
 *    - Kiem tra quyen truy cap dua tren CSDL (getPermission, canRead, canWrite, hasFullAccess, checkAccess)
 */
public class DBAccess implements AutoCloseable {

    private Connection con;
    private Statement stmt;
    private String lastError = "";

    public DBAccess() {
        try {
            MyConnection mycon = new MyConnection();
            con = mycon.getConnection();
            if (con != null) {
                stmt = con.createStatement();
            } else {
                lastError = mycon.getLastError();
            }
        } catch (SQLException e) {
            lastError = "Loi khoi tao DBAccess: " + e.getMessage();
        }
    }

    public boolean isConnected() {
        try {
            return con != null && !con.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    public String getLastError() {
        return lastError;
    }

    /**
     * Phuong thuc Update(String str) chuan theo giao trinh CMP381 Bai 1.
     * Dung cho cac cau lenh INSERT, UPDATE, DELETE.
     *
     * @return so dong bi anh huong (>= 0), hoac -1 neu loi
     */
    public int Update(String str) {
        if (!isConnected()) {
            return -1;
        }
        try {
            lastError = "";
            return stmt.executeUpdate(str);
        } catch (SQLException e) {
            lastError = e.getMessage();
            return -1;
        }
    }

    /**
     * Phuong thuc Query(String str) chuan theo giao trinh CMP381 Bai 1.
     * Dung cho cau lenh SELECT tra ve ResultSet.
     */
    public ResultSet Query(String str) {
        if (!isConnected()) {
            return null;
        }
        try {
            lastError = "";
            return stmt.executeQuery(str);
        } catch (SQLException e) {
            lastError = e.getMessage();
            return null;
        }
    }

    /**
     * Kiem tra ten dang nhap da ton tai trong bang taikhoan hay chua.
     */
    public boolean isUsernameExists(String username) {
        if (!isConnected()) {
            return false;
        }
        String sql = "SELECT 1 FROM taikhoan WHERE username = ?";
        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, username);
            try (ResultSet rs = pst.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            lastError = e.getMessage();
            return false;
        }
    }

    /**
     * Dang ky nguoi dung moi vao bang taikhoan.
     * Su dung PreparedStatement de tranh loi ky tu '\' trong duong dan Windows va chong SQL Injection.
     */
    public boolean registerUser(User user) {
        if (!isConnected()) {
            return false;
        }
        if (isUsernameExists(user.getUsername())) {
            lastError = "Tên đăng nhập '" + user.getUsername() + "' đã tồn tại trong hệ thống!";
            return false;
        }
        String sql = "INSERT INTO taikhoan (username, password, path, per) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, user.getUsername());
            pst.setString(2, user.getPassword());
            pst.setString(3, user.getPath());
            pst.setInt(4, user.getPer());
            int rows = pst.executeUpdate();
            lastError = "";
            return rows > 0;
        } catch (SQLException e) {
            lastError = "Lỗi đăng ký tài khoản: " + e.getMessage();
            return false;
        }
    }

    /**
     * Kiem tra dang nhap va tra ve doi tuong User (kem duong dan va quyen truy xuat).
     * Tra ve null neu sai tai khoan / mat khau hoac loi ket noi.
     */
    public User login(String username, String password) {
        if (!isConnected()) {
            return null;
        }
        String sql = "SELECT username, password, path, per FROM taikhoan WHERE username = ? AND password = ?";
        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, username);
            pst.setString(2, password);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    lastError = "";
                    return new User(
                            rs.getString("username"),
                            rs.getString("password"),
                            rs.getString("path"),
                            rs.getInt("per")
                    );
                }
            }
            lastError = "Sai tên đăng nhập hoặc mật khẩu!";
            return null;
        } catch (SQLException e) {
            lastError = "Lỗi truy vấn đăng nhập: " + e.getMessage();
            return null;
        }
    }

    /**
     * Lay danh sach toan bo nguoi su dung tu CSDL.
     */
    public List<User> getAllUsers() {
        return searchUsers("", null);
    }

    /**
     * Tim kiem danh sach nguoi su dung theo ten va/hoac loc theo quyen truy xuat.
     */
    public List<User> searchUsers(String keyword, Integer permissionFilter) {
        List<User> list = new ArrayList<>();
        if (!isConnected()) {
            return list;
        }
        StringBuilder sql = new StringBuilder("SELECT username, password, path, per FROM taikhoan WHERE 1=1");
        boolean hasKeyword = keyword != null && !keyword.trim().isEmpty();
        if (hasKeyword) {
            sql.append(" AND username LIKE ?");
        }
        if (permissionFilter != null) {
            sql.append(" AND per = ?");
        }
        sql.append(" ORDER BY username ASC");

        try (PreparedStatement pst = con.prepareStatement(sql.toString())) {
            int idx = 1;
            if (hasKeyword) {
                pst.setString(idx++, "%" + keyword.trim() + "%");
            }
            if (permissionFilter != null) {
                pst.setInt(idx, permissionFilter);
            }
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    list.add(new User(
                            rs.getString("username"),
                            rs.getString("password"),
                            rs.getString("path"),
                            rs.getInt("per")
                    ));
                }
            }
            lastError = "";
        } catch (SQLException e) {
            lastError = "Lỗi tải danh sách người dùng: " + e.getMessage();
        }
        return list;
    }

    /**
     * Cap nhat quyen truy xuat (0, 1, 2) cho mot nguoi su dung.
     */
    public boolean updateUserPermission(String username, int newPermission) {
        if (!isConnected()) {
            return false;
        }
        if (newPermission < User.PERMISSION_READ || newPermission > User.PERMISSION_FULL) {
            lastError = "Mã quyền không hợp lệ (chỉ chấp nhận 0, 1, 2).";
            return false;
        }
        String sql = "UPDATE taikhoan SET per = ? WHERE username = ?";
        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setInt(1, newPermission);
            pst.setString(2, username);
            int rows = pst.executeUpdate();
            lastError = "";
            return rows > 0;
        } catch (SQLException e) {
            lastError = "Lỗi cập nhật quyền: " + e.getMessage();
            return false;
        }
    }

    /**
     * Xoa mot tai khoan khoi bang taikhoan.
     */
    public boolean deleteUser(String username) {
        if (!isConnected()) {
            return false;
        }
        String sql = "DELETE FROM taikhoan WHERE username = ?";
        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, username);
            int rows = pst.executeUpdate();
            lastError = "";
            return rows > 0;
        } catch (SQLException e) {
            lastError = "Lỗi xóa tài khoản: " + e.getMessage();
            return false;
        }
    }

    // =========================================================================
    // CAC PHUONG THUC KIEM TRA QUYEN TRUY CAP DUA TREN THONG TIN TRONG CSDL
    // (Theo yeu cau Slide 8 - CMP381 Bai 1)
    // =========================================================================

    /**
     * Lay ma quyen truy xuat (per) cua nguoi dung tu CSDL.
     *
     * @return 0 (Doc), 1 (Viet), 2 (Ca hai), hoac -1 neu khong tim thay user / loi
     */
    public int getPermission(String username) {
        if (!isConnected() || username == null || username.trim().isEmpty()) {
            return -1;
        }
        String sql = "SELECT per FROM taikhoan WHERE username = ?";
        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, username);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    lastError = "";
                    return rs.getInt("per");
                }
            }
            lastError = "Không tìm thấy người dùng: " + username;
            return -1;
        } catch (SQLException e) {
            lastError = "Lỗi kiểm tra quyền: " + e.getMessage();
            return -1;
        }
    }

    /**
     * Kiem tra nguoi dung co quyen DOC (per == 0 hoac per == 2) dua tren CSDL.
     */
    public boolean canRead(String username) {
        int per = getPermission(username);
        return per == User.PERMISSION_READ || per == User.PERMISSION_FULL;
    }

    /**
     * Kiem tra nguoi dung co quyen VIET (per == 1 hoac per == 2) dua tren CSDL.
     */
    public boolean canWrite(String username) {
        int per = getPermission(username);
        return per == User.PERMISSION_WRITE || per == User.PERMISSION_FULL;
    }

    /**
     * Kiem tra nguoi dung co TOAN QUYEN - CA HAI (per == 2) dua tren CSDL.
     */
    public boolean hasFullAccess(String username) {
        return getPermission(username) == User.PERMISSION_FULL;
    }

    /**
     * Kiem tra nguoi dung co dap ung quyen yeu cau hay khong dua tren CSDL.
     *
     * @param username           Ten dang nhap can kiem tra
     * @param requiredPermission Quyen yeu cau: User.PERMISSION_READ, PERMISSION_WRITE, hoac PERMISSION_FULL
     */
    public boolean checkAccess(String username, int requiredPermission) {
        switch (requiredPermission) {
            case User.PERMISSION_READ:
                return canRead(username);
            case User.PERMISSION_WRITE:
                return canWrite(username);
            case User.PERMISSION_FULL:
                return hasFullAccess(username);
            default:
                return false;
        }
    }

    @Override
    public void close() {
        try {
            if (stmt != null && !stmt.isClosed()) {
                stmt.close();
            }
        } catch (SQLException ignored) {
        }
        try {
            if (con != null && !con.isClosed()) {
                con.close();
            }
        } catch (SQLException ignored) {
        }
    }
}
