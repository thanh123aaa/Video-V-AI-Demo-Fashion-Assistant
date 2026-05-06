package com.example.demo.chat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class ChatService {

	private static final String GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={apiKey}";
	private static final String SYSTEM_PROMPT = "Bạn là trợ lý ảo chuyên nghiệp tư vấn thời trang và bán hàng quần áo cho cửa hàng 'Demo Fashion'. Bạn chỉ trả lời các câu hỏi liên quan đến sản phẩm quần áo, kích cỡ, chất liệu, phối đồ, xu hướng thời trang và quy trình đặt hàng. Nếu khách hàng hỏi về các vấn đề không liên quan đến thời trang hoặc mua sắm, hãy khéo léo từ chối và nhắc họ rằng bạn là chuyên gia tư vấn thời trang. Hãy trả lời bằng tiếng Việt, giọng điệu thân thiện, nhiệt tình và chuyên nghiệp như một nhân viên bán hàng thực thụ.";

	private final RestClient restClient;
	private final String apiKey;
	private final String model;

	public ChatService(@Value("${spring.ai.openai.api-key:}") String apiKey,
			@Value("${spring.ai.openai.chat.options.model:gemini-flash-latest}") String model) {
		this.restClient = RestClient.create();
		this.apiKey = apiKey;
		this.model = model;
	}

	public String chat(String message) {
		if (!StringUtils.hasText(message)) {
			return "Vui lòng nhập nội dung câu hỏi.";
		}
		if (!StringUtils.hasText(apiKey)) {
			return "Chưa cấu hình GEMINI_API_KEY. Hãy set biến môi trường GEMINI_API_KEY rồi khởi động lại server.";
		}

		// Fail-safe approach: merge system prompt into user message
		String combinedPrompt = SYSTEM_PROMPT + "\n\nKhách hàng hỏi: " + message;

		Map<String, Object> requestBody = Map.of(
				"contents", List.of(Map.of(
						"role", "user",
						"parts", List.of(Map.of("text", combinedPrompt)))));

		GeminiResponse response = restClient.post()
				.uri(GEMINI_URL, model, apiKey)
				.contentType(MediaType.APPLICATION_JSON)
				.body(requestBody)
				.retrieve()
				.body(GeminiResponse.class);

		String text = extractText(response);
		if (!StringUtils.hasText(text)) {
			throw new IllegalStateException("Gemini khong tra ve noi dung.");
		}
		return text;
	}

	private String extractText(GeminiResponse response) {
		if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
			return null;
		}
		Content content = response.candidates().get(0).content();
		if (content == null || content.parts() == null || content.parts().isEmpty()) {
			return null;
		}
		return content.parts().stream()
				.map(Part::text)
				.filter(StringUtils::hasText)
				.reduce("", String::concat);
	}

	private record GeminiResponse(List<Candidate> candidates) {
	}

	private record Candidate(Content content) {
	}

	private record Content(List<Part> parts) {
	}

	private record Part(String text) {
	}
}
