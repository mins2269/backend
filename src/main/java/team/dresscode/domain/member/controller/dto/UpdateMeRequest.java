package team.dresscode.domain.member.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 보내지 않았거나 null인 값은 바꾸지 않는다. */
public record UpdateMeRequest(
        @Schema(description = "1~20자") String nickname,
        Boolean terminologyEnabled) {}
