package quanlytaikhoan;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Phan 2 & Phan 3: Form chinh (frmMain) cua chuong trinh quan ly danh sach nguoi su dung
 * theo giao trinh & Slide CMP381 - Bai 1 (HUTECH).
 *
 * - Menu He thong: Dang ky, Dang nhap, Dang xuat, Cau hinh CSDL, Thoat
 * - Tab 1: Quan ly danh sach nguoi su dung (hien thi, tim kiem, loc theo quyen, doi quyen, xoa)
 * - Tab 2: Kiem tra quyen truy cap thu muc (Doc / Viet / Ca hai) dua tren du lieu trong CSDL
 */
public class frmMain extends JFrame {

    private User currentUser = null;

    private JLabel lblDbStatus;
    private JLabel lblSessionStatus;

    private JTextField txtTimKiem;
    private JComboBox<String> cboLocQuyen;
    private JTable tblUsers;
    private DefaultTableModel tableModel;

    private JLabel lblAuthUser;
    private JLabel lblAuthPath;
    private JLabel lblAuthPerm;
    private JTextArea txtAccessLog;
    private JMenuItem mnuDangXuat;

    public frmMain() {
        setTitle("CMP381 - Bài 1: Quản lý danh sách người sử dụng (frmMain)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(880, 580));

        initMenuBar();
        initLayout();

        pack();
        setLocationRelativeTo(null);

        updateSessionBanner();
        refreshDatabaseStatusAndUsers();
    }

    private void initMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu mnuHeThong = new JMenu("Hệ thống");

        JMenuItem mnuDangKy = new JMenuItem("Đăng ký");
        mnuDangKy.addActionListener(e -> openDangKyForm());

        JMenuItem mnuDangNhap = new JMenuItem("Đăng nhập");
        mnuDangNhap.addActionListener(e -> openDangNhapForm());

        mnuDangXuat = new JMenuItem("Đăng xuất");
        mnuDangXuat.setEnabled(false);
        mnuDangXuat.addActionListener(e -> xuLyDangXuat());

        JMenuItem mnuCauHinh = new JMenuItem("Cấu hình CSDL (MySQL / SQL Server)...");
        mnuCauHinh.addActionListener(e -> {
            frmCauHinhCSDL dialog = new frmCauHinhCSDL(this, this::refreshDatabaseStatusAndUsers);
            dialog.setVisible(true);
        });

        JMenuItem mnuThoat = new JMenuItem("Thoát");
        mnuThoat.addActionListener(e -> System.exit(0));

        mnuHeThong.add(mnuDangKy);
        mnuHeThong.add(mnuDangNhap);
        mnuHeThong.add(mnuDangXuat);
        mnuHeThong.addSeparator();
        mnuHeThong.add(mnuCauHinh);
        mnuHeThong.addSeparator();
        mnuHeThong.add(mnuThoat);

        menuBar.add(mnuHeThong);
        setJMenuBar(menuBar);
    }

