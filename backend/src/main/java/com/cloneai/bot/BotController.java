package com.cloneai.bot;

import com.cloneai.common.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/bots")
public class BotController {

    private final BotService botService;
    private final CurrentUser currentUser;

    public BotController(BotService botService, CurrentUser currentUser) {
        this.botService = botService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<BotDtos.BotResponse> list() {
        return botService.list(currentUser.require().userId());
    }

    @PostMapping
    public BotDtos.BotResponse create(@Valid @RequestBody BotDtos.CreateBotRequest request) {
        return botService.create(currentUser.require().userId(), request);
    }

    @GetMapping("/{botId}")
    public BotDtos.BotResponse get(@PathVariable UUID botId) {
        return botService.get(currentUser.require().userId(), botId);
    }

    @PutMapping("/{botId}")
    public BotDtos.BotResponse update(@PathVariable UUID botId, @Valid @RequestBody BotDtos.UpdateBotRequest request) {
        return botService.update(currentUser.require().userId(), botId, request);
    }

    @DeleteMapping("/{botId}")
    public ResponseEntity<Void> delete(@PathVariable UUID botId) {
        botService.delete(currentUser.require().userId(), botId);
        return ResponseEntity.noContent().build();
    }
}

