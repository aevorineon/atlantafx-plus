/* SPDX-License-Identifier: MIT */

package atlantafx.sampler.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class IOUtils {

    public IOUtils() {
        // utility
    }

    /**
     * 递减删除目录及其全部内容。
     */
    public static void deleteDirectory(Path directory) throws IOException {
        try (Stream<Path> stream = Files.walk(directory)) {
            List<Path> paths = stream.sorted(Comparator.reverseOrder()).toList();
            for (var path : paths) {
                Files.delete(path);
            }
        }
    }

    /**
     * 提取一个 ZIP 归档到指定的目标目录。
     * 删除提取的目标根文件夹,如果在提取前已存在。
     *
     * @param zipFile   路径到 ZIP文件
     * @param targetDir 目标文件夹
     * @return targetDirectory 内提取出根目录的路径
     */
    public static Path extractZipArchive(Path zipFile, Path targetDir) throws IOException {
        Path rootExtractedDir = null;

        try (InputStream fis = Files.newInputStream(zipFile);
             ZipInputStream zis = new ZipInputStream(fis)) {

            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                Path resolvedPath = targetDir.resolve(entry.getName()).normalize();

                if (!resolvedPath.startsWith(targetDir.normalize())) {
                    throw new IOException("Bad zip entry path (Zip Slip attack detected): " + entry.getName());
                }

                if (rootExtractedDir == null) {
                    Path relativePath = targetDir.relativize(resolvedPath);
                    if (relativePath.getNameCount() > 0) {
                        rootExtractedDir = targetDir.resolve(relativePath.getName(0));
                        // 在解开前删除已有目录
                        if (Files.exists(rootExtractedDir)) {
                            IOUtils.deleteDirectory(rootExtractedDir);
                        }
                    }
                }

                if (entry.isDirectory()) {
                    Files.createDirectories(resolvedPath);
                } else {
                    Files.createDirectories(resolvedPath.getParent());
                    try (OutputStream os = Files.newOutputStream(resolvedPath)) {
                        zis.transferTo(os);
                    }
                }
                zis.closeEntry();
            }
        }

        return rootExtractedDir != null ? rootExtractedDir : targetDir;
    }
}
