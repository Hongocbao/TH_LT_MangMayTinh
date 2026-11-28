package quanlytaikhoan;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Phan 2 & Phan 3: Form Dang ky nguoi dung (frmDangKyUser) theo giao trinh CMP381 - Bai 1.
 * Thu thap day du 4 truong theo yeu cau Slide 6:
 * - Ho ten / Username (txtusername)
 * - Mat khau (txtpassword)
 * - Duong dan thu muc (txtduongdan)
 * - Quyen truy xuat: Doc (cboread=0), Viet (cbowrite=1), Ca hai (cbofull=2)
 */
public class frmDangKyUser extends JFrame {

    private final JTextField txtusername;
    private final JPasswordField txtpassword;
    private final JTextField txtduongdan;
    private final JRadioButton cboread;
    private final JRadioButton cbowrite;
    private final JRadioButton cbofull;
    private final JButton btnChonThuMuc;
    private final JButton btnDangKy;
    private final JButton btnThoat;

    private final Runnable onRegisterSuccess;

    public frmDangKyUser() {
        this(null);
    }

    public frmDangKyUser(Runnable onRegisterSuccess) {
        this.onRegisterSuccess = onRegisterSuccess;

        setTitle("Đăng ký người sử dụng (frmDangKyUser)");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel lblTitle = new JLabel("ĐĂNG KÝ TÀI KHOẢN NGƯỜI SỬ DỤNG", JLabel.CENTER);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        mainPanel.add(lblTitle, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Hang 0: Username (Ho ten)
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        formPanel.add(new JLabel("Họ tên / Username:"), gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        txtusername = new JTextField(24);
        formPanel.add(txtusername, gbc);

        // Hang 1: Password (Mat khau)
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        formPanel.add(new JLabel("Mật khẩu (Password):"), gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        txtpassword = new JPasswordField(24);
        formPanel.add(txtpassword, gbc);

        // Hang 2: Duong dan thu muc (Path)
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        formPanel.add(new JLabel("Đường dẫn thư mục:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        txtduongdan = new JTextField(18);
        txtduongdan.setText(System.getProperty("user.home"));
        formPanel.add(txtduongdan, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        btnChonThuMuc = new JButton("Chọn...");
        formPanel.add(btnChonThuMuc, gbc);

        // Hang 3: Quyen truy xuat (Doc / Viet / Ca hai)
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.weightx = 0;
        formPanel.add(new JLabel("Quyền truy xuất:"), gbc);

        JPanel permPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        cboread = new JRadioButton("Đọc (Read)", true);
        cbowrite = new JRadioButton("Viết (Write)");
        cbofull = new JRadioButton("Cả hai (Full)");

        ButtonGroup permGroup = new ButtonGroup();
        permGroup.add(cboread);
        permGroup.add(cbowrite);
        permGroup.add(cbofull);

        permPanel.add(cboread);
        permPanel.add(cbowrite);
        permPanel.add(cbofull);

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        formPanel.add(permPanel, gbc);

        mainPanel.add(formPanel, BorderLayout.CENTER);

        // Hang nut bam
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnDangKy = new JButton("Đăng ký");
        btnThoat = new JButton("Thoát");
        buttonPanel.add(btnDangKy);
        buttonPanel.add(btnThoat);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        setContentPane(mainPanel);
        getRootPane().setDefaultButton(btnDangKy);
        pack();
        setLocationRelativeTo(null);

        // Su kien chon thu muc
        btnChonThuMuc.addActionListener(e -> chonThuMuc());
        // Su kien nut Dang ky
        btnDangKy.addActionListener(e -> xuLyDangKy());
        // Su kien nut Thoat
        btnThoat.addActionListener(e -> dispose());
    }

    private void chonThuMuc() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Chọn thư mục cho người sử dụng");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        String currentPath = txtduongdan.getText().trim();
        if (!currentPath.isEmpty()) {
            File dir = new File(currentPath);
            if (dir.exists()) {
                chooser.setCurrentDirectory(dir);
            }
        }
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION && chooser.getSelectedFile() != null) {
            txtduongdan.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void xuLyDangKy() {
        String username = txtusername.getText().trim();
        String password = new String(txtpassword.getPassword());
        String duongdan = txtduongdan.getText().trim();

        int quyen;
        if (cboread.isSelected()) {
            quyen = User.PERMISSION_READ;
        } else if (cbowrite.isSelected()) {
            quyen = User.PERMISSION_WRITE;
        } else {
            quyen = User.PERMISSION_FULL;
        }

        if (username.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập họ tên / username!",
                    "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
            txtusername.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập mật khẩu!",
                    "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
            txtpassword.requestFocus();
            return;
        }
        if (duongdan.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập hoặc chọn đường dẫn thư mục!",
                    "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
            txtduongdan.requestFocus();
            return;
        }

        try (DBAccess acc = new DBAccess()) {
            if (!acc.isConnected()) {
                JOptionPane.showMessageDialog(this,
                        "Không thể kết nối CSDL!\nChi tiết: " + acc.getLastError()
                                + "\n\nVui lòng kiểm tra dịch vụ CSDL hoặc vào Hệ thống -> Cấu hình CSDL.",
                        "Lỗi kết nối CSDL", JOptionPane.ERROR_MESSAGE);
                return;
            }

            User newUser = new User(username, password, duongdan, quyen);
            boolean ok = acc.registerUser(newUser);
            if (ok) {
                JOptionPane.showMessageDialog(this,
                        "Đăng ký người dùng thành công!\n"
                                + "- Tài khoản: " + username + "\n"
                                + "- Đường dẫn: " + duongdan + "\n"
                                + "- Quyền truy xuất: " + User.getPermissionLabel(quyen),
                        "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                if (onRegisterSuccess != null) {
                    onRegisterSuccess.run();
                }
                dispose();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Đăng ký thất bại!\n" + acc.getLastError(),
                        "Lỗi đăng ký", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new frmDangKyUser().setVisible(true));
    }
}
