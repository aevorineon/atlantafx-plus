/* SPDX-License-Identifier: MIT */

package atlantafx.sampler.util;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 用于获取 GitHub 寄存器最新版本的功能类。
 */
public class GitHubDownloader {

    private static final String GITHUB_API_URL = "https://api.github.com/repos/%s/%s/releases/latest";
    private static final String DOWNLOAD_LINK_FORMAT = "https://github.com/%s/%s/archive/refs/tags/%s.zip";
    private static final Pattern TAG_NAME_PATTERN = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]+)\"");

    private final HttpClient httpClient;

    public GitHubDownloader() {
        this.httpClient = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    }

    /**
     * 下载并提取给定的 GitHub 仓库的最新发布存档。
     *
     * @param owner     存储器所有者
     * @param repo      仓库名称
     * @param targetDir 要提取归档的目录
     * @return 提取内容的根目录路径
     */
    public Path downloadLatestRelease(String owner, String repo, Path targetDir)
        throws IOException, InterruptedException {

        if (Files.notExists(targetDir)) {
            Files.createDirectories(targetDir);
        }

        String latestTag = fetchLatestTagName(owner, repo);
        String downloadUrl = String.format(DOWNLOAD_LINK_FORMAT, owner, repo, latestTag);
        Path zipFile = targetDir.resolve(String.format("%s-%s.zip", repo, latestTag));

        try {
            if (Files.notExists(zipFile)) {
                downloadFile(downloadUrl, zipFile);
            }

            return IOUtils.extractZipArchive(zipFile, targetDir);
        } finally {
            Files.deleteIfExists(zipFile);
        }
    }

    /**
     * 查询 GitHub REST API 以获取最新发行的标签名。
     *
     * @param owner 存储器所有者
     * @param repo  仓库名称
     * @return 最近的标签名称 (e.g. "v1.0.0" )
     */
    public String fetchLatestTagName(String owner, String repo)
        throws IOException, InterruptedException {

        String apiUrl = String.format(GITHUB_API_URL, owner, repo);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(apiUrl))
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "mkpaz/atlantafx")
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IOException(
                "Failed to fetch release info from GitHub API. HTTP status: %d, body: '%s'.".formatted(
                    response.statusCode(), response.body()
                )
            );
        }

        Matcher matcher = TAG_NAME_PATTERN.matcher(response.body());
        if (matcher.find()) {
            return matcher.group(1);
        } else {
            throw new IOException("Unable to parse 'tag_name' from GitHub API response.");
        }
    }

    private void downloadFile(String downloadUrl, Path destinationPath) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(downloadUrl))
            .header("User-Agent", "mkpaz/atlantafx")
            .GET()
            .build();

        HttpResponse<Path> response = httpClient.send(request, HttpResponse.BodyHandlers.ofFile(destinationPath));

        if (response.statusCode() != 200) {
            // 如果服务器返回出错,删除不完整或损坏的文件
            Files.deleteIfExists(destinationPath);

            throw new IOException(
                "Failed to download release from '%s'. HTTP status: %d".formatted(downloadUrl, response.statusCode())
            );
        }
    }
}