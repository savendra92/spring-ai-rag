package com.savendra.springAiRag.document;

public record DocumentIngestionResponse(
        String filename,
        String fileType,
        int chunkCount
) {
}
