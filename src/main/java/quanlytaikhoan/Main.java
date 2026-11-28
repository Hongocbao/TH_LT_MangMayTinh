package quanlytaikhoan;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Diem khoi chay chinh cua chuong trinh CMP381 - Bai 1: Lap trinh ket noi co so du lieu.
 */
public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Dung Look and Feel mac dinh neu khong ap dung duoc giao dien he thong
        }

        SwingUtilities.invokeLater(() -> {
            frmMain mainFrame = new frmMain();
            mainFrame.setVisible(true);
        });
    }
}
