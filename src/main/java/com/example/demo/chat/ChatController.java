package com.example.demo.chat;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChatController {

	private final ChatService chatService;

	public ChatController(ChatService chatService) {
		this.chatService = chatService;
	}

	@PostMapping("/chat-message")
	public ChatResponse chat(@RequestBody ChatRequest request) {
		try {
			return new ChatResponse(chatService.chat(request.message()));
		} catch (RuntimeException ex) {
			return new ChatResponse("Khong goi duoc AI: " + ex.getMessage());
		}
	}
}
