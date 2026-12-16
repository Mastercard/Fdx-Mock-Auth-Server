package com.mastercard.fdx.mock.oauth2.server.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FdxError {

    private String code;
    private String message;
    private String debugMessage;
}
