package com.mastercard.fdx.mock.oauth2.server.controller;

import com.mastercard.fdx.mock.oauth2.server.security.otp.DemoOtpService;
import com.mastercard.fdx.mock.oauth2.server.security.otp.DemoOtpService.ChallengeException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import java.io.IOException;
import java.util.Map;

@Controller
@Profile("local")
public class DemoOtpController {

    private final DemoOtpService otp;
    private final UserDetailsService users;

    public DemoOtpController(DemoOtpService otp, UserDetailsService users) {
        this.otp = otp;
        this.users = users;
    }

    @GetMapping("/login/otp")
    public ModelAndView page(HttpServletRequest request, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return new ModelAndView(otp.status(request.getSession(false)) == null
                ? "redirect:/login?otp=restart" : "index");
    }

    @GetMapping("/login/otp/challenge")
    @ResponseBody
    public ResponseEntity<ChallengeView> challenge(HttpServletRequest request) {
        var state = otp.status(request.getSession(false));
        if (state == null) {
            throw new ChallengeException("restart", "Please sign in again.");
        }
        var csrf = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new ChallengeView(state, csrf.getParameterName(), csrf.getToken()));
    }

    @PostMapping("/login/otp/resend")
    @ResponseBody
    public ResponseEntity<DemoOtpService.Snapshot> resend(HttpServletRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(otp.resend(request.getSession(false)));
    }

    @PostMapping("/login/otp/verify")
    public void verify(@RequestParam(required = false) String code, HttpServletRequest request,
                       HttpServletResponse response) throws IOException, ServletException {
        response.setHeader("Cache-Control", "no-store");
        try {
            otp.verify(request.getSession(false), code);
        } catch (ChallengeException ex) {
            response.sendRedirect(request.getContextPath() + ("restart".equals(ex.code())
                    ? "/login?otp=restart" : "/login/otp?error=" + ex.code()));
            return;
        }
        // The challenge is consumed (removed from the session) once verify() succeeds.
        // If any step below threw unexpectedly, the code would be gone but the user not
        // authenticated, forcing a fresh password login. Acceptable for this local demo;
        // the steps below are standard Spring Security calls that do not throw in practice.
        // This demo authenticates exactly one identity: after a verified OTP the
        // session is always fdxotpuser (the only user routed through the OTP step).
        // Intentional single-user constraint — revisit if OTP is extended to others.
        var user = users.loadUserByUsername(DemoOtpService.USERNAME);
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                user.getUsername(), null, user.getAuthorities());
        new ChangeSessionIdAuthenticationStrategy().onAuthentication(authentication, request, response);
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context, request, response);
        new SavedRequestAwareAuthenticationSuccessHandler().onAuthenticationSuccess(request, response, authentication);
    }

    @PostMapping("/login/otp/cancel")
    public void cancel(HttpServletRequest request, HttpServletResponse response) throws IOException {
        otp.clear(request.getSession(false));
        response.setHeader("Cache-Control", "no-store");
        response.sendRedirect(request.getContextPath() + "/login");
    }

    @ExceptionHandler(ChallengeException.class)
    @ResponseBody
    public ResponseEntity<Map<String, String>> challengeError(ChallengeException ex) {
        return ResponseEntity.status("restart".equals(ex.code()) ? 401 : 429)
                .cacheControl(CacheControl.noStore()).body(Map.of("error", ex.code(), "message", ex.getMessage()));
    }

    public record ChallengeView(DemoOtpService.Snapshot challenge, String csrfParameter, String csrfToken) { }
}
