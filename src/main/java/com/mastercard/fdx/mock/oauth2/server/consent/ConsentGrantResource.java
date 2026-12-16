package com.mastercard.fdx.mock.oauth2.server.consent;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConsentGrantResource {

    private String resourceType;
    private String resourceId;
    private List<String> dataClusters;
}
