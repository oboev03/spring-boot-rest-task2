package com.example.task1;

import com.example.task1.Housing.*;
import java.util.List;
import java.util.function.BiFunction;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
class HousingService {
    private final HousingRepository db;

    HousingService(HousingRepository db) {
        this.db = db;
    }

    synchronized <T> List<T> all(Class<T> type) {
        return db.all(type);
    }

    synchronized <T> T get(Class<T> type, long id) {
        T item = db.find(type, id);
        if (item == null) throw new ResponseStatusException(NOT_FOUND);
        return item;
    }

    // Проверка ссылок и запись выполняются под одной блокировкой.
    synchronized <T> T save(Class<T> type, Long id, BiFunction<Long, T, T> map) {
        T previous = id == null ? null : get(type, id);
        if (id == null) id = db.nextId();
        T item = map.apply(id, previous);
        if (item instanceof User u) {
            require(!u.name().isBlank());
        } else if (item instanceof Room r) {
            require(!r.number().isBlank() && r.capacity() > 0);
        } else if (item instanceof Application a) {
            get(User.class, a.userId());
            require(!a.status().isBlank());
        } else if (item instanceof Contract c) {
            get(Application.class, c.applicationId());
            get(Room.class, c.roomId());
            require(!c.status().isBlank() && c.checkOut().isAfter(c.checkIn()));
        } else if (item instanceof Transfer t) {
            get(Contract.class, t.contractId());
            get(Room.class, t.targetRoomId());
            require(!t.status().isBlank());
        }
        db.save(id, item);
        return item;
    }

    private void require(boolean valid) {
        if (!valid) throw new ResponseStatusException(BAD_REQUEST);
    }

    synchronized void delete(Class<?> type, long id) {
        get(type, id);
        boolean linked = type == User.class && all(Application.class).stream().anyMatch(a -> a.userId() == id)
            || type == Application.class && all(Contract.class).stream().anyMatch(c -> c.applicationId() == id)
            || type == Contract.class && all(Transfer.class).stream().anyMatch(t -> t.contractId() == id)
            || type == Room.class && (all(Contract.class).stream().anyMatch(c -> c.roomId() == id)
                || all(Transfer.class).stream().anyMatch(t -> t.targetRoomId() == id));
        if (linked) throw new ResponseStatusException(CONFLICT);
        db.delete(type, id);
    }
}
