package com.yis;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * 纯文本读写工具。
 *
 * <p>项目的数据文件统一按 UTF-8 写入；读取时先按 UTF-8 严格解码，失败再按
 * GB18030（兼容旧版中文 Windows 写出的数据）重试。这样既不会因为 JVM 默认编码
 * 不同把中文读成问号，也能兼容历史数据。</p>
 */
final class TextIO {
    private static final Charset UTF8 = StandardCharsets.UTF_8;
    private static final Charset GB18030 = Charset.forName("GB18030");

    private TextIO() {
    }

    static List<String> readLines(File file) {
        if (file == null || !file.isFile()) {
            return new ArrayList<>();
        }
        try {
            return stripBom(Files.readAllLines(file.toPath(), UTF8));
        } catch (CharacterCodingException e) {
            Logger.log("检测到非 UTF-8 文本，按 GB18030 兼容读取");
        } catch (IOException e) {
            Logger.log("读取文本文件失败（" + e.getClass().getSimpleName() + "）");
            return new ArrayList<>();
        }
        try {
            return stripBom(Files.readAllLines(file.toPath(), GB18030));
        } catch (IOException e) {
            Logger.log("按 GB18030 读取文本文件也失败（" + e.getClass().getSimpleName() + "）");
            return new ArrayList<>();
        }
    }

    static void writeLines(File file, List<String> lines) {
        if (file == null) {
            return;
        }
        Path path = file.toPath();
        try {
            if (file.getParentFile() != null) {
                file.getParentFile().mkdirs();
            }
            try (BufferedWriter writer = Files.newBufferedWriter(path, UTF8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE)) {
                for (String line : lines) {
                    writer.write(line == null ? "" : line);
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            Logger.log("写入文本文件失败（" + e.getClass().getSimpleName() + "）");
        }
    }

    private static List<String> stripBom(List<String> lines) {
        if (!lines.isEmpty()) {
            String first = lines.get(0);
            if (first != null && !first.isEmpty() && first.charAt(0) == '\uFEFF') {
                lines.set(0, first.substring(1));
            }
        }
        return lines;
    }
}
