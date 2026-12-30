package com.meteowatch.user.dto;

import com.meteowatch.user.entity.VilleFavorite;

public record VilleFavoriteResponse(Long id, String ville) {

    public static VilleFavoriteResponse from(VilleFavorite v) {
        return new VilleFavoriteResponse(v.getId(), v.getVille());
    }
}
