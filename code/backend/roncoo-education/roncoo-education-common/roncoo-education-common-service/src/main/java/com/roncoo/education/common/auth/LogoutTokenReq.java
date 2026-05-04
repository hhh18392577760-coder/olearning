package com.roncoo.education.common.auth;

import lombok.Data;

@Data
public class LogoutTokenReq {

    private String accessToken;

    private String refreshToken;
}
