package com.savendra.springAiRag.controller;


import io.swagger.v3.oas.annotations.Parameter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
public class RagController {

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

//    private final String system = """
//            Rule:
//            Always keep answer less than 100 words.
//            Don't response to offensive words.
//            """;

@PostMapping("/chat")
    public String chat(@RequestParam("query") String query ){

    //float[] embed = embeddingModel.embed(query);
    //log.info(Arrays.toString(embed));
     //vectorStore.add(List.of(new Document(query)));

   String systemContext = getContext(query);

    return chatClient
            .prompt()
            .system(systemContext)
            .user(query)
            .call()
            .content();


}

    private String getContext(String query) {
        List<Document> documents = vectorStore
                .similaritySearch(
                        SearchRequest
                                .builder()
                                .query(query)
                                .topK(3)
                                .similarityThreshold(.65)
                                .build()
                );

        String context = documents
                .stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n"));

        String system = """
            Answer the question only using the provided context.
            If the answer is not in the context, say you don't know.

            Context:
            %s
            """.formatted(context);

        return system;
    }

    @PostMapping("/chat-stream")
    public Flux<String> chatStream(@RequestParam("query") String query ){

        String systemContext = getContext(query);

        return chatClient
                .prompt()
                .system(systemContext)
                .user(query)
                .stream()
                .content();


    }

}

