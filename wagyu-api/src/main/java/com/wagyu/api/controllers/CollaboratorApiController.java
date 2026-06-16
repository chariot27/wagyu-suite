package com.wagyu.api.controllers;

import com.wagyu.collaborator.CollaboratorServer;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/collaborator")
public class CollaboratorApiController {

    private final CollaboratorServer collaboratorServer;

    public CollaboratorApiController(CollaboratorServer collaboratorServer) {
        this.collaboratorServer = collaboratorServer;
    }

    @PostMapping("/start")
    public String start() throws Exception {
        collaboratorServer.start();
        return "Collaborator server started";
    }

    @PostMapping("/stop")
    public String stop() {
        collaboratorServer.stop();
        return "Collaborator server stopped";
    }

    @GetMapping("/payload")
    public PayloadResponse generatePayload() {
        return new PayloadResponse(collaboratorServer.generatePayload());
    }

    @GetMapping("/interactions")
    public List<CollaboratorServer.Interaction> getInteractions() {
        return collaboratorServer.getInteractions();
    }

    @GetMapping("/interactions/{token}")
    public List<CollaboratorServer.Interaction> getInteractionsForToken(@PathVariable String token) {
        return collaboratorServer.getInteractionsForToken(token);
    }

    @DeleteMapping("/interactions")
    public String clearInteractions() {
        collaboratorServer.clearInteractions();
        return "Interactions cleared";
    }

    public record PayloadResponse(String payload) {}
}
