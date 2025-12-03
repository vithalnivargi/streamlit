//package com.acceleratedinsight.supplierclassification.service;
//
//import com.acceleratedinsight.supplierclassification.config.ExternalApiConfig;
//import com.acceleratedinsight.supplierclassification.entity.*;
//import com.acceleratedinsight.supplierclassification.repository.*;
//import com.acceleratedinsight.supplierclassification.util.TokenCounter;
//import com.fasterxml.jackson.core.JsonProcessingException;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.theokanning.openai.completion.chat.ChatCompletionRequest;
//import com.theokanning.openai.completion.chat.ChatCompletionResult;
//import com.theokanning.openai.completion.chat.ChatMessage;
//import com.theokanning.openai.service.OpenAiService;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.retry.annotation.Backoff;
//import org.springframework.retry.annotation.Retryable;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.time.Duration;
//import java.time.Instant;
//import java.util.*;
//import java.util.concurrent.CompletableFuture;
//import java.util.stream.Collectors;
//
//@Service
//@Slf4j
//@RequiredArgsConstructor
//public class ClassificationService {
//
//    private final ExternalApiConfig apiConfig;
//    private final SupplierRepository supplierRepository;
//    private final ClassificationRepository classificationRepository;
//    private final TaxonomyRepository taxonomyRepository;
//    private final TokenCounter tokenCounter;
//    private final ObjectMapper objectMapper;
//
//    private OpenAiService openAiService;
//
//    @jakarta.annotation.PostConstruct
//    public void init() {
//        this.openAiService = new OpenAiService(apiConfig.getOpenAiApiKey(),
//            Duration.ofSeconds(apiConfig.getOpenAiTimeoutSeconds()));
//    }
//
//    @Transactional
//    public Classification classifySupplier(Supplier supplier, boolean useGpt4) {
//        log.info("Starting classification for supplier: {}", supplier.getName());
//
//        try {
//            // Check if already classified
//            Optional<Classification> existing = classificationRepository
//                .findPrimaryBySupplier(supplier);
//            if (existing.isPresent()) {
//                log.info("Classification already exists for supplier: {}", supplier.getName());
//                return existing.get();
//            }
//
//            // Get taxonomy for classification
//            List<Taxonomy> taxonomyList = taxonomyRepository.findAllActive();
//            if (taxonomyList.isEmpty()) {
//                throw new RuntimeException("No taxonomy available for classification");
//            }
//
//            // Build prompt
//            String prompt = buildClassificationPrompt(supplier, taxonomyList);
//
//            // Call OpenAI API
//            ClassificationResponse response = performClassification(prompt, useGpt4);
//
//            // Parse and save classification
//            Classification classification = parseClassificationResponse(supplier, response, useGpt4);
//            classification = classificationRepository.save(classification);
//
//            // Update supplier status
//            supplier.setProcessingStatus(Supplier.ProcessingStatus.CLASSIFIED);
//            supplierRepository.save(supplier);
//
//            return classification;
//
//        } catch (Exception e) {
//            log.error("Error classifying supplier: {}", supplier.getName(), e);
//            supplier.setProcessingStatus(Supplier.ProcessingStatus.FAILED);
//            supplierRepository.save(supplier);
//            throw new RuntimeException("Failed to classify supplier", e);
//        }
//    }
//
//    private String buildClassificationPrompt(Supplier supplier, List<Taxonomy> taxonomyList) {
//        StringBuilder prompt = new StringBuilder();
//
//        prompt.append("You are an AI assistant specializing in supplier classification. ");
//        prompt.append("Please classify the following supplier based on the provided information ");
//        prompt.append("and taxonomy categories.\n\n");
//
//        // Add supplier information
//        prompt.append("SUPPLIER INFORMATION:\n");
//        prompt.append("Name: ").append(supplier.getName()).append("\n");
//
//        if (supplier.getEnrichmentData() != null) {
//            EnrichmentData data = supplier.getEnrichmentData();
//            if (data.getBriefDescription() != null) {
//                prompt.append("Description: ").append(data.getBriefDescription()).append("\n");
//            }
//            if (data.getOfferings() != null) {
//                prompt.append("Offerings: ").append(data.getOfferings()).append("\n");
//            }
//            if (data.getCompanyType() != null) {
//                prompt.append("Company Type: ").append(data.getCompanyType()).append("\n");
//            }
//            if (data.getWebsiteUrl() != null) {
//                prompt.append("Website: ").append(data.getWebsiteUrl()).append("\n");
//            }
//        }
//
//        // Add match information if available
//        if (!supplier.getMatchResults().isEmpty()) {
//            MatchResult bestMatch = supplier.getMatchResults().stream()
//                .filter(m -> m.getReferenceSupplier() != null)
//                .max(Comparator.comparing(MatchResult::getMatchConfidence))
//                .orElse(null);
//
//            if (bestMatch != null && bestMatch.getReferenceSupplier() != null) {
//                ReferenceSupplier ref = bestMatch.getReferenceSupplier();
//                prompt.append("\nMATCHED REFERENCE:\n");
//                prompt.append("Reference Name: ").append(ref.getName()).append("\n");
//                if (ref.getCategory() != null) {
//                    prompt.append("Reference Category: ").append(ref.getCategory()).append("\n");
//                }
//                if (ref.getSubcategory() != null) {
//                    prompt.append("Reference Subcategory: ").append(ref.getSubcategory()).append("\n");
//                }
//            }
//        }
//
//        // Add taxonomy
//        prompt.append("\nAVAILABLE CATEGORIES:\n");
//        Map<String, List<String>> categoryMap = taxonomyList.stream()
//            .collect(Collectors.groupingBy(
//                Taxonomy::getCategory,
//                Collectors.mapping(Taxonomy::getSubcategory, Collectors.toList())
//            ));
//
//        categoryMap.forEach((category, subcategories) -> {
//            prompt.append("- ").append(category).append(": ");
//            prompt.append(String.join(", ", subcategories)).append("\n");
//        });
//
//        // Add instructions
//        prompt.append("\nINSTRUCTIONS:\n");
//        prompt.append("1. Classify this supplier into the most appropriate category and subcategory\n");
//        prompt.append("2. Provide a confidence score (0-1) for your classification\n");
//        prompt.append("3. Write a brief description of what this supplier does\n");
//        prompt.append("4. List the main offerings or services\n\n");
//
//        prompt.append("Please respond in JSON format with the following structure:\n");
//        prompt.append("{\n");
//        prompt.append("  \"category\": \"<primary category>\",\n");
//        prompt.append("  \"subcategory\": \"<primary subcategory>\",\n");
//        prompt.append("  \"secondaryCategory\": \"<optional secondary category>\",\n");
//        prompt.append("  \"secondarySubcategory\": \"<optional secondary subcategory>\",\n");
//        prompt.append("  \"confidence\": <0.0-1.0>,\n");
//        prompt.append("  \"briefDescription\": \"<brief description>\",\n");
//        prompt.append("  \"offerings\": \"<comma-separated list of offerings>\"\n");
//        prompt.append("}\n");
//
//        return prompt.toString();
//    }
//
//    @Retryable(value = {Exception.class}, maxAttempts = 3, backoff = @Backoff(delay = 2000))
//    public ClassificationResponse performClassification(String prompt, boolean useGpt4) {
//        Instant start = Instant.now();
//        String model = useGpt4 ? apiConfig.getGpt4Model() : apiConfig.getGpt35Model();
//
//        try {
//            ChatMessage userMessage = new ChatMessage("user", prompt);
//
//            ChatCompletionRequest completionRequest = ChatCompletionRequest.builder()
//                .model(model)
//                .messages(Collections.singletonList(userMessage))
//                .temperature(apiConfig.getOpenAiTemperature())
//                .maxTokens(apiConfig.getOpenAiMaxTokens())
//                .build();
//
//            ChatCompletionResult result = openAiService.createChatCompletion(completionRequest);
//
//            if (result.getChoices().isEmpty()) {
//                throw new RuntimeException("No response from OpenAI");
//            }
//
//            String response = result.getChoices().get(0).getMessage().getContent();
//            long processingTime = Duration.between(start, Instant.now()).toMillis();
//
//            // Count tokens
//            int tokensUsed = tokenCounter.countTokens(prompt + response);
//
//            return ClassificationResponse.builder()
//                .rawResponse(response)
//                .tokensUsed(tokensUsed)
//                .processingTimeMs(processingTime)
//                .model(model)
//                .build();
//
//        } catch (Exception e) {
//            log.error("OpenAI API call failed", e);
//            throw new RuntimeException("Classification API call failed", e);
//        }
//    }
//
//    private Classification parseClassificationResponse(Supplier supplier,
//                                                       ClassificationResponse response,
//                                                       boolean useGpt4) {
//        try {
//            // Parse JSON response
//            String cleanedResponse = response.getRawResponse()
//                .replaceAll("```json", "")
//                .replaceAll("```", "")
//                .trim();
//
//            Map<String, Object> jsonResponse = objectMapper.readValue(cleanedResponse, Map.class);
//
//            return Classification.builder()
//                .supplier(supplier)
//                .category((String) jsonResponse.get("category"))
//                .subcategory((String) jsonResponse.get("subcategory"))
//                .class1((String) jsonResponse.get("category"))
//                .class2((String) jsonResponse.get("subcategory"))
//                .supplierClassification(buildSupplierClassification(jsonResponse))
//                .briefDescription((String) jsonResponse.get("briefDescription"))
//                .fullAiResponse(response.getRawResponse())
//                .confidenceScore(parseDouble(jsonResponse.get("confidence")))
//                .modelUsed(response.getModel())
//                .tokensUsed(response.getTokensUsed())
//                .processingTimeMs(response.getProcessingTimeMs())
//                .isPrimary(true)
//                .classificationSource(Classification.ClassificationSource.AI)
//                .build();
//
//        } catch (JsonProcessingException e) {
//            log.error("Failed to parse classification response", e);
//
//            // Create a fallback classification
//            return Classification.builder()
//                .supplier(supplier)
//                .category("Unclassified")
//                .subcategory("Unclassified")
//                .briefDescription("Classification parsing failed")
//                .fullAiResponse(response.getRawResponse())
//                .confidenceScore(0.0)
//                .modelUsed(response.getModel())
//                .tokensUsed(response.getTokensUsed())
//                .processingTimeMs(response.getProcessingTimeMs())
//                .isPrimary(true)
//                .classificationSource(Classification.ClassificationSource.AI)
//                .build();
//        }
//    }
//
//    private String buildSupplierClassification(Map<String, Object> jsonResponse) {
//        String category = (String) jsonResponse.get("category");
//        String subcategory = (String) jsonResponse.get("subcategory");
//
//        if (category != null && subcategory != null) {
//            return category + " - " + subcategory;
//        } else if (category != null) {
//            return category;
//        } else {
//            return "Unclassified";
//        }
//    }
//
//    private Double parseDouble(Object value) {
//        if (value == null) return 0.0;
//        if (value instanceof Number) {
//            return ((Number) value).doubleValue();
//        }
//        try {
//            return Double.parseDouble(value.toString());
//        } catch (NumberFormatException e) {
//            return 0.0;
//        }
//    }
//
//    @Transactional
//    public CompletableFuture<List<Classification>> classifySuppliersBatch(
//            List<Supplier> suppliers, boolean useGpt4) {
//
//        return CompletableFuture.supplyAsync(() -> {
//            List<Classification> classifications = new ArrayList<>();
//
//            for (Supplier supplier : suppliers) {
//                try {
//                    Classification classification = classifySupplier(supplier, useGpt4);
//                    classifications.add(classification);
//
//                    // Rate limiting for API calls
//                    Thread.sleep(useGpt4 ? 2000 : 1000);
//                } catch (InterruptedException e) {
//                    Thread.currentThread().interrupt();
//                    log.error("Batch classification interrupted", e);
//                    break;
//                } catch (Exception e) {
//                    log.error("Failed to classify supplier: {}", supplier.getName(), e);
//                }
//            }
//
//            return classifications;
//        });
//    }
//
//    @lombok.Builder
//    @lombok.Data
//    private static class ClassificationResponse {
//        private String rawResponse;
//        private Integer tokensUsed;
//        private Long processingTimeMs;
//        private String model;
//    }
//}
