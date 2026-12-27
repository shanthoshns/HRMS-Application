package com.meganar.hrms.controller;

import com.meganar.hrms.dto.ProjectBoardDtos.*;
import com.meganar.hrms.service.ProjectBoardService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Project Board + Kanban. Gated to TEAM_LEAD/MANAGER/ADMIN/HR via /api/teamlead/**. */
@RestController
@RequestMapping("/api/teamlead/board")
public class ProjectBoardController {

    private final ProjectBoardService boardService;

    public ProjectBoardController(ProjectBoardService boardService) {
        this.boardService = boardService;
    }

    /** Projects plus tasks grouped into Kanban columns. */
    @GetMapping
    public ResponseEntity<BoardResponse> board(@RequestParam(required = false) Long ownerId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(boardService.board(ownerId));
    }

    @PostMapping("/projects")
    public ResponseEntity<ProjectResponse> createProject(@Valid @RequestBody ProjectRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(boardService.createProject(req));
    }

    @PutMapping("/projects/{id}")
    public ResponseEntity<ProjectResponse> updateProject(@PathVariable Long id,
                                                         @Valid @RequestBody ProjectRequest req) {
        return ResponseEntity.ok(boardService.updateProject(id, req));
    }

    @DeleteMapping("/projects/{id}")
    public ResponseEntity<Void> deleteProject(@PathVariable Long id) {
        boardService.deleteProject(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/tasks")
    public ResponseEntity<TaskResponse> createTask(@Valid @RequestBody TaskRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(boardService.createTask(req));
    }

    @PutMapping("/tasks/{id}")
    public ResponseEntity<TaskResponse> updateTask(@PathVariable Long id,
                                                   @Valid @RequestBody TaskRequest req) {
        return ResponseEntity.ok(boardService.updateTask(id, req));
    }

    /** Move a task between Kanban columns. Body: { "status": "IN_PROGRESS" } */
    @PatchMapping("/tasks/{id}/status")
    public ResponseEntity<TaskResponse> moveTask(@PathVariable Long id,
                                                 @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(boardService.moveTask(id, body.get("status")));
    }

    @DeleteMapping("/tasks/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long id) {
        boardService.deleteTask(id);
        return ResponseEntity.noContent().build();
    }
}
