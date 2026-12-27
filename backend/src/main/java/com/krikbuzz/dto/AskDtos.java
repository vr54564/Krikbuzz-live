package com.krikbuzz.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AskDtos {
    public record AskRequest(@NotBlank @Size(max = 400) String question) {}
    public record AskResponse(String answer) {}
}
