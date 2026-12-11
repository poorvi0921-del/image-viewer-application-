import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * ImageViewer - a simple image viewer built with Java Swing.
 *
 * Features:
 *  - Select an image using a file chooser (JFileChooser)
 *  - Display it inside a scroll pane
 *  - Zoom in / zoom out / actual size / fit to window
 *  - Previous / Next image from the same folder
 *  - Status bar showing file name, resolution and zoom level
 *
 * Compile: javac ImageViewer.java
 * Run:     java ImageViewer
 */
public class ImageViewer extends JFrame {

    // ---------- Constants ----------
    private static final String[] EXTENSIONS = {"jpg", "jpeg", "png", "gif", "bmp"};
    private static final double ZOOM_STEP = 1.25;
    private static final double MIN_ZOOM = 0.05;
    private static final double MAX_ZOOM = 10.0;

    // ---------- UI components ----------
    private final JLabel imageLabel = new JLabel("Open an image to get started (Ctrl+O)", SwingConstants.CENTER);
    private final JScrollPane scrollPane = new JScrollPane(imageLabel);
    private final JLabel statusBar = new JLabel(" No image loaded");

    // ---------- Data / state ----------
    private BufferedImage currentImage;      // original, full-size image
    private File currentFile;                // file currently shown
    private List<File> folderImages = new ArrayList<>(); // all images in the same folder
    private int currentIndex = -1;           // position of currentFile in folderImages
    private double zoom = 1.0;               // 1.0 = 100%

    // Remember the last folder the user opened
    private File lastDirectory = null;

    public ImageViewer() {
        super("Image Viewer");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 650);
        setLocationRelativeTo(null); // centre on screen

