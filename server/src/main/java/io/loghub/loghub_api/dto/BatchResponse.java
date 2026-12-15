package io.loghub.loghub_api.dto;

import java.util.List;

public record BatchResponse(int accepted, List<Rejected> rejected) {

    public record Rejected(int index, String reason) {
    }
}
