package quanlytaikhoan;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/**
 * Hop thoai cau hinh nhanh ket noi CSDL (MySQL hoac SQL Server) va kiem tra ket noi.
 */
public class frmCauHinhCSDL extends JDialog {

    private final JComboBox<String> cboDbType;
    private final JTextField txtHost;
    private final JTextField txtPort;
    private final JTextField txtDbName;
    private final JTextField txtUser;
    private final JPasswordField txtPassword;
    private final JCheckBox chkWindowsAuth;
    private final Runnable onSaved;

    public frmCauHinhCSDL(JFrame parent, Runnable onSaved) {
        super(parent, "Cấu hình kết nối CSDL (SQL Server / MySQL)", true);
        this.onSaved = onSaved;

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JLabel lblTitle = new JLabel("CẤU HÌNH KẾT NỐI CƠ SỞ DỮ LIỆU", JLabel.CENTER);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        mainPanel.add(lblTitle, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        cboDbType = new JComboBox<>(new String[]{"sqlserver", "mysql"});
        cboDbType.setSelectedItem(MyConnection.getDbType());
        txtHost = new JTextField(MyConnection.getHost(), 24);
        txtPort = new JTextField(MyConnection.getPort(), 24);
        txtDbName = new JTextField(MyConnection.getDbName(), 24);
        txtUser = new JTextField(MyConnection.getUser(), 24);
        txtPassword = new JPasswordField(MyConnection.getPassword(), 24);
        chkWindowsAuth = new JCheckBox("Dùng Windows Authentication (chỉ SQL Server, cần DLL)", MyConnection.isIntegratedSecurity());

        cboDbType.addActionListener(e -> {
            String selected = (String) cboDbType.getSelectedItem();
            if ("sqlserver".equals(selected)) {
                if ("localhost".equals(txtHost.getText().trim())) {
                    txtHost.setText("MSI-Bao\\SQLEXPRESS");
                }
                if ("3306".equals(txtPort.getText().trim())) {
                    txtPort.setText("");
                }
                if ("root".equals(txtUser.getText().trim())) {
                    txtUser.setText("sa");
                }
                chkWindowsAuth.setEnabled(true);
            } else {
                if (txtHost.getText().contains("\\")) {
                    txtHost.setText("localhost");
                }
                if (txtPort.getText().trim().isEmpty() || "1433".equals(txtPort.getText().trim())) {
                    txtPort.setText("3306");
                }
                if ("sa".equals(txtUser.getText().trim())) {
                    txtUser.setText("root");
                }
                chkWindowsAuth.setSelected(false);
                chkWindowsAuth.setEnabled(false);
            }
            updateAuthFields();
        });

        chkWindowsAuth.addActionListener(e -> updateAuthFields());

        addRow(formPanel, gbc, 0, "Hệ quản trị CSDL:", cboDbType);
        addRow(formPanel, gbc, 1, "Máy chủ (Host/Instance):", txtHost);
        addRow(formPanel, gbc, 2, "Cổng (Port - để trống cho SQLEXPRESS):", txtPort);
        addRow(formPanel, gbc, 3, "Tên CSDL (Database):", txtDbName);
        addRow(formPanel, gbc, 4, "Xác thực:", chkWindowsAuth);
        addRow(formPanel, gbc, 5, "Tài khoản (User):", txtUser);
        addRow(formPanel, gbc, 6, "Mật khẩu (Password):", txtPassword);

        chkWindowsAuth.setEnabled("sqlserver".equals(cboDbType.getSelectedItem()));
        updateAuthFields();

        mainPanel.add(formPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton btnTest = new JButton("Kiểm tra kết nối");
        JButton btnSave = new JButton("Lưu & Áp dụng");
        JButton btnClose = new JButton("Đóng");
        buttonPanel.add(btnTest);
        buttonPanel.add(btnSave);
        buttonPanel.add(btnClose);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        btnTest.addActionListener(e -> kiemTraKetNoi());
        btnSave.addActionListener(e -> luuCauHinh());
        btnClose.addActionListener(e -> dispose());

        setContentPane(mainPanel);
        pack();
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    private void updateAuthFields() {
        boolean winAuth = chkWindowsAuth.isEnabled() && chkWindowsAuth.isSelected();
        txtUser.setEnabled(!winAuth);
        txtPassword.setEnabled(!winAuth);
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(comp, gbc);
    }

    private void applyValues(boolean saveToFile) throws IOException {
        MyConnection.updateConfig(
                (String) cboDbType.getSelectedItem(),
                txtHost.getText(),
                txtPort.getText(),
                txtDbName.getText(),
                txtUser.getText(),
                new String(txtPassword.getPassword()),
                chkWindowsAuth.isSelected(),
                saveToFile
        );
    }

    private void kiemTraKetNoi() {
        try {
            applyValues(false);
            String result = MyConnection.testConnection();
            boolean ok = result.startsWith("OK:");
            JOptionPane.showMessageDialog(this,
                    "JDBC URL: " + MyConnection.buildJdbcUrl() + "\n\n" + result,
                    ok ? "Kết nối thành công" : "Kết nối thất bại",
                    ok ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Lỗi cấu hình: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void luuCauHinh() {
        try {
            applyValues(true);
            String result = MyConnection.testConnection();
            JOptionPane.showMessageDialog(this,
                    "Đã lưu cấu hình vào config/db.properties!\n\nTrạng thái kết nối:\n" + result,
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            if (onSaved != null) {
                onSaved.run();
            }
            dispose();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Không thể lưu file cấu hình: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }
}
