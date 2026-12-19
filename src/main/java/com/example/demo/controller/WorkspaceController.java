package com.example.demo.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RestController
@RequestMapping("/api")
public class WorkspaceController {

    private final Path workspace =
            Path.of("generated-sites").toAbsolutePath().normalize();

    private final String appName;
    private final String modelName;

    public WorkspaceController(
            @Value("${spring.application.name:demo}") String appName,
            @Value("${spring.ai.openai.chat.options.model:deepseek-ai-deepseek-v4-1-flash-1017}") String modelName) {
        this.appName = appName;
        this.modelName = modelName;
        try {
            Files.createDirectories(workspace);
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize generated-sites directory", e);
        }
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        List<Map<String, String>> tools = List.of(
                Map.of("id", "calculator", "name", "Calculator", "description", "Add, subtract, multiply, divide"),
                Map.of("id", "currency", "name", "Currency Exchange", "description", "Live rates via Frankfurter API"),
                Map.of("id", "website", "name", "Website Builder", "description", "Reads & writes HTML/CSS/JS files")
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "online");
        response.put("appName", appName);
        response.put("model", modelName);
        response.put("tools", tools);
        return response;
    }

    @GetMapping("/sites")
    public List<Map<String, Object>> listSites() {
        if (!Files.exists(workspace)) {
            return List.of();
        }

        try (Stream<Path> stream = Files.list(workspace)) {
            List<Map<String, Object>> sites = new ArrayList<>();
            for (Path dir : stream.filter(Files::isDirectory).toList()) {
                sites.add(describeSite(dir));
            }
            sites.sort((a, b) -> {
                boolean aReady = Boolean.TRUE.equals(a.get("hasIndex"));
                boolean bReady = Boolean.TRUE.equals(b.get("hasIndex"));
                if (aReady != bReady) {
                    return aReady ? -1 : 1;
                }
                long aTime = ((Number) a.get("lastModified")).longValue();
                long bTime = ((Number) b.get("lastModified")).longValue();
                return Long.compare(bTime, aTime);
            });
            return sites;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to list generated sites", e);
        }
    }

    @GetMapping("/sites/{site}/files/{*filePath}")
    public ResponseEntity<byte[]> serveSiteFile(
            @PathVariable String site,
            @PathVariable String filePath) {

        Path siteDir = resolveSiteDir(site);
        String relative = sanitizeRelative(filePath);
        if (relative.isEmpty()) {
            relative = "index.html";
        }
        Path target = resolveInside(siteDir, relative);
        if (!Files.exists(target) || Files.isDirectory(target)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found: " + relative);
        }

        try {
            byte[] bytes = Files.readAllBytes(target);
            MediaType contentType = detectMediaType(relative);
            return ResponseEntity.ok()
                    .contentType(contentType)
                    .header(HttpHeaders.CACHE_CONTROL, "no-store")
                    .body(bytes);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read file", e);
        }
    }

    @GetMapping("/sites/{site}/source")
    public Map<String, Object> readSiteSource(
            @PathVariable String site,
            @RequestParam("path") String path) {

        Path siteDir = resolveSiteDir(site);
        String relative = sanitizeRelative(path);
        Path target = resolveInside(siteDir, relative);
        if (!Files.exists(target) || Files.isDirectory(target)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found: " + relative);
        }

        try {
            String content = Files.readString(target, StandardCharsets.UTF_8);
            long size = Files.size(target);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("site", site);
            result.put("path", relative);
            result.put("size", size);
            result.put("content", content);
            return result;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read source file", e);
        }
    }

