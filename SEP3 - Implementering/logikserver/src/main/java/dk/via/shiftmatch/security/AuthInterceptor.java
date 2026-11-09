package dk.via.shiftmatch.security;

import dk.via.shiftmatch.exceptions.ApiException;
import dk.via.shiftmatch.exceptions.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

// Security: checks the token and the role before a controller is called (DD1, NFR-02).
// The logged-in user is put on the request, so the controllers can read it with @RequestAttribute.
@Component
public class AuthInterceptor implements HandlerInterceptor {
    public static final String USER = "authUser";
    private final TokenService tokenService;

    public AuthInterceptor(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method) || method.hasMethodAnnotation(PublicEndpoint.class)) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new ApiException(ErrorCode.NOT_LOGGED_IN, "Du skal være logget ind.");
        }
        AuthUser user = tokenService.validate(header.substring("Bearer ".length()));
        RequireRole required = method.getMethodAnnotation(RequireRole.class);
        if (required == null) {
            required = method.getBeanType().getAnnotation(RequireRole.class);
        }
        if (required != null && required.value() != user.role()) {
            throw new ApiException(ErrorCode.WRONG_ROLE, "Funktionen hører til den anden rolle.");
        }
        request.setAttribute(USER, user);
        return true;
    }
}
