package com.acceleratedinsight.supplierclassification.service;

import com.acceleratedinsight.supplierclassification.dto.GPTClassificationResult;
import com.acceleratedinsight.supplierclassification.entity.Taxonomy;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.theokanning.openai.completion.chat.ChatCompletionRequest;
import com.theokanning.openai.completion.chat.ChatCompletionResult;
import com.theokanning.openai.completion.chat.ChatMessage;
import com.theokanning.openai.completion.chat.ChatMessageRole;
import com.theokanning.openai.service.OpenAiService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class OpenAIClassificationService {

	@Value("${external.openai.api-key}")
	private String apiKey;

	private final RestTemplate restTemplate = new RestTemplate();
	private final ObjectMapper mapper = new ObjectMapper();
	private static final String MODEL_MAIN = "gpt-4o-mini";
	private OpenAiService openAiService;

	public GPTClassificationResult classify(String prompt) {

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		headers.setBearerAuth(apiKey);

		String body = """
				{
				  "model": "gpt-4.1-mini",
				  "messages": [{"role": "user", "content": "%s"}]
				}
				""".formatted(prompt);

		HttpEntity<String> request = new HttpEntity<>(body, headers);

		ResponseEntity<String> resp = restTemplate.postForEntity("https://api.openai.com/v1/chat/completions", request,
				String.class);

		return GPTClassificationResult.fromJson(resp.getBody());
	}

	public String classifyRaw(String prompt) {
		String body = buildChatBody(MODEL_MAIN, prompt);
		HttpEntity<String> request = new HttpEntity<>(body, buildHeaders());

		ResponseEntity<String> resp = restTemplate.postForEntity("https://api.openai.com/v1/chat/completions", request,
				String.class);

		if (resp.getStatusCode() != HttpStatus.OK || resp.getBody() == null) {
			throw new RuntimeException("OpenAI classifyRaw failed: " + resp.getStatusCode());
		}

		try {
			JsonNode root = mapper.readTree(resp.getBody());
			return root.path("choices").get(0).path("message").path("content").asText("");
		} catch (Exception ex) {
			throw new RuntimeException("Failed to parse OpenAI classifyRaw response", ex);
		}
	}

	public SuggestedCategory suggestCategoryFromList(String classification, List<Taxonomy> taxonomyList) {
		// Build categories exactly like Python
		StringBuilder categoriesBuilder = new StringBuilder();
		taxonomyList.stream().map(Taxonomy::getCategory).filter(Objects::nonNull).filter(c -> !c.isBlank()).distinct()
				.forEach(c -> categoriesBuilder.append("- ").append(c).append("\n"));

		String prompt = """
				You are an AI classifying suppliers into business categories.

				Your task is to choose the most suitable category (max 3 words)
				for the supplier classification: "%s".

				Choose only from the following list of approved categories:
				%s

				Respond with only one category name from the list above.
				""".formatted(classification, categoriesBuilder);

		String completion = callOpenAIForCategory(prompt);

		String suggested = completion == null ? "" : completion.trim().lines().findFirst().orElse("").trim();

		return new SuggestedCategory(suggested, completion);
	}

	private String callOpenAIForCategory(String prompt) {

		List<ChatMessage> messages = new ArrayList<>();
		messages.add(new ChatMessage(ChatMessageRole.SYSTEM.value(),
				"You are an AI expert in supplier business classification. Respond deterministically."));

		// actual user prompt
		messages.add(new ChatMessage(ChatMessageRole.USER.value(), prompt));

		ChatCompletionRequest request = ChatCompletionRequest.builder().model("gpt-4.1-mini").messages(messages)
				.temperature(0.0).topP(1.0).maxTokens(200).build();

		ChatCompletionResult response = openAiService.createChatCompletion(request);

		return response.getChoices().get(0).getMessage().getContent();
	}

	private String buildChatBody(String model, String prompt) {
		return """
				{
				  "model": "%s",
				  "messages": [{"role": "system", "content": "Follow the format exactly."}, {"role":"user","content": "%s"}],
				  "temperature": 0
				}
				"""
				.formatted(model, escapeForJson(prompt));
	}

	private HttpHeaders buildHeaders() {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		headers.setBearerAuth(apiKey);
		return headers;
	}

	private static String escapeForJson(String s) {
		if (s == null)
			return "";
		return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
	}

	@Data
	public static class SuggestedCategory {
		private final String suggested;
		private final String rawResponse;
	}
}
