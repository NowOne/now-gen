package com.nowone.solutions.content;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
class SpaceController {
    private final SpaceService spaceService;

    SpaceController(SpaceService spaceService) {
        this.spaceService = spaceService;
    }

    record CreateSpace(@NotBlank @Size(max = 250) String name) {}

    @PostMapping("/api/manage/spaces")
    ResponseEntity<SpaceService.Space> create(@Valid @RequestBody CreateSpace input, Principal principal) {
        SpaceService.Space space = spaceService.create(input.name(), principal.getName());
        URI location = URI.create(ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/spaces/{oid}")
                .buildAndExpand(space.oid())
                .getPath());
        return ResponseEntity.created(location).body(space);
    }

    @GetMapping("/api/spaces/{oid}")
    ResponseEntity<SpaceService.Space> find(@PathVariable String oid) {
        return ResponseEntity.of(spaceService.find(oid));
    }

    @ExceptionHandler(SpaceService.SpaceConflict.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    void spaceConflict() {}
}
