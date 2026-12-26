package com.example.task1;

import com.example.task1.Housing.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.time.Instant;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/{resource:users|rooms|housing-applications|residence-contracts|room-transfer-requests}")
class HousingController {
    private static final Map<String, Class<?>> TYPES = Map.of(
        "users", User.class, "rooms", Room.class, "housing-applications", Application.class,
        "residence-contracts", Contract.class, "room-transfer-requests", Transfer.class);

    private final HousingService service;
    private final ObjectMapper mapper;

    HousingController(HousingService service, ObjectMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @GetMapping
    List<?> list(@PathVariable String resource) {
        return service.all(TYPES.get(resource));
    }

    @GetMapping("/{id}")
    Object get(@PathVariable String resource, @PathVariable long id) {
        return service.get(TYPES.get(resource), id);
    }

    @PostMapping
    @ResponseStatus(CREATED)
    Object create(@PathVariable String resource, @RequestBody ObjectNode body) {
        return save(TYPES.get(resource), null, body);
    }

    @PatchMapping("/{id}")
    Object patch(@PathVariable String resource, @PathVariable long id, @RequestBody ObjectNode body) {
        return save(TYPES.get(resource), id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(NO_CONTENT)
    void delete(@PathVariable String resource, @PathVariable long id) {
        service.delete(TYPES.get(resource), id);
    }

    private <T> T save(Class<T> type, Long id, ObjectNode body) {
        if (body.isEmpty() || body.has("id") || body.has("submittedAt"))
            throw new ResponseStatusException(BAD_REQUEST);
        return service.save(type, id, (key, previous) -> {
            ObjectNode data = previous == null ? mapper.createObjectNode() : mapper.valueToTree(previous);
            data.put("id", key.longValue());
            if (previous == null && (type == Application.class || type == Transfer.class))
                data.put("submittedAt", Instant.now().toString());
            data.setAll(body);
            var fields = type.getRecordComponents();
            if (data.size() != fields.length) throw new ResponseStatusException(BAD_REQUEST);
            for (var field : fields) {
                var value = data.path(field.getName());
                Class<?> kind = field.getType();
                boolean valid = kind == long.class ? value.isIntegralNumber() && value.canConvertToLong()
                    : kind == int.class ? value.isIntegralNumber() && value.canConvertToInt()
                    : kind == boolean.class ? value.isBoolean() : value.isTextual();
                if (!valid) throw new ResponseStatusException(BAD_REQUEST);
            }
            try {
                return mapper.convertValue(data, type);
            } catch (IllegalArgumentException ex) {
                throw new ResponseStatusException(BAD_REQUEST, "Invalid resource", ex);
            }
        });
    }
}
