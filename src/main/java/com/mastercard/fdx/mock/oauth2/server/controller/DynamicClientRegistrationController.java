package com.mastercard.fdx.mock.oauth2.server.controller;

import com.mastercard.fdx.mock.oauth2.server.common.ErrorResponse;
import com.mastercard.fdx.mock.oauth2.server.service.AuthorizationValidatorService;
import com.mastercard.fdx.mock.oauth2.server.service.DynamicClientRegistrationService;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.proc.BadJOSEException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.text.ParseException;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;

@RestController
@RequestMapping("/fdx/v6")
public class DynamicClientRegistrationController {

    @Autowired
    DynamicClientRegistrationService dcrService;

    @Autowired
    AuthorizationValidatorService authorizationValidatorService;

    /**
     * Below method performs the DCR based on the json request body as per fdx.
     * @param clientRegistrationReq
     * @return
     */
    @PostMapping(path = "/register", produces = "application/json")
    public ResponseEntity<String> register(@RequestBody(required = false) String clientRegistrationReq,
                                           @RequestHeader(AUTHORIZATION) String authorization) {
        try {
            authorizationValidatorService.validateAccessToken(authorization);
            return dcrService.register(clientRegistrationReq);
        } catch (ParseException | BadJOSEException | JOSEException | com.nimbusds.oauth2.sdk.ParseException ex) {
            return unauthorizedResponse();
        } catch (ErrorResponse ex) {
            if (DynamicClientRegistrationService.ERROR_UNAUTHORIZED.equals(ex.getError())) {
                return unauthorizedResponse();
            }
            return new ResponseEntity<>(ex.toString(), HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * Below method performs the modify client based on the json request body as per fdx. ClientId should be valid.
     * @param clientModificationReq
     * @param clientId
     * @param authorization
     * @return
     */
    @PutMapping(path = "/register/{clientId}", produces = "application/json")
    public ResponseEntity<String> modify(@RequestBody(required = false) String clientModificationReq,
                                         @PathVariable("clientId") String clientId,
                                         @RequestHeader(AUTHORIZATION) String authorization) {
        try {
            return dcrService.modify(clientModificationReq, authorization, clientId);
        } catch (ErrorResponse ex) {
            return DynamicClientRegistrationService.ERROR_UNAUTHORIZED.equals(ex.getError())
                    ? unauthorizedResponse() : new ResponseEntity<>(ex.toString(), HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * Below method retrieves the client information based on the registered clientId.
     * @param clientId
     * @param authorization
     * @return
     */
    @GetMapping(path = "/register/{clientId}", produces = "application/json")
    public ResponseEntity<String> get(@PathVariable("clientId") String clientId, @RequestHeader(AUTHORIZATION) String authorization) {
        try {
            return dcrService.get(clientId, authorization);
        } catch (ErrorResponse ex) {
            return DynamicClientRegistrationService.ERROR_UNAUTHORIZED.equals(ex.getError())
                    ? unauthorizedResponse() : new ResponseEntity<>(ex.toString(), HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * Below method deletes the client by valid clientId.
     * @param clientId
     * @param authorization
     * @return
     */
    @DeleteMapping(path = "/register/{clientId}")
    public ResponseEntity<String> delete(@PathVariable("clientId") String clientId, @RequestHeader(AUTHORIZATION) String authorization) {
        try {
            return dcrService.delete(clientId, authorization);
        } catch (ErrorResponse ex) {
            return DynamicClientRegistrationService.ERROR_UNAUTHORIZED.equals(ex.getError())
                    ? unauthorizedResponse() : new ResponseEntity<>(ex.toString(), HttpStatus.BAD_REQUEST);
        }
    }

    private static ResponseEntity<String> unauthorizedResponse() {
        return new ResponseEntity<>("{\"code\":\"UNAUTHORIZED\",\"message\":\"Invalid or expired access token\"}",
                HttpStatus.UNAUTHORIZED);
    }
}