    private void initLayout() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        // Header banner
        JPanel headerPanel = new JPanel(new BorderLayout(8, 6));
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEtchedBorder(),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));

        JLabel lblTitle = new JLabel("CHƯƠNG TRÌNH QUẢN LÝ DANH SÁCH NGƯỜI SỬ DỤNG — CMP381 BÀI 1");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        headerPanel.add(lblTitle, BorderLayout.NORTH);

        JPanel statusGrid = new JPanel(new GridLayout(2, 1, 4, 4));
        lblDbStatus = new JLabel("CSDL: Đang kiểm tra kết nối...");
        lblSessionStatus = new JLabel("Phiên làm việc: Chưa đăng nhập");
        statusGrid.add(lblDbStatus);
        statusGrid.add(lblSessionStatus);
        headerPanel.add(statusGrid, BorderLayout.CENTER);

        JPanel quickActionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton btnQuickRegister = new JButton("Đăng ký");
        JButton btnQuickLogin = new JButton("Đăng nhập");
        JButton btnConfigDb = new JButton("Cấu hình CSDL");
        btnQuickRegister.addActionListener(e -> openDangKyForm());
        btnQuickLogin.addActionListener(e -> openDangNhapForm());
        btnConfigDb.addActionListener(e -> {
            frmCauHinhCSDL dialog = new frmCauHinhCSDL(this, this::refreshDatabaseStatusAndUsers);
            dialog.setVisible(true);
        });
        quickActionPanel.add(btnQuickRegister);
        quickActionPanel.add(btnQuickLogin);
        quickActionPanel.add(btnConfigDb);
        headerPanel.add(quickActionPanel, BorderLayout.EAST);

        root.add(headerPanel, BorderLayout.NORTH);

        // Tabs
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("1. Danh sách người sử dụng", createUserListPanel());
        tabbedPane.addTab("2. Kiểm tra quyền truy cập (Đọc / Viết / Cả hai)", createAccessCheckPanel());

        root.add(tabbedPane, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel createUserListPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Filter & action toolbar
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        toolbar.add(new JLabel("Tìm theo họ tên:"));
        txtTimKiem = new JTextField(16);
        toolbar.add(txtTimKiem);

        toolbar.add(new JLabel("Quyền:"));
        cboLocQuyen = new JComboBox<>(new String[]{
            "Tất cả",
            "0 - Đọc (Read)",
            "1 - Viết (Write)",
            "2 - Cả hai (Full)"
        });
        toolbar.add(cboLocQuyen);

        JButton btnTim = new JButton("Tìm kiếm");
        JButton btnTaiLai = new JButton("Tải lại");
        JButton btnDoiQuyen = new JButton("Đổi quyền");
        JButton btnXoa = new JButton("Xóa user");

        btnTim.addActionListener(e -> loadUsersTable());
        btnTaiLai.addActionListener(e -> {
            txtTimKiem.setText("");
            cboLocQuyen.setSelectedIndex(0);
            refreshDatabaseStatusAndUsers();
        });
        btnDoiQuyen.addActionListener(e -> xuLyDoiQuyen());
        btnXoa.addActionListener(e -> xuLyXoaUser());

        toolbar.add(btnTim);
        toolbar.add(btnTaiLai);
        toolbar.add(btnDoiQuyen);
        toolbar.add(btnXoa);

        panel.add(toolbar, BorderLayout.NORTH);

        // User table
        String[] columns = {"STT", "Họ tên (username)", "Mật khẩu", "Đường dẫn thư mục (path)", "Mã quyền (per)", "Quyền truy xuất"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblUsers = new JTable(tableModel);
        tblUsers.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblUsers.setRowHeight(24);
        tblUsers.getColumnModel().getColumn(0).setPreferredWidth(45);
        tblUsers.getColumnModel().getColumn(1).setPreferredWidth(140);
        tblUsers.getColumnModel().getColumn(2).setPreferredWidth(100);
        tblUsers.getColumnModel().getColumn(3).setPreferredWidth(260);
        tblUsers.getColumnModel().getColumn(4).setPreferredWidth(95);
        tblUsers.getColumnModel().getColumn(5).setPreferredWidth(130);

        panel.add(new JScrollPane(tblUsers), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createAccessCheckPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel infoPanel = new JPanel(new GridLayout(3, 1, 4, 4));
        infoPanel.setBorder(BorderFactory.createTitledBorder("Thông tin người dùng đang đăng nhập"));
        lblAuthUser = new JLabel("Tài khoản: (Chưa đăng nhập — hãy vào Hệ thống -> Đăng nhập)");
        lblAuthPath = new JLabel("Đường dẫn thư mục: -");
        lblAuthPerm = new JLabel("Quyền truy xuất trong CSDL: -");
        infoPanel.add(lblAuthUser);
        infoPanel.add(lblAuthPath);
        infoPanel.add(lblAuthPerm);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        actionPanel.setBorder(BorderFactory.createTitledBorder("Kiểm tra quyền truy cập dựa trên CSDL (Slide 8)"));

        JButton btnTestRead = new JButton("Kiểm tra quyền Đọc (Liệt kê thư mục)");
        JButton btnTestWrite = new JButton("Kiểm tra quyền Viết (Ghi file thử)");
        JButton btnTestFull = new JButton("Kiểm tra Toàn quyền (Cả hai)");
        JButton btnClearLog = new JButton("Xóa nhật ký");

        btnTestRead.addActionListener(e -> kiemTraQuyenDoc());
        btnTestWrite.addActionListener(e -> kiemTraQuyenViet());
        btnTestFull.addActionListener(e -> kiemTraToanQuyen());
        btnClearLog.addActionListener(e -> txtAccessLog.setText(""));

        actionPanel.add(btnTestRead);
        actionPanel.add(btnTestWrite);
        actionPanel.add(btnTestFull);
        actionPanel.add(btnClearLog);

        JPanel topWrapper = new JPanel(new BorderLayout(8, 8));
        topWrapper.add(infoPanel, BorderLayout.NORTH);
        topWrapper.add(actionPanel, BorderLayout.SOUTH);
        panel.add(topWrapper, BorderLayout.NORTH);

        txtAccessLog = new JTextArea(12, 60);
        txtAccessLog.setEditable(false);
        txtAccessLog.setFont(new Font("Consolas", Font.PLAIN, 13));
        JScrollPane logScroll = new JScrollPane(txtAccessLog);
        logScroll.setBorder(BorderFactory.createTitledBorder("Kết quả kiểm tra quyền truy xuất"));
        panel.add(logScroll, BorderLayout.CENTER);

        return panel;
    }

    private void openDangKyForm() {
        frmDangKyUser form = new frmDangKyUser(this::refreshDatabaseStatusAndUsers);
        form.setVisible(true);
    }

    private void openDangNhapForm() {
        frmDangNhap form = new frmDangNhap(user -> {
            this.currentUser = user;
            updateSessionBanner();
            appendLog("Đăng nhập thành công với tài khoản '" + user.getUsername()
                    + "' | Quyền: " + user.getPermissionLabel()
                    + " | Thư mục: " + user.getPath());
        }, this::refreshDatabaseStatusAndUsers);
        form.setVisible(true);
    }

    private void xuLyDangXuat() {
        if (currentUser != null) {
            appendLog("Đã đăng xuất tài khoản '" + currentUser.getUsername() + "'.");
            currentUser = null;
            updateSessionBanner();
        }
    }

    private void updateSessionBanner() {
        if (currentUser == null) {
            lblSessionStatus.setText("Phiên làm việc: Chưa đăng nhập (Vào Hệ thống -> Đăng nhập)");
            lblSessionStatus.setForeground(new Color(120, 120, 120));
            lblAuthUser.setText("Tài khoản: (Chưa đăng nhập — hãy vào Hệ thống -> Đăng nhập)");
            lblAuthPath.setText("Đường dẫn thư mục: -");
            lblAuthPerm.setText("Quyền truy xuất trong CSDL: -");
            mnuDangXuat.setEnabled(false);
        } else {
            lblSessionStatus.setText("Đang đăng nhập: " + currentUser.getUsername()
                    + " | Quyền: " + currentUser.getPermissionLabel()
                    + " | Thư mục: " + currentUser.getPath());
            lblSessionStatus.setForeground(new Color(0, 102, 51));
            lblAuthUser.setText("Tài khoản: " + currentUser.getUsername());
            lblAuthPath.setText("Đường dẫn thư mục: " + currentUser.getPath());
            lblAuthPerm.setText("Quyền truy xuất trong CSDL: " + currentUser.getPermissionLabel()
                    + " (per = " + currentUser.getPer() + ")");
            mnuDangXuat.setEnabled(true);
        }
    }

    private void refreshDatabaseStatusAndUsers() {
        lblDbStatus.setText("CSDL: Đang kiểm tra kết nối (" + MyConnection.getConnectionSummary() + ")...");
        lblDbStatus.setForeground(new Color(120, 120, 120));

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return MyConnection.testConnection();
            }

            @Override
            protected void done() {
                try {
                    String testMsg = get();
                    if (testMsg.startsWith("OK:")) {
                        lblDbStatus.setText("CSDL: Đã kết nối [" + MyConnection.getConnectionSummary() + "]");
                        lblDbStatus.setForeground(new Color(0, 102, 51));
                        loadUsersTable();
                    } else {
                        lblDbStatus.setText("CSDL: Chưa kết nối (" + MyConnection.getConnectionSummary()
                                + ") — Hãy bật MySQL/SQL Server hoặc bấm 'Cấu hình CSDL'");
                        lblDbStatus.setForeground(new Color(180, 0, 0));
                        tableModel.setRowCount(0);
                    }
                } catch (Exception ex) {
                    lblDbStatus.setText("CSDL: Lỗi kiểm tra kết nối - " + ex.getMessage());
                    lblDbStatus.setForeground(new Color(180, 0, 0));
                }
            }
        }.execute();
    }

    private void loadUsersTable() {
        tableModel.setRowCount(0);
        String keyword = txtTimKiem.getText().trim();
        Integer permFilter = null;
        int selectedIdx = cboLocQuyen.getSelectedIndex();
        if (selectedIdx == 1) {
            permFilter = User.PERMISSION_READ;
        } else if (selectedIdx == 2) {
            permFilter = User.PERMISSION_WRITE;
        } else if (selectedIdx == 3) {
            permFilter = User.PERMISSION_FULL;
        }

        try (DBAccess acc = new DBAccess()) {
            if (!acc.isConnected()) {
                return;
            }
            List<User> users = acc.searchUsers(keyword, permFilter);
            int stt = 1;
            for (User u : users) {
                tableModel.addRow(new Object[]{
                    stt++,
                    u.getUsername(),
                    maskPassword(u.getPassword()),
                    u.getPath(),
                    u.getPer(),
                    u.getPermissionLabel()
                });
            }
        }
    }

    private String maskPassword(String password) {
        if (password == null || password.isEmpty()) {
            return "";
        }
        return "*".repeat(password.length());
    }

    private void xuLyDoiQuyen() {
        int selectedRow = tblUsers.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một người dùng trong bảng để đổi quyền!",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String username = String.valueOf(tableModel.getValueAt(selectedRow, 1));
        String[] options = {"0 - Đọc (Read)", "1 - Viết (Write)", "2 - Cả hai (Full)"};
        int choice = JOptionPane.showOptionDialog(
                this,
                "Chọn quyền truy xuất mới cho tài khoản '" + username + "':",
                "Cập nhật quyền truy xuất",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]
        );
        if (choice < 0) {
            return;
        }

        try (DBAccess acc = new DBAccess()) {
            if (acc.updateUserPermission(username, choice)) {
                JOptionPane.showMessageDialog(this,
                        "Đã cập nhật quyền cho '" + username + "' thành: " + User.getPermissionLabel(choice),
                        "Thành công", JOptionPane.INFORMATION_MESSAGE);
                if (currentUser != null && currentUser.getUsername().equals(username)) {
                    currentUser.setPer(choice);
                    updateSessionBanner();
                }
                loadUsersTable();
            } else {
                JOptionPane.showMessageDialog(this, "Cập nhật thất bại: " + acc.getLastError(),
                        "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void xuLyXoaUser() {
        int selectedRow = tblUsers.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một người dùng trong bảng để xóa!",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String username = String.valueOf(tableModel.getValueAt(selectedRow, 1));
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn xóa tài khoản '" + username + "' không?",
                "Xác nhận xóa",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try (DBAccess acc = new DBAccess()) {
            if (acc.deleteUser(username)) {
                JOptionPane.showMessageDialog(this, "Đã xóa tài khoản '" + username + "'!",
                        "Thành công", JOptionPane.INFORMATION_MESSAGE);
                if (currentUser != null && currentUser.getUsername().equals(username)) {
                    currentUser = null;
                    updateSessionBanner();
                }
                loadUsersTable();
            } else {
                JOptionPane.showMessageDialog(this, "Xóa thất bại: " + acc.getLastError(),
                        "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private boolean ensureLoggedIn() {
        if (currentUser == null) {
            JOptionPane.showMessageDialog(this,
                    "Bạn chưa đăng nhập! Vui lòng đăng nhập để kiểm tra quyền truy cập.",
                    "Yêu cầu đăng nhập", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        return true;
    }

    private void kiemTraQuyenDoc() {
        if (!ensureLoggedIn()) {
            return;
        }
        try (DBAccess acc = new DBAccess()) {
            if (!acc.isConnected()) {
                appendLog("[LỖI CSDL] " + acc.getLastError());
                return;
            }
            int dbPer = acc.getPermission(currentUser.getUsername());
            boolean allowed = acc.canRead(currentUser.getUsername());
            currentUser.setPer(dbPer);
            updateSessionBanner();

            if (!allowed) {
                appendLog("[TỪ CHỐI ĐỌC] Tài khoản '" + currentUser.getUsername()
                        + "' chỉ có quyền " + User.getPermissionLabel(dbPer)
                        + " -> KHÔNG được phép ĐỌC thư mục!");
                JOptionPane.showMessageDialog(this,
                        "Từ chối truy cập! Tài khoản không có quyền Đọc (Read).",
                        "Không đủ quyền", JOptionPane.WARNING_MESSAGE);
                return;
            }

            File dir = new File(currentUser.getPath());
            if (!dir.exists() || !dir.isDirectory()) {
                appendLog("[CHO PHÉP ĐỌC] Quyền CSDL hợp lệ (" + User.getPermissionLabel(dbPer)
                        + "), nhưng thư mục chưa tồn tại trên đĩa: " + dir.getAbsolutePath());
                return;
            }
            File[] files = dir.listFiles();
            StringBuilder sb = new StringBuilder();
            sb.append("[CHO PHÉP ĐỌC] Quyền CSDL hợp lệ (").append(User.getPermissionLabel(dbPer))
                    .append("). Nội dung thư mục ").append(dir.getAbsolutePath()).append(":\n");
            if (files == null || files.length == 0) {
                sb.append("   (Thư mục trống)");
            } else {
                int limit = Math.min(files.length, 20);
                for (int i = 0; i < limit; i++) {
                    sb.append(files[i].isDirectory() ? "   [DIR]  " : "   [FILE] ")
                            .append(files[i].getName()).append("\n");
                }
                if (files.length > limit) {
                    sb.append("   ... và còn ").append(files.length - limit).append(" mục khác.");
                }
            }
            appendLog(sb.toString().trim());
        }
    }

    private void kiemTraQuyenViet() {
        if (!ensureLoggedIn()) {
            return;
        }
        try (DBAccess acc = new DBAccess()) {
            if (!acc.isConnected()) {
                appendLog("[LỖI CSDL] " + acc.getLastError());
                return;
            }
            int dbPer = acc.getPermission(currentUser.getUsername());
            boolean allowed = acc.canWrite(currentUser.getUsername());
            currentUser.setPer(dbPer);
            updateSessionBanner();

            if (!allowed) {
                appendLog("[TỪ CHỐI VIẾT] Tài khoản '" + currentUser.getUsername()
                        + "' chỉ có quyền " + User.getPermissionLabel(dbPer)
                        + " -> KHÔNG được phép VIẾT vào thư mục!");
                JOptionPane.showMessageDialog(this,
                        "Từ chối truy cập! Tài khoản không có quyền Viết (Write).",
                        "Không đủ quyền", JOptionPane.WARNING_MESSAGE);
                return;
            }

            File dir = new File(currentUser.getPath());
            if (!dir.exists() && !dir.mkdirs()) {
                appendLog("[CHO PHÉP VIẾT] Quyền CSDL hợp lệ, nhưng không thể tạo thư mục: " + dir.getAbsolutePath());
                return;
            }
            File testFile = new File(dir, "cmp381_test_write.txt");
            String content = "CMP381 Bai 1 - Kiem tra quyen Viet\n"
                    + "User: " + currentUser.getUsername() + "\n"
                    + "Time: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "\n";
            try {
                Files.writeString(testFile.toPath(), content, StandardCharsets.UTF_8);
                appendLog("[CHO PHÉP VIẾT] Quyền CSDL hợp lệ (" + User.getPermissionLabel(dbPer)
                        + "). Đã ghi thành công tệp: " + testFile.getAbsolutePath());
            } catch (IOException ex) {
                appendLog("[LỖI GHI FILE] Quyền CSDL hợp lệ nhưng hệ điều hành báo lỗi: " + ex.getMessage());
            }
        }
    }

    private void kiemTraToanQuyen() {
        if (!ensureLoggedIn()) {
            return;
        }
        try (DBAccess acc = new DBAccess()) {
            if (!acc.isConnected()) {
                appendLog("[LỖI CSDL] " + acc.getLastError());
                return;
            }
            int dbPer = acc.getPermission(currentUser.getUsername());
            boolean canRead = acc.canRead(currentUser.getUsername());
            boolean canWrite = acc.canWrite(currentUser.getUsername());
            boolean isFull = acc.hasFullAccess(currentUser.getUsername());
            currentUser.setPer(dbPer);
            updateSessionBanner();

            appendLog("[KIỂM TRA PHÂN QUYỀN TỪ CSDL] User='" + currentUser.getUsername()
                    + "' | per=" + dbPer + " (" + User.getPermissionLabel(dbPer) + ")"
                    + " | Đọc=" + (canRead ? "CÓ" : "KHÔNG")
                    + " | Viết=" + (canWrite ? "CÓ" : "KHÔNG")
                    + " | Cả hai (Full)=" + (isFull ? "CÓ" : "KHÔNG"));
        }
    }

    private void appendLog(String message) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        txtAccessLog.append("[" + time + "] " + message + "\n\n");
        txtAccessLog.setCaretPosition(txtAccessLog.getDocument().getLength());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new frmMain().setVisible(true));
    }
}
