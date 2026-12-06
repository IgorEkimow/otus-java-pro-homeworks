package ru.otus.java.pro.homeworks.homework18.datastore;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class DataStoreR2dbc implements DataStore {
    private static final Logger log = LoggerFactory.getLogger(DataStoreR2dbc.class);
    private final MessageRepository messageRepository;

    public DataStoreR2dbc(MessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }

    @Override
    public Mono<Message> saveMessage(Message message) {
        return Mono.defer(() -> {
            RoomPolicy.requireWritableRoom(message.roomId());
            log.info("saveMessage:{}", message);

            return messageRepository.save(message);
        });
    }

    @Override
    public Flux<Message> loadMessages(String roomId) {
        return Flux.defer(() -> {
            RoomPolicy.requireValidRoom(roomId);
            log.info("loadMessages roomId:{}", roomId);

            return RoomPolicy.OBSERVER_ROOM.equals(roomId) ? messageRepository.findAllExceptRoom(RoomPolicy.OBSERVER_ROOM) : messageRepository.findByRoomId(roomId);
        });
    }
}