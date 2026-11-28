package quanlytaikhoan;

/**
 * Lop mo hinh (Model) luu tru thong tin mot nguoi su dung theo yeu cau Bai 1 - CMP381:
 * - Ho ten / Ten dang nhap (username)
 * - Mat khau (password)
 * - Duong dan thu muc (path)
 * - Quyen truy xuat (per): 0 = Doc (Read), 1 = Viet (Write), 2 = Ca hai (Full)
 */
public class User {

    public static final int PERMISSION_READ = 0;
    public static final int PERMISSION_WRITE = 1;
    public static final int PERMISSION_FULL = 2;

    private String username;
    private String password;
    private String path;
    private int per;

    public User() {
    }

    public User(String username, String password, String path, int per) {
        this.username = username;
        this.password = password;
        this.path = path;
        this.per = per;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public int getPer() {
        return per;
    }

    public void setPer(int per) {
        this.per = per;
    }

    /**
     * Kiem tra quyen doc (Read hoac Full).
     */
    public boolean canRead() {
        return per == PERMISSION_READ || per == PERMISSION_FULL;
    }

    /**
     * Kiem tra quyen viet (Write hoac Full).
     */
    public boolean canWrite() {
        return per == PERMISSION_WRITE || per == PERMISSION_FULL;
    }

    /**
     * Kiem tra toan quyen (Ca hai: Doc va Viet).
     */
    public boolean isFullControl() {
        return per == PERMISSION_FULL;
    }

    /**
     * Chuyen doi ma quyen (0, 1, 2) sang nhan hien thi tieng Viet.
     */
    public static String getPermissionLabel(int per) {
        switch (per) {
            case PERMISSION_READ:
                return "Đọc (Read)";
            case PERMISSION_WRITE:
                return "Viết (Write)";
            case PERMISSION_FULL:
                return "Cả hai (Full)";
            default:
                return "Không xác định (" + per + ")";
        }
    }

    public String getPermissionLabel() {
        return getPermissionLabel(this.per);
    }

    @Override
    public String toString() {
        return "User{"
                + "username='" + username + '\''
                + ", path='" + path + '\''
                + ", per=" + getPermissionLabel()
                + '}';
    }
}
