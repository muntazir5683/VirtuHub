package com.virtuhub.controller;

import com.virtuhub.dto.request.FlagRequest;
import com.virtuhub.dto.response.FlagResponse;
import com.virtuhub.service.FlagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/flags")
@RequiredArgsConstructor
public class FlagController {

    private final FlagService flagService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FlagResponse raise(@Valid @RequestBody FlagRequest request) {
        return flagService.raise(request);
    }

    @GetMapping
    public List<FlagResponse> listForPm() {
        return flagService.listForPm();
    }

    @GetMapping("/mine")
    public List<FlagResponse> myFlags() {
        return flagService.myFlags();
    }

    @PatchMapping("/{id}/resolve")
    public FlagResponse resolve(@PathVariable Long id) {
        return flagService.resolve(id);
    }
}