package example.dsg_be.global.accesslog;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 개인정보처리시스템 접속기록 (누가 · 언제 · 어디서 · 무엇을)
 * 형식: 일시 | 아이디 | 권한 | 접속 IP | 요청 | 수행 업무 | 결과 코드 | 처리 시간
 * 비밀번호·토큰·요청 본문은 기록하지 않음 (로그인 요청의 아이디만 추출)
 */
public class AccessLogFilter extends OncePerRequestFilter {
    private static final Logger ACCESS_LOG = LoggerFactory.getLogger("ACCESS_LOG");
    private static final String LOGIN_PATH = "/main/login";
    private static final int LOGIN_BODY_LIMIT = 1024;
    private static final Pattern USERNAME_IN_BODY = Pattern.compile("\"username\"\\s*:\\s*\"([^\"]{1,50})\"");
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9_.@-]{1,50}");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        long start = System.currentTimeMillis();
        boolean isLogin = LOGIN_PATH.equals(request.getRequestURI());
        HttpServletRequest target = isLogin ? new ContentCachingRequestWrapper(request, LOGIN_BODY_LIMIT) : request;

        try {
            filterChain.doFilter(target, response);
        } finally {
            try {
                ACCESS_LOG.info(String.join(" | ",
                        who(target, isLogin),
                        role(),
                        clientIp(request),
                        clean(request.getMethod() + " " + request.getRequestURI()
                                + (request.getQueryString() != null ? "?" + request.getQueryString() : "")),
                        AccessAction.describe(request.getMethod(), request.getRequestURI()),
                        String.valueOf(response.getStatus()),
                        (System.currentTimeMillis() - start) + "ms"));
            } catch (Exception ignored) {
                // 접속기록 실패가 서비스 요청을 막지 않도록 무시
            }
        }
    }

    private String who(HttpServletRequest request, boolean isLogin) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return safeId(auth.getName());
        }
        if (isLogin && request instanceof ContentCachingRequestWrapper wrapper) {
            Matcher m = USERNAME_IN_BODY.matcher(new String(wrapper.getContentAsByteArray(), StandardCharsets.UTF_8));
            if (m.find()) {
                return safeId(m.group(1));
            }
        }
        return "-";
    }

    private String role() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth instanceof AnonymousAuthenticationToken) {
            return "-";
        }
        String roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.joining(","));
        return roles.isEmpty() ? "-" : clean(roles);
    }

    /**
     * 접속 IP: nginx 가 실제 접속 주소로 덮어써서 넘기는 X-Real-IP 만 사용 (사용자가 위조 불가)
     * CF-Connecting-IP·X-Forwarded-For 는 사용자가 임의로 넣어 보낼 수 있어 사용하지 않음
     */
    private String clientIp(HttpServletRequest request) {
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return clean(realIp.trim());
        }
        return clean(request.getRemoteAddr());
    }

    private String safeId(String id) {
        return id != null && SAFE_ID.matcher(id).matches() ? id : "(형식 외 아이디)";
    }

    private String clean(String value) {
        return value == null ? "-" : value.replaceAll("[\\r\\n|]", "_");
    }
}
