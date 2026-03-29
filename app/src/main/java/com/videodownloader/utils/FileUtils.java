package com.videodownloader.utils;

import android.content.Context;
import android.os.Environment;
import java.io.File;

public class FileUtils {

    public static File getOutputFile(Context ctx, String fileName) {
        File dir = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS);
        File appDir = new File(dir, "VideoDownloader");
        if (!appDir.exists()) appDir.mkdirs();
        return new File(appDir, fileName);
    }

    public static void deletePartial(Context ctx, long taskId) {
        File dir = new File(
                Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS),
                "VideoDownloader");
        if (!dir.exists()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.getName().contains(String.valueOf(taskId))) {
                f.delete();
            }
        }
    }

    public static String formatSize(long bytes) {
        if (bytes <= 0)            return "0 B";
        if (bytes < 1024)          return bytes + " B";
        if (bytes < 1024 * 1024)   return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }
}
