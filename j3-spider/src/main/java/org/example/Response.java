package org.example;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

public record Response(
        @JsonProperty("message") String message,
        @JsonProperty("successors") String[] successors
) {}
