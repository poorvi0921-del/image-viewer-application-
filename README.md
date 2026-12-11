package backend;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * BACKEND / business logic of the Image Viewer.
 * It knows nothing about Swing buttons or windows. It only:
 *  - validates and loads image files
 *  - keeps the list of images in the current folder
 *  - moves to the next / previous image
 *  - rotates images
 */
public class ImageService {

    public static final String[] SUPPORTED_EXTENSIONS = {"jpg", "jpeg", "png", "gif", "bmp"};

    private final List<File> images = new ArrayList<>();
    private int currentIndex = -1;

    // ---------- File validation and loading ----------

    public boolean isSupported(File file) {
        if (file == null || !file.isFile()) {
            return false;
        }
        String name = file.getName().toLowerCase();
        for (String ext : SUPPORTED_EXTENSIONS) {
            if (name.endsWith("." + ext)) {
                return true;
            }
        }
        return false;
    }

    /** Reads an image from disk. Throws IOException if the file is not a valid image. */
    public BufferedImage loadImage(File file) throws IOException {
        BufferedImage img = ImageIO.read(file);
        if (img == null) {
            throw new IOException("'" + file.getName() + "' is not a valid or supported image.");
        }
        return img;
    }

    public ImageInfo buildInfo(File file, BufferedImage img) {
        return new ImageInfo(file.getName(), img.getWidth(), img.getHeight(), file.length());
    }

    // ---------- Folder handling ----------

    /** Opens one image and loads all the other images from the same folder for navigation. */
    public void openFile(File file) {
        File absolute = file.getAbsoluteFile();
        loadFolder(absolute.getParentFile());
        currentIndex = images.indexOf(absolute);
        if (currentIndex < 0) {
            images.add(absolute);
            currentIndex = images.size() - 1;
        }
    }

    /** Opens a folder. Returns false if the folder has no supported images. */
    public boolean openFolder(File folder) {
        loadFolder(folder.getAbsoluteFile());
        currentIndex = images.isEmpty() ? -1 : 0;
        return !images.isEmpty();
    }

    private void loadFolder(File folder) {
        images.clear();
        File[] files = folder.listFiles();
        if (files == null) {
            return;
        }
        Arrays.sort(files, Comparator.comparing(f -> f.getName().toLowerCase()));
        for (File f : files) {
            if (isSupported(f)) {
                images.add(f);
            }
        }
    }

    // ---------- Navigation ----------

    public boolean hasImages() {
        return currentIndex >= 0 && !images.isEmpty();
    }

    public File getCurrentFile() {
        return hasImages() ? images.get(currentIndex) : null;
    }

    /** Moves forward (wraps around to the first image after the last one). */
    public File next() {
        if (!hasImages()) return null;
        currentIndex = (currentIndex + 1) % images.size();
        return images.get(currentIndex);
    }

    /** Moves backward (wraps around to the last image from the first one). */
    public File previous() {
        if (!hasImages()) return null;
        currentIndex = (currentIndex - 1 + images.size()) % images.size();
        return images.get(currentIndex);
    }

    public int getCurrentPosition() { return currentIndex + 1; }   // 1-based for display
    public int getTotalImages() { return images.size(); }

    // ---------- Image manipulation ----------

    /** Rotates an image by 90 degrees clockwise (clockwise = true) or anti-clockwise. */
    public BufferedImage rotate(BufferedImage src, boolean clockwise) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage dest = new BufferedImage(h, w, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = dest.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if (clockwise) {
            g.translate(h, 0);
            g.rotate(Math.PI / 2);
        } else {
            g.translate(0, w);
            g.rotate(-Math.PI / 2);
        }
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return dest;
    }
}
