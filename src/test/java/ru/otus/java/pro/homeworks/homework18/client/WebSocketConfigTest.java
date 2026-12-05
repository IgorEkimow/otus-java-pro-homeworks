package ru.otus.java.pro.homeworks.homework18.client;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

class WebSocketConfigTest {
    private final WebSocketConfig.RoomSendInterceptor interceptor = new WebSocketConfig.RoomSendInterceptor();

    @Test
    void permitsSendingToOrdinaryRoomsAndSubscribingToMonitor() {
        var send = frame(StompCommand.SEND, "/app/message.1");
        var subscribe = frame(StompCommand.SUBSCRIBE, "/topic/response.1408");
        var history = frame(StompCommand.SEND, "/app/history.1408");
        var privateHistory = frame(StompCommand.SUBSCRIBE, "/user/topic/response.1408");

        assertSame(send, interceptor.preSend(send, null));
        assertSame(subscribe, interceptor.preSend(subscribe, null));
        assertSame(history, interceptor.preSend(history, null));
        assertSame(privateHistory, interceptor.preSend(privateHistory, null));
    }

    @Test
    void blocksMonitorSendIncludingDirectBrokerAndUserDestinationBypasses() {
        for (String destination : List.of("/app/message.1408", "/app/message.01408",
                "/app/message.+1408", "/app/message.1408/other", "/app/message.0",
                "/app/message.9223372036854775808", "/app/history.01408", "/topic/response.1408",
                "/topic/response.1", "/user/topic/response.1408", "/app/message.")) {
            assertThrows(ChatException.class,
                    () -> interceptor.preSend(frame(StompCommand.SEND, destination), null), destination);
        }
        assertThrows(ChatException.class, () -> interceptor.preSend(frame(StompCommand.SEND, null), null));
    }

    private static Message<byte[]> frame(StompCommand command, String destination) {
        var accessor = StompHeaderAccessor.create(command);
        accessor.setDestination(destination);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}
