import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
import java.text.SimpleDateFormat;
import java.util.Date;
import org.apache.poi.xwpf.usermodel.*;
import org.apache.poi.util.Units;

public class Main extends JFrame {
    private Point initialClick;
    private static final String DESKTOP_PATH = System.getProperty("user.home") + "/Desktop/";
    private static final String DOC_NAME = "Mac_Screenshots.docx";
    private boolean iconVisible = true;
    private SystemTray tray;
    private TrayIcon trayIcon;

    public Main() {
        // Window setup
        setUndecorated(true);
        setAlwaysOnTop(true);
        setBackground(new Color(0, 0, 0, 0));
        setSize(80, 80);

        // Position in top-right corner
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        setLocation(screenSize.width - 100, 20);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Keep window floating - try different approaches
        setType(Window.Type.UTILITY);
        setFocusableWindowState(false);
        setAlwaysOnTop(true);

        // Create custom panel with circle
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Draw semi-transparent blue circle
                g2d.setColor(new Color(100, 100, 255, 180));
                g2d.fillOval(5, 5, 70, 70);

                // Draw white border
                g2d.setColor(new Color(255, 255, 255, 200));
                g2d.setStroke(new BasicStroke(3));
                g2d.drawOval(5, 5, 70, 70);

                g2d.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setLayout(new BorderLayout());

        // Add camera emoji
        JLabel iconLabel = new JLabel("📸");
        iconLabel.setFont(new Font("Arial", Font.PLAIN, 40));
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
        iconLabel.setVerticalAlignment(SwingConstants.CENTER);
        iconLabel.setForeground(Color.WHITE);
        iconLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));

        panel.add(iconLabel, BorderLayout.CENTER);
        add(panel);

        // Mouse listeners for dragging and clicking
        panel.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                initialClick = e.getPoint();
            }

            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 1) {
                    captureAndSaveScreenshot();
                }
            }

            public void mouseEntered(MouseEvent e) {
                // Highlight on hover
                panel.repaint();
            }
        });

        panel.addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseDragged(MouseEvent e) {
                int thisX = getLocation().x;
                int thisY = getLocation().y;
                int xMoved = e.getX() - initialClick.x;
                int yMoved = e.getY() - initialClick.y;
                int newX = thisX + xMoved;
                int newY = thisY + yMoved;
                setLocation(newX, newY);
            }
        });

        // Setup menu bar icon (always accessible)
        setupMenuBarIcon();

        // Setup global keyboard shortcut
        setupKeyboardShortcut();

        System.out.println("✓ AssistiveTouch icon created in top-right corner");
        System.out.println("✓ Menu bar icon added (look for 📸 in menu bar)");
        System.out.println("✓ Press Command+Shift+S to take screenshot");
        System.out.println("✓ Press Command+Shift+T to toggle floating icon");
    }

    private void setupMenuBarIcon() {
        if (!SystemTray.isSupported()) {
            System.out.println("⚠ System tray not supported");
            return;
        }

        try {
            tray = SystemTray.getSystemTray();

            // Create a simple image for tray icon
            BufferedImage trayImage = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = trayImage.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(new Color(100, 100, 255));
            g2d.fillOval(0, 0, 16, 16);
            g2d.dispose();

            trayIcon = new TrayIcon(trayImage, "AssistiveTouch Screenshot Tool");
            trayIcon.setImageAutoSize(true);

            // Create popup menu
            PopupMenu popup = new PopupMenu();

            MenuItem captureItem = new MenuItem("📸 Take Screenshot (⌘⇧S)");
            captureItem.addActionListener(e -> captureAndSaveScreenshot());
            popup.add(captureItem);

            popup.addSeparator();

            MenuItem toggleItem = new MenuItem("Toggle Floating Icon (⌘⇧T)");
            toggleItem.addActionListener(e -> toggleFloatingIcon());
            popup.add(toggleItem);

            MenuItem openDocItem = new MenuItem("Open Screenshots Document");
            openDocItem.addActionListener(e -> openScreenshotDocument());
            popup.add(openDocItem);

            popup.addSeparator();

            MenuItem exitItem = new MenuItem("Quit");
            exitItem.addActionListener(e -> {
                tray.remove(trayIcon);
                System.exit(0);
            });
            popup.add(exitItem);

            trayIcon.setPopupMenu(popup);

            // Double-click tray icon to take screenshot
            trayIcon.addActionListener(e -> captureAndSaveScreenshot());

            tray.add(trayIcon);
            System.out.println("✓ Menu bar icon added successfully");

        } catch (Exception e) {
            System.err.println("⚠ Could not add menu bar icon: " + e.getMessage());
        }
    }

    private void setupKeyboardShortcut() {
        // Register global key listener
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(new KeyEventDispatcher() {
            @Override
            public boolean dispatchKeyEvent(KeyEvent e) {
                if (e.getID() == KeyEvent.KEY_PRESSED) {
                    // Command+Shift+S for screenshot
                    if (e.getKeyCode() == KeyEvent.VK_S && e.isMetaDown() && e.isShiftDown()) {
                        captureAndSaveScreenshot();
                        return true;
                    }
                    // Command+Shift+T to toggle floating icon
                    if (e.getKeyCode() == KeyEvent.VK_T && e.isMetaDown() && e.isShiftDown()) {
                        toggleFloatingIcon();
                        return true;
                    }
                }
                return false;
            }
        });
    }

    private void toggleFloatingIcon() {
        iconVisible = !iconVisible;
        setVisible(iconVisible);

        String message = iconVisible ? "Floating icon shown" : "Floating icon hidden";
        System.out.println("✓ " + message);

        if (trayIcon != null) {
            trayIcon.displayMessage("AssistiveTouch", message, TrayIcon.MessageType.INFO);
        }
    }

    private void openScreenshotDocument() {
        try {
            File docFile = new File(DESKTOP_PATH + DOC_NAME);
            if (docFile.exists()) {
                Desktop.getDesktop().open(docFile);
                System.out.println("✓ Opening document: " + docFile.getAbsolutePath());
            } else {
                if (trayIcon != null) {
                    trayIcon.displayMessage("AssistiveTouch",
                            "No screenshots yet. Take one first!",
                            TrayIcon.MessageType.INFO);
                }
            }
        } catch (Exception e) {
            System.err.println("❌ Could not open document: " + e.getMessage());
        }
    }

    private void captureAndSaveScreenshot() {
        try {
            System.out.println("📸 Capturing screenshot...");

            // Hide floating icon temporarily
            boolean wasVisible = isVisible();
            setVisible(false);

            // Small delay
            Thread.sleep(300);

            // Capture the ENTIRE screen
            Robot robot = new Robot();
            Rectangle screenRect = new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
            BufferedImage screenshot = robot.createScreenCapture(screenRect);

            // Restore icon visibility
            setVisible(wasVisible);

            System.out.println("✓ Screenshot captured!");

            // Save to Word document
            saveToWordDocument(screenshot);

            // Show notification
            showNotification("Screenshot saved!");

            if (trayIcon != null) {
                trayIcon.displayMessage("Screenshot Saved",
                        "Saved to " + DOC_NAME,
                        TrayIcon.MessageType.INFO);
            }

        } catch (Exception e) {
            System.err.println("❌ Error capturing screenshot: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void showNotification(String message) {
        JWindow notification = new JWindow();
        notification.setAlwaysOnTop(true);

        JLabel label = new JLabel(message);
        label.setFont(new Font("Arial", Font.BOLD, 14));
        label.setForeground(Color.WHITE);
        label.setOpaque(true);
        label.setBackground(new Color(50, 50, 50, 220));
        label.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        notification.add(label);
        notification.pack();

        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        notification.setLocation(screenSize.width - notification.getWidth() - 20, 100);

        notification.setVisible(true);

        Timer timer = new Timer(2000, e -> notification.dispose());
        timer.setRepeats(false);
        timer.start();
    }

    private void saveToWordDocument(BufferedImage screenshot) throws Exception {
        File docFile = new File(DESKTOP_PATH + DOC_NAME);
        XWPFDocument document;

        if (docFile.exists()) {
            FileInputStream fis = new FileInputStream(docFile);
            document = new XWPFDocument(fis);
            fis.close();
        } else {
            document = new XWPFDocument();
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(screenshot, "png", baos);
        ByteArrayInputStream bis = new ByteArrayInputStream(baos.toByteArray());

        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setAlignment(ParagraphAlignment.CENTER);
        XWPFRun run = paragraph.createRun();

        int width = screenshot.getWidth();
        int height = screenshot.getHeight();
        int maxWidth = 450;
        int scaledWidth = Math.min(width, maxWidth);
        int scaledHeight = (int) ((double) height * ((double) scaledWidth / (double) width));

        run.addPicture(bis, XWPFDocument.PICTURE_TYPE_PNG, "screenshot.png",
                Units.toEMU(scaledWidth), Units.toEMU(scaledHeight));

        XWPFParagraph timeParagraph = document.createParagraph();
        timeParagraph.setAlignment(ParagraphAlignment.CENTER);
        XWPFRun timeRun = timeParagraph.createRun();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        timeRun.setText("Screenshot taken: " + sdf.format(new Date()));
        timeRun.setFontSize(10);
        timeRun.setColor("808080");

        document.createParagraph().createRun().addBreak();

        FileOutputStream fos = new FileOutputStream(docFile);
        document.write(fos);
        fos.close();
        document.close();
        bis.close();

        System.out.println("✓ Saved to: " + docFile.getAbsolutePath());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Main floatingTool = new Main();
            floatingTool.setVisible(true);

            System.out.println("==================================");
            System.out.println(" AssistiveTouch Screenshot Tool ");
            System.out.println("==================================");
            System.out.println();
            System.out.println("📸 MENU BAR ICON:");
            System.out.println("   Look for the blue circle in your menu bar (top-right)");
            System.out.println("   Click it for options");
            System.out.println();
            System.out.println("⌨️  KEYBOARD SHORTCUTS:");
            System.out.println("   ⌘⇧S - Take screenshot");
            System.out.println("   ⌘⇧T - Toggle floating icon");
            System.out.println();
            System.out.println("🖱️  FLOATING ICON:");
            System.out.println("   Click to take screenshot");
            System.out.println("   Drag to move");
            System.out.println();
            System.out.println("📄 Screenshots save to: " + DESKTOP_PATH + DOC_NAME);
            System.out.println();
        });
    }
}