package com.example.task1;

import java.time.LocalDate;
import java.time.Instant;

public class Housing {
    public record User(long id, String name) {}
    public record Room(long id, String number, int capacity, boolean available) {}
    public record Application(long id, long userId, Instant submittedAt, String status) {}
    public record Contract(long id, long applicationId, long roomId, LocalDate checkIn,
                           LocalDate checkOut, String status) {}
    public record Transfer(long id, long contractId, long targetRoomId, Instant submittedAt, String status) {}
}
