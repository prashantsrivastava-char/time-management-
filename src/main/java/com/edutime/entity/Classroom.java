package com.edutime.entity;

import com.edutime.core.contract.SchedulableResource;
import com.edutime.entity.base.BaseAuditableEntity;
import com.edutime.entity.enums.RoomType;
import jakarta.persistence.*;

@Entity
@Table(name = "classrooms",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_classroom_room_code", columnNames = "room_code")
        })
public class Classroom extends BaseAuditableEntity implements SchedulableResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_code", nullable = false, length = 30)
    private String roomCode;

    @Column(nullable = false, length = 100)
    private String building;

    @Column(nullable = false)
    private Integer capacity;

    @Enumerated(EnumType.STRING)
    @Column(name = "room_type", nullable = false, length = 30)
    private RoomType roomType = RoomType.LECTURE_HALL;

    @Column(nullable = false)
    private boolean active = true;

    @Override
    public String getSummaryLabel() {
        return roomCode + " (" + building + ", Cap: " + capacity + ")";
    }

    @Override
    public String getResourceType() {
        return "Classroom";
    }

    @Override
    public String getResourceCode() {
        return roomCode;
    }

    @Override
    public String getDisplayLabel() {
        return roomCode;
    }

    @Override
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }
    public String getBuilding() { return building; }
    public void setBuilding(String building) { this.building = building; }
    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }
    public RoomType getRoomType() { return roomType; }
    public void setRoomType(RoomType roomType) { this.roomType = roomType; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
