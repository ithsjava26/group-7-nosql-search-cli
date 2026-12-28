package com.example.ingest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

public class DocumentLoader {

    // MongoDB cannot store documents larger than 16 MB
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    public record SkippedFile(Path path, String reason) {
    }

    public record Result(List<SourceDocument> documents, List<SkippedFile> skipped) {
    }

    public Result load(Path input) {
        if (!Files.exists(input)) {
            throw new IllegalArgumentException("Path does not exist: " + input);
        }
        Result result = new Result(new ArrayList<>(), new ArrayList<>());
        SimpleFileVisitor<Path> visitor = new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                read(file, result);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException e) {
                result.skipped().add(new SkippedFile(file, "could not be read"));
                return FileVisitResult.CONTINUE;
            }
        };
        try {
            // Visits a single file, or everything below a directory, including linked folders and Windows junctions
            Files.walkFileTree(input, EnumSet.of(FileVisitOption.FOLLOW_LINKS), Integer.MAX_VALUE, visitor);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + input, e);
        }
        return result;
    }

    private void read(Path file, Result result) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (!name.endsWith(".txt") && !name.endsWith(".md")) {
            result.skipped().add(new SkippedFile(file, "unsupported file type (only .txt and .md)"));
            return;
        }
        try {
            Path realPath = file.toRealPath();
            if (Files.size(realPath) > MAX_FILE_SIZE) {
                result.skipped().add(new SkippedFile(file, "file is larger than 10 MB"));
                return;
            }
            byte[] bytes = Files.readAllBytes(realPath);
            String content = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            // Some Windows editors put an invisible byte order mark first in the file
            if (content.startsWith("\uFEFF")) {
                content = content.substring(1);
            }
            if (content.isBlank()) {
                result.skipped().add(new SkippedFile(file, "file is empty"));
                return;
            }
            result.documents().add(new SourceDocument(
                    realPath.toString(), realPath.getFileName().toString(), content, sha256(bytes)));
        } catch (CharacterCodingException e) {
            result.skipped().add(new SkippedFile(file, "not valid UTF-8 text"));
        } catch (IOException e) {
            result.skipped().add(new SkippedFile(file, "could not be read"));
        }
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
