package cn.gudeyou.service;

import cn.gudeyou.entity.Image;
import cn.gudeyou.mapper.ImageMapper;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import static cn.gudeyou.service.Store.error;

@Service
class Images {
    private final ImageMapper mapper;
    private final Path root;

    Images(ImageMapper mapper, @Value("${gudeyou.images.directory}") String directory) {
        this.mapper = mapper;
        this.root = Paths.get(directory).normalize();
    }

    private String extension(byte[] bytes) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw error(400, "请选择有效的 JPG 或 PNG 图片");
            ImageReader reader = readers.next();
            try {
                reader.setInput(input);
                String format = reader.getFormatName();
                if (!"JPEG".equalsIgnoreCase(format) && !"PNG".equalsIgnoreCase(format))
                    throw error(400, "仅支持 JPG 和 PNG 图片");
                if ((long)reader.getWidth(0) * reader.getHeight(0) > 16000000L)
                    throw error(400, "图片最多支持 1600 万像素");
                reader.read(0).flush();
                return "PNG".equalsIgnoreCase(format) ? "png" : "jpg";
            } catch (IOException ex) {
                throw error(400, "无法读取图片内容");
            } finally {
                reader.dispose();
            }
        }
    }

    String upload(MultipartFile file) throws IOException {
        if (file.isEmpty() || file.getSize() > 8L * 1024 * 1024) throw error(400, "请选择 8 MB 以内的图片");
        byte[] bytes = file.getBytes();
        String ext = extension(bytes);
        String folder = LocalDate.now(ZoneId.of("Asia/Shanghai")).toString();
        Path dir = Files.createDirectories(root.resolve(folder));
        while (true) {
            String id = UUID.randomUUID().toString().replace("-", "");
            Path path = dir.resolve(id + "." + ext);
            try {
                Files.createFile(path);
            } catch (FileAlreadyExistsException collision) {
                continue;
            }
            try {
                Files.write(path, bytes, StandardOpenOption.WRITE);
                Image image = new Image();
                image.id = id;
                image.folder = folder;
                image.extension = ext;
                mapper.insert(image);
                return id;
            } catch (DuplicateKeyException collision) {
                Files.deleteIfExists(path);
            } catch (IOException | RuntimeException failure) {
                Files.deleteIfExists(path);
                throw failure;
            }
        }
    }

    ResponseEntity<FileSystemResource> read(String id) {
        if (!isId(id)) throw error(404, "图片不存在");
        Image record = mapper.selectById(id);
        if (record == null) throw error(404,"图片不存在");
        String ext = record.extension;
        Path file = root.resolve(record.folder).resolve(id + "." + ext);
        if (!Files.isRegularFile(file)) throw error(404, "图片文件不存在");
        return ResponseEntity.ok().header("X-Content-Type-Options", "nosniff")
                .header("Content-Type", "png".equals(ext) ? "image/png" : "image/jpeg")
                .body(new FileSystemResource(file.toFile()));
    }

    static boolean isId(String value) { return value != null && value.matches("[a-f0-9]{32}"); }

    String requireId(String value) {
        if (!isId(value) || mapper.selectById(value) == null)
            throw error(400, "图片文件 ID 无效");
        return value;
    }

    static Map<String,Object> present(Map<String,Object> row) {
        String cover = Objects.toString(row.get("cover"), "");
        row.put("cover_id", isId(cover) ? cover : "");
        if (isId(cover)) row.put("cover", "/api/images/" + cover);
        String details = Objects.toString(row.get("detail_images"), "");
        row.put("detail_images", details.isEmpty() ? Collections.emptyList() : Arrays.asList(details.split(",")));
        return row;
    }

    static List<Map<String,Object>> presentList(List<Map<String,Object>> rows) {
        rows.forEach(Images::present);
        return rows;
    }
}
