package quanlytaikhoan;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Phan 2 & Phan 3: Form Dang nhap (frmDangNhap) theo giao trinh CMP381 - Bai 1.
 * Cho phep nguoi dung dang nhap vao he thong va tra ve thong tin User (duong dan, quyen truy xuat).
 */
public class frmDangNhap extends JFrame {

    private final JTextField txtusername;
    private final JPasswordField txtpassword;
    private final JButton btnDangNhap;
    private final JButton btnDangKy;
    private final JButton btnThoat;

    private final Consumer<User> onLoginSuccess;
    private final Runnable onUserRegistered;

    public frmDangNhap() {
        this(null, null);
    }

    public frmDangNhap(Consumer<User> onLoginSuccess, Runnable onUserRegistered) {
        this.onLoginSuccess = onLoginSuccess;
        this.onUserRegistered = onUserRegistered;

        setTitle("Đăng nhập hệ thống (frmDangNhap)");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel lblTitle = new JLabel("ĐĂNG NHẬP HỆ THỐNG", JLabel.CENTER);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        mainPanel.add(lblTitle, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Hang 0: Username
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        formPanel.add(new JLabel("Họ tên / Username:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        txtusername = new JTextField(22);
        formPanel.add(txtusername, gbc);

        // Hang 1: Password
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        formPanel.add(new JLabel("Mật khẩu (Password):"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        txtpassword = new JPasswordField(22);
        formPanel.add(txtpassword, gbc);

        mainPanel.add(formPanel, BorderLayout.CENTER);

        // Hang nut bam
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnDangKy = new JButton("Đăng ký mới...");
        btnDangNhap = new JButton("Đăng nhập");
        btnThoat = new JButton("Thoát");
        buttonPanel.add(btnDangKy);
        buttonPanel.add(btnDangNhap);
        buttonPanel.add(btnThoat);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        setContentPane(mainPanel);
        getRootPane().setDefaultButton(btnDangNhap);
        pack();
        setLocationRelativeTo(null);

        btnDangNhap.addActionListener(e -> xuLyDangNhap());
        btnDangKy.addActionListener(e -> {
            frmDangKyUser regForm = new frmDangKyUser(onUserRegistered);
            regForm.setVisible(true);
        });
        btnThoat.addActionListener(e -> dispose());
    }

    private void xuLyDangNhap() {
        String username = txtusername.getText().trim();
        String password = new String(txtpassword.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu!",
                    "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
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

            User loggedInUser = acc.login(username, password);
            if (loggedInUser != null) {
                JOptionPane.showMessageDialog(this,
                        "Đăng nhập thành công!\n"
                                + "- Người dùng: " + loggedInUser.getUsername() + "\n"
                                + "- Đường dẫn thư mục: " + loggedInUser.getPath() + "\n"
                                + "- Quyền truy xuất: " + loggedInUser.getPermissionLabel(),
                        "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                if (onLoginSuccess != null) {
                    onLoginSuccess.accept(loggedInUser);
                }
                dispose();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Đăng nhập thất bại!\n" + acc.getLastError(),
                        "Thông báo", JOptionPane.ERROR_MESSAGE);
                txtpassword.setText("");
                txtpassword.requestFocus();
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new frmDangNhap().setVisible(true));
    }
}