        buildMenuBar();
        buildLayout();
        setupKeyBindings();
    }

    // =====================================================================
    //  UI construction
    // =====================================================================

    private void buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        // ----- File menu -----
        JMenu fileMenu = new JMenu("File");
        JMenuItem openItem = new JMenuItem("Open...");
        openItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        openItem.addActionListener(e -> openImageDialog());

        JMenuItem exitItem = new JMenuItem("Exit");
        exitItem.addActionListener(e -> System.exit(0));

        fileMenu.add(openItem);
        fileMenu.addSeparator();
        fileMenu.add(exitItem);

        // ----- View menu -----
        JMenu viewMenu = new JMenu("View");
        JMenuItem zoomInItem = new JMenuItem("Zoom In");
        zoomInItem.addActionListener(e -> zoomIn());
        JMenuItem zoomOutItem = new JMenuItem("Zoom Out");
        zoomOutItem.addActionListener(e -> zoomOut());
        JMenuItem actualItem = new JMenuItem("Actual Size (100%)");
        actualItem.addActionListener(e -> actualSize());
        JMenuItem fitItem = new JMenuItem("Fit to Window");
        fitItem.addActionListener(e -> fitToWindow());

        viewMenu.add(zoomInItem);
        viewMenu.add(zoomOutItem);
        viewMenu.add(actualItem);
        viewMenu.add(fitItem);

        // ----- Help menu -----
        JMenu helpMenu = new JMenu("Help");
        JMenuItem aboutItem = new JMenuItem("About");
        aboutItem.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Image Viewer\nBuilt with Java Swing\n\nShortcuts:\n"
                        + "Ctrl+O  Open\n+ / -  Zoom in / out\n0  Actual size\nF  Fit to window\n"
                        + "Left / Right arrow  Previous / Next image",
                "About", JOptionPane.INFORMATION_MESSAGE));
        helpMenu.add(aboutItem);

        menuBar.add(fileMenu);
        menuBar.add(viewMenu);
        menuBar.add(helpMenu);
        setJMenuBar(menuBar);
    }

    private void buildLayout() {
        setLayout(new BorderLayout());

        // ----- Top toolbar with buttons -----
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);

        JButton openBtn = new JButton("Open");
        JButton prevBtn = new JButton("< Prev");
        JButton nextBtn = new JButton("Next >");
        JButton zoomInBtn = new JButton("Zoom +");
        JButton zoomOutBtn = new JButton("Zoom -");
        JButton actualBtn = new JButton("100%");
        JButton fitBtn = new JButton("Fit");

        openBtn.addActionListener(e -> openImageDialog());
        prevBtn.addActionListener(e -> showPrevious());
        nextBtn.addActionListener(e -> showNext());
        zoomInBtn.addActionListener(e -> zoomIn());
        zoomOutBtn.addActionListener(e -> zoomOut());
        actualBtn.addActionListener(e -> actualSize());
        fitBtn.addActionListener(e -> fitToWindow());

        toolBar.add(openBtn);
        toolBar.addSeparator();
        toolBar.add(prevBtn);
        toolBar.add(nextBtn);
        toolBar.addSeparator();
        toolBar.add(zoomInBtn);
        toolBar.add(zoomOutBtn);
        toolBar.add(actualBtn);
        toolBar.add(fitBtn);

        // ----- Centre: image inside a scroll pane -----
        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        imageLabel.setVerticalAlignment(SwingConstants.CENTER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.getHorizontalScrollBar().setUnitIncrement(16);

        // ----- Bottom status bar -----
        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        add(toolBar, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);
    }

    /** Keyboard shortcuts that work anywhere in the window. */
    private void setupKeyBindings() {
        JRootPane root = getRootPane();
        InputMap im = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = root.getActionMap();

        bind(im, am, KeyEvent.VK_RIGHT, "next", this::showNext);
        bind(im, am, KeyEvent.VK_LEFT, "prev", this::showPrevious);
        bind(im, am, KeyEvent.VK_EQUALS, "zoomIn", this::zoomIn);
        bind(im, am, KeyEvent.VK_PLUS, "zoomIn2", this::zoomIn);
        bind(im, am, KeyEvent.VK_MINUS, "zoomOut", this::zoomOut);
        bind(im, am, KeyEvent.VK_0, "actual", this::actualSize);
        bind(im, am, KeyEvent.VK_F, "fit", this::fitToWindow);
    }

    private void bind(InputMap im, ActionMap am, int keyCode, String name, Runnable action) {
        im.put(KeyStroke.getKeyStroke(keyCode, 0), name);
        am.put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    // =====================================================================
    //  File selection and loading
    // =====================================================================

    private void openImageDialog() {
        JFileChooser chooser = new JFileChooser(lastDirectory);
        chooser.setDialogTitle("Select an image");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter(
                "Image files (jpg, jpeg, png, gif, bmp)", EXTENSIONS));

        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File selected = chooser.getSelectedFile();
            lastDirectory = selected.getParentFile();
            loadImage(selected);
        }
    }

    private void loadImage(File file) {
        try {
            BufferedImage img = ImageIO.read(file);
            if (img == null) {
                // ImageIO returns null when the file isn't a supported image
                showError("This file is not a supported image:\n" + file.getName());
                return;
            }
            currentImage = img;
            currentFile = file;
            buildFolderList(file);
            fitToWindow(); // nice default: show the whole image
        } catch (IOException ex) {
            showError("Could not read the image:\n" + ex.getMessage());
        }
    }

    /** Collects all images in the same folder so Next/Previous work. */
    private void buildFolderList(File file) {
        File dir = file.getParentFile();
        File[] files = (dir == null) ? null : dir.listFiles(f -> f.isFile() && isImageFile(f.getName()));

        folderImages = new ArrayList<>();
        if (files != null) {
            Arrays.sort(files, Comparator.comparing(f -> f.getName().toLowerCase()));
            folderImages.addAll(Arrays.asList(files));
        }
        currentIndex = folderImages.indexOf(file);
    }

    private boolean isImageFile(String name) {
        String lower = name.toLowerCase();
        for (String ext : EXTENSIONS) {
            if (lower.endsWith("." + ext)) {
                return true;
            }
        }
        return false;
    }

    // =====================================================================
    //  Navigation (previous / next)
    // =====================================================================

    private void showNext() {
        if (folderImages.isEmpty()) return;
        currentIndex = (currentIndex + 1) % folderImages.size(); // wrap around
        loadImageKeepingList(folderImages.get(currentIndex));
    }

    private void showPrevious() {
        if (folderImages.isEmpty()) return;
        currentIndex = (currentIndex - 1 + folderImages.size()) % folderImages.size();
        loadImageKeepingList(folderImages.get(currentIndex));
    }

    /** Loads an image without rebuilding the folder list. */
    private void loadImageKeepingList(File file) {
        try {
            BufferedImage img = ImageIO.read(file);
            if (img == null) {
                showError("Not a supported image:\n" + file.getName());
                return;
            }
            currentImage = img;
            currentFile = file;
            fitToWindow();
        } catch (IOException ex) {
            showError("Could not read the image:\n" + ex.getMessage());
        }
    }

    // =====================================================================
    //  Zoom and display
    // =====================================================================

    private void zoomIn() {
        if (currentImage == null) return;
        zoom = Math.min(MAX_ZOOM, zoom * ZOOM_STEP);
        updateDisplay();
    }

    private void zoomOut() {
        if (currentImage == null) return;
        zoom = Math.max(MIN_ZOOM, zoom / ZOOM_STEP);
        updateDisplay();
    }

    private void actualSize() {
        if (currentImage == null) return;
        zoom = 1.0;
        updateDisplay();
    }

    private void fitToWindow() {
        if (currentImage == null) return;
        Dimension view = scrollPane.getViewport().getExtentSize();
        double zx = (double) view.width / currentImage.getWidth();
        double zy = (double) view.height / currentImage.getHeight();
        zoom = Math.min(zx, zy);
        zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom));
        updateDisplay();
    }

    /** Scales the original image by the current zoom and shows it. */
    private void updateDisplay() {
        if (currentImage == null) return;

        int w = Math.max(1, (int) (currentImage.getWidth() * zoom));
        int h = Math.max(1, (int) (currentImage.getHeight() * zoom));

        Image scaled = currentImage.getScaledInstance(w, h, Image.SCALE_SMOOTH);
        imageLabel.setText(null);
        imageLabel.setIcon(new ImageIcon(scaled));
        imageLabel.revalidate();
        imageLabel.repaint();

        updateStatusBar();
    }

    private void updateStatusBar() {
        String position = folderImages.isEmpty() ? "" :
                String.format("  |  %d of %d", currentIndex + 1, folderImages.size());
        statusBar.setText(String.format(" %s  |  %d x %d px  |  Zoom: %d%%%s",
                currentFile.getName(),
                currentImage.getWidth(),
                currentImage.getHeight(),
                Math.round(zoom * 100),
                position));
        setTitle("Image Viewer - " + currentFile.getName());
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    // =====================================================================
    //  Entry point
    // =====================================================================

    public static void main(String[] args) {
        // Swing GUIs must be created on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // fall back to the default look and feel
            }
            new ImageViewer().setVisible(true);
        });
    }
}