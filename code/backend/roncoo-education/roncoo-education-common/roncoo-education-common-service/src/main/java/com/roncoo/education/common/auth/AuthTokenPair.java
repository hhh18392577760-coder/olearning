package com.roncoo.education.common.auth;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

@Data
@Accessors(chain = true)
@ApiModel(description = "Auth token pair")
public class AuthTokenPair implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "Access token")
    private String accessToken;

    @ApiModelProperty(value = "Refresh token")
    private String refreshToken;

    @ApiModelProperty(value = "Token type")
    private String tokenType;

    @ApiModelProperty(value = "Access token expires in seconds")
    private Integer expiresIn;

    @ApiModelProperty(value = "Refresh token expires in seconds")
    private Integer refreshExpiresIn;
}
