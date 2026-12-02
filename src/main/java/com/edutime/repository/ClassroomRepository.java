package com.edutime.repository;

import com.edutime.entity.Classroom;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClassroomRepository extends JpaRepository<Classroom, Long> {
    Optional<Classroom> findByRoomCodeIgnoreCase(String roomCode);
    boolean existsByRoomCodeIgnoreCase(String roomCode);
    boolean existsByRoomCodeIgnoreCaseAndIdNot(String roomCode, Long id);
    List<Classroom> findByActiveTrueOrderByRoomCodeAsc();
    List<Classroom> findAllByOrderByRoomCodeAsc();
}
