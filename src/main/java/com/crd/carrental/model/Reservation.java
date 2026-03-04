package com.crd.carrental.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

public class Reservation implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private final String carId;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;

    public Reservation(String id, String carId, LocalDateTime startTime, LocalDateTime endTime) {
        this.id = id;
        this.carId = carId;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public String getId() {
        return id;
    }

    public String getCarId() {
        return carId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Reservation that = (Reservation) o;
        return Objects.equals(id, that.id) &&
                Objects.equals(carId, that.carId) &&
                Objects.equals(startTime, that.startTime) &&
                Objects.equals(endTime, that.endTime);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, carId, startTime, endTime);
    }

    @Override
    public String toString() {
        return "Reservation{" +
                "id='" + id + '\'' +
                ", carId='" + carId + '\'' +
                ", startTime=" + startTime +
                ", endTime=" + endTime +
                '}';
    }
}
