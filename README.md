package backend;

/**
 * Simple data class (model) that holds details about the image being shown.
 */
public class ImageInfo {
    private final String name;
    private final int width;
    private final int height;
    private final long sizeInBytes;

    public ImageInfo(String name, int width, int height, long sizeInBytes) {
        this.name = name;
        this.width = width;
        this.height = height;
        this.sizeInBytes = sizeInBytes;
    }

    public String getName() { return name; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public long getSizeInBytes() { return sizeInBytes; }

    /** Returns the file size as a readable string, e.g. "245.3 KB". */
    public String getReadableSize() {
        if (sizeInBytes < 1024) {
            return sizeInBytes + " B";
        } else if (sizeInBytes < 1024 * 1024) {
            return String.format("%.1f KB", sizeInBytes / 1024.0);
        }
        return String.format("%.2f MB", sizeInBytes / (1024.0 * 1024.0));
    }
}
