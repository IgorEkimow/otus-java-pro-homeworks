package ru.otus.java.pro.homeworks.homework18.datastore;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
public class DataController {
    private static final Logger log = LoggerFactory.getLogger(DataController.class);
    private final DataStore dataStore;

    public DataController(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    @PostMapping(value = "/msg/{roomId}")
    public Mono<Long> messageFromChat(@PathVariable("roomId") String roomId, @RequestBody MessageDto messageDto) {
        return Mono.defer(() -> {
            RoomPolicy.requireWritableRoom(roomId);

            return dataStore.saveMessage(new Message(null, roomId, messageDto.messageStr()));
        }).doOnNext(saved -> log.info("msgSaved id:{}", saved.id())).map(Message::id);
    }

    @GetMapping(value = "/msg/{roomId}", produces = MediaType.APPLICATION_NDJSON_VALUE)
    public Flux<MessageDto> getMessagesByRoomId(@PathVariable("roomId") String roomId) {
        return Flux.defer(() -> {
            RoomPolicy.requireValidRoom(roomId);

            return dataStore.loadMessages(roomId);
        }).map(message -> new MessageDto(message.msgText())).doOnNext(msgDto -> log.info("msgDto:{}", msgDto));
    }
}