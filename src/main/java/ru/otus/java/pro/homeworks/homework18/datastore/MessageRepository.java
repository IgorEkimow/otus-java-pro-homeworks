package ru.otus.java.pro.homeworks.homework18.datastore;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface MessageRepository extends ReactiveCrudRepository<Message, Long> {
    @Query("select * from message where room_id = :roomId order by id")
    Flux<Message> findByRoomId(@Param("roomId") String roomId);

    @Query("select * from message where room_id <> :excludedRoomId order by id")
    Flux<Message> findAllExceptRoom(@Param("excludedRoomId") String excludedRoomId);
}