package ru.otus.java.pro.homeworks.homework18.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

class MessageControllerTest {
    private final SimpMessagingTemplate template = mock(SimpMessagingTemplate.class);
    private final List<ClientRequest> requests = new ArrayList<>();

    @Test
    void broadcastsToOriginAndMonitorOnlyAfterSuccessfulSave() {
        var response = Sinks.<ClientResponse>one();
        var controller = controller(request -> response.asMono());
        var message = new Message("Текст <b> & кавычки \"");

        controller.getMessage("12", message);

        assertEquals(1, requests.size());
        assertEquals(HttpMethod.POST, requests.getFirst().method());
        assertEquals("/msg/12", requests.getFirst().url().getPath());
        verifyNoInteractions(template);

        response.emitValue(json(HttpStatus.OK, "42"), Sinks.EmitFailureHandler.FAIL_FAST);

        verify(template).convertAndSend("/topic/response.12", message);
        verify(template).convertAndSend("/topic/response.1408", message);
        verifyNoMoreInteractions(template);
    }

    @Test
    void doesNotPublishIfDatastoreRejectsSave() {
        var controller = controller(request -> Mono.just(json(HttpStatus.SERVICE_UNAVAILABLE, "{}")));

        controller.getMessage("1", new Message("Не сохранено"));

        assertEquals(1, requests.size());
        verifyNoInteractions(template);
    }

    @Test
    void rejectsMonitorRoomAndNoncanonicalRoomIdsBeforeSaving() {
        var controller = controller(request -> Mono.just(json(HttpStatus.OK, "1")));

        for (String room : List.of("1408", "01408", "+1408", "1408 ", "1408/foo", "0", "-1",
                "9223372036854775808")) {
            assertThrows(ChatException.class, () -> controller.getMessage(room, new Message("Запрещено")));
        }

        assertEquals(0, requests.size());
        verifyNoInteractions(template);
    }

    @Test
    void loadsMonitorHistoryOnlyForNewSubscriber() {
        var controller = controller(request -> Mono.just(ClientResponse.create(HttpStatus.OK)
                .header("Content-Type", MediaType.APPLICATION_NDJSON_VALUE)
                .body("{\"messageStr\":\"из комнаты 1\"}\n{\"messageStr\":\"из комнаты 2\"}\n")
                .build()));

        controller.getHistory("1408", () -> "new-user");

        assertEquals(1, requests.size());
        assertEquals(HttpMethod.GET, requests.getFirst().method());
        assertEquals("/msg/1408", requests.getFirst().url().getPath());
        verify(template).convertAndSendToUser("new-user", "/topic/response.1408", new Message("из комнаты 1"));
        verify(template).convertAndSendToUser("new-user", "/topic/response.1408", new Message("из комнаты 2"));
        verifyNoMoreInteractions(template);
    }

    @Test
    void ordinaryRoomHistoryRemainsScopedToThatRoom() {
        var controller = controller(request -> Mono.just(ClientResponse.create(HttpStatus.OK)
                .header("Content-Type", MediaType.APPLICATION_NDJSON_VALUE)
                .body("{\"messageStr\":\"история комнаты 7\"}\n")
                .build()));

        controller.getHistory("7", () -> "new-user");

        assertEquals("/msg/7", requests.getFirst().url().getPath());
        verify(template).convertAndSendToUser("new-user", "/topic/response.7", new Message("история комнаты 7"));
        verifyNoMoreInteractions(template);
    }

    private MessageController controller(ExchangeFunction exchange) {
        return new MessageController(WebClient.builder().baseUrl("http://datastore")
                .exchangeFunction(request -> {
                    requests.add(request);
                    return exchange.exchange(request);
                }).build(), template);
    }

    private static ClientResponse json(HttpStatus status, String body) {
        return ClientResponse.create(status).header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .body(body).build();
    }

}
