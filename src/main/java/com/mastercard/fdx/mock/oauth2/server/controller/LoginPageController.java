package com.mastercard.fdx.mock.oauth2.server.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.ModelAndView;

/**
 * Serves the branded login page. Spring Security's form login is pointed at
 * {@code /login} (see {@code DefaultSecurityConfig}); this GET handler renders the
 * same React single-page app (the {@code index} template) which, by path, shows the
 * sign-in screen. The POST {@code /login} is handled by Spring Security itself.
 */
@Controller
public class LoginPageController {

    @GetMapping("/login")
    public ModelAndView login() {
        // Render the SPA; AppRoot routes "/login" to the branded LoginApp.
        return new ModelAndView("index");
    }

    @GetMapping("/")
    public ModelAndView home() {
        // Landing shown after a direct sign-in with no pending authorization request.
        // AppRoot routes "/" to a clean "you're signed in" page (avoids a raw error).
        return new ModelAndView("index");
    }
}
