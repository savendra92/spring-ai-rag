package com.savendra.springAiRag.document;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DocumentIngestionService {

    private static final int CHUNK_WORDS = 300;
    private static final int CHUNK_OVERLAP_WORDS = 50;

    private final VectorStore vectorStore;

    public DocumentIngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public DocumentIngestionResponse ingest(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is required");
        }

        String filename = file.getOriginalFilename() == null ? "uploaded-file" : file.getOriginalFilename();
        String extension = getExtension(filename);

        String content = switch (extension) {
            case "txt", "md" -> new String(file.getBytes(), StandardCharsets.UTF_8);
            case "pdf" -> PdfTextExtractor.extract(file.getBytes());
            default -> throw new IllegalArgumentException("Unsupported file type: " + extension);
        };

        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("File does not contain readable text");
        }

        List<Document> documents = chunk(content, filename, extension);
        vectorStore.add(documents);

        return new DocumentIngestionResponse(filename, extension, documents.size());
    }

    private String getExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        if (lastDot < 0 || lastDot == filename.length() - 1) {
            return "";
        }
        return filename.substring(lastDot + 1).toLowerCase();
    }

    private List<Document> chunk(String content, String filename, String extension) {
        String[] words = content.strip().split("\\s+");
        List<Document> documents = new ArrayList<>();

        for (int start = 0; start < words.length; start += CHUNK_WORDS - CHUNK_OVERLAP_WORDS) {
            int end = Math.min(start + CHUNK_WORDS, words.length);
            String chunkText = String.join(" ", List.of(words).subList(start, end));

            documents.add(new Document(chunkText, Map.of(
                    "source", filename,
                    "fileType", extension,
                    "chunkIndex", documents.size()
            )));

            if (end == words.length) {
                break;
            }
        }

        int chunkTotal = documents.size();
        return documents.stream()
                .map(document -> new Document(document.getText(), enrichMetadata(document, chunkTotal)))
                .toList();
    }

    private Map<String, Object> enrichMetadata(Document document, int chunkTotal) {
        var metadata = new HashMap<>(document.getMetadata());
        metadata.put("chunkTotal", chunkTotal);
        return metadata;
    }
}