    @GetMapping("/sites/{site}/download")
    public ResponseEntity<byte[]> downloadSite(@PathVariable String site) {
        Path siteDir = resolveSiteDir(site);
        if (!Files.exists(siteDir)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Site not found: " + site);
        }

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(baos);
             Stream<Path> walk = Files.walk(siteDir)) {

            for (Path p : walk.filter(Files::isRegularFile).sorted().toList()) {
                String entryName = siteDir.relativize(p).toString().replace('\\', '/');
                zos.putNextEntry(new ZipEntry(entryName));
                Files.copy(p, zos);
                zos.closeEntry();
            }
            zos.finish();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDisposition(ContentDisposition.attachment().filename(site + ".zip").build());
            return new ResponseEntity<>(baos.toByteArray(), headers, HttpStatus.OK);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to archive site", e);
        }
    }

    @DeleteMapping("/sites/{site}")
    public ResponseEntity<Void> deleteSite(@PathVariable String site) {
        Path siteDir = resolveSiteDir(site);
        if (!Files.exists(siteDir)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Site not found: " + site);
        }

        try (Stream<Path> walk = Files.walk(siteDir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to delete site", e);
        }
    }

    private Map<String, Object> describeSite(Path dir) throws IOException {
        String name = dir.getFileName().toString();
        List<Map<String, Object>> files = new ArrayList<>();
        long totalBytes = 0;
        long lastModified = Files.getLastModifiedTime(dir).toMillis();
        boolean hasIndex = false;

        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.filter(Files::isRegularFile).sorted().toList()) {
                String rel = dir.relativize(p).toString().replace('\\', '/');
                long size = Files.size(p);
                long mod = Files.getLastModifiedTime(p).toMillis();
                totalBytes += size;
                if (mod > lastModified) {
                    lastModified = mod;
                }
                if (rel.equalsIgnoreCase("index.html")) {
                    hasIndex = true;
                }
                Map<String, Object> fileInfo = new LinkedHashMap<>();
                fileInfo.put("path", rel);
                fileInfo.put("size", size);
                fileInfo.put("extension", getExtension(rel));
                files.add(fileInfo);
            }
        }

        Map<String, Object> info = new LinkedHashMap<>();
        info.put("name", name);
        info.put("hasIndex", hasIndex);
        info.put("fileCount", files.size());
        info.put("totalBytes", totalBytes);
        info.put("lastModified", lastModified);
        info.put("previewUrl", hasIndex ? "/api/sites/" + name + "/files/index.html" : null);
        info.put("files", files);
        return info;
    }

    private Path resolveSiteDir(String site) {
        if (site == null || site.isBlank() || site.contains("/") || site.contains("\\") || site.contains("..")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid site name");
        }
        Path resolved = workspace.resolve(site).normalize();
        if (!resolved.startsWith(workspace) || resolved.equals(workspace)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid site path");
        }
        return resolved;
    }

    private Path resolveInside(Path base, String relative) {
        Path resolved = base.resolve(relative).normalize();
        if (!resolved.startsWith(base)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file path");
        }
        return resolved;
    }

    private String sanitizeRelative(String path) {
        if (path == null) {
            return "";
        }
        String cleaned = path.replace('\\', '/');
        while (cleaned.startsWith("/")) {
            cleaned = cleaned.substring(1);
        }
        return cleaned;
    }

    private String getExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        return idx >= 0 ? filename.substring(idx + 1).toLowerCase(Locale.ROOT) : "";
    }

    private MediaType detectMediaType(String filename) {
        return switch (getExtension(filename)) {
            case "html", "htm" -> new MediaType("text", "html", StandardCharsets.UTF_8);
            case "css" -> new MediaType("text", "css", StandardCharsets.UTF_8);
            case "js", "mjs" -> new MediaType("text", "javascript", StandardCharsets.UTF_8);
            case "json" -> MediaType.APPLICATION_JSON;
            case "svg" -> new MediaType("image", "svg+xml");
            case "png" -> MediaType.IMAGE_PNG;
            case "jpg", "jpeg" -> MediaType.IMAGE_JPEG;
            case "gif" -> MediaType.IMAGE_GIF;
            case "webp" -> new MediaType("image", "webp");
            case "ico" -> new MediaType("image", "x-icon");
            case "woff2" -> new MediaType("font", "woff2");
            case "woff" -> new MediaType("font", "woff");
            case "txt", "md" -> new MediaType("text", "plain", StandardCharsets.UTF_8);
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
    }
}
