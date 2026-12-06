package ru.otus.java.pro.homeworks.homework18.client;

import java.security.Principal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Controller
public class MessageController {
    private static final Logger logger = LoggerFactory.getLogger(MessageController.class);
    static final String TOPIC_TEMPLATE = "/topic/response.";
    static final String MONITOR_ROOM_ID = "1408";
    private final WebClient datastoreClient;
    private final SimpMessagingTemplate template;

    public MessageController(WebClient datastoreClient, SimpMessagingTemplate template) {
        this.datastoreClient = datastoreClient;
        this.template = template;
    }

    @MessageMapping("/message.{roomId}")
    public void getMessage(@DestinationVariable("roomId") String roomId, Message message) {
        requireWritableRoomId(roomId);

        if (message == null || message.messageStr() == null || message.messageStr().isBlank()) {
            throw new ChatException("Сообщение не должно быть пустым");
        }

        saveMessage(roomId, message).subscribe(msgId -> {
            template.convertAndSend(TOPIC_TEMPLATE + roomId, message);
            template.convertAndSend(TOPIC_TEMPLATE + MONITOR_ROOM_ID, message);
            logger.info("message sent id:{}, roomId:{}", msgId, roomId);
        }, error -> logger.error("saving message for roomId:{} failed", roomId, error));
    }

    @MessageMapping("/history.{roomId}")
    public void getHistory(@DestinationVariable("roomId") String roomId, Principal principal) {
        requireRoomId(roomId);

        if (principal == null) {
            throw new ChatException("Для загрузки истории необходимо подключиться к чату");
        }

        getMessagesByRoomId(roomId).subscribe(
    message -> template.convertAndSendToUser(principal.getName(), TOPIC_TEMPLATE + roomId, message),
    error -> logger.error("getting messages for roomId:{} failed", roomId, error)
        );
    }

    static String requireRoomId(String roomId) {
        try {
            if (roomId == null || !roomId.matches("[1-9][0-9]*") || Long.parseLong(roomId) <= 0) {
                throw new NumberFormatException();
            }

            return roomId;
        } catch (NumberFormatException exception) {
            throw new ChatException("Укажите положительный номер комнаты без ведущих нулей");
        }
    }

    static void requireWritableRoomId(String roomId) {
        if (MONITOR_ROOM_ID.equals(requireRoomId(roomId))) {
            throw new ChatException("Комната 1408 доступна только для чтения");
        }
    }

    private Mono<Long> saveMessage(String roomId, Message message) {
        return datastoreClient.post()
            .uri("/msg/{roomId}", roomId)
            .accept(MediaType.APPLICATION_JSON)
            .bodyValue(message)
            .retrieve()
            .bodyToMono(Long.class);
    }

    private Flux<Message> getMessagesByRoomId(String roomId) {
        return datastoreClient.get()
            .uri("/msg/{roomId}", roomId)
            .accept(MediaType.APPLICATION_NDJSON)
            .retrieve()
            .bodyToFlux(Message.class);
    }
}