package ua.sumdu.bookcatalog.web.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;

/**
 * Лаб 9: конфігурація Spring Security. Два ланцюги фільтрів:
 * <ol>
 *   <li>{@code /api/**}, {@code /actuator/**}, {@code /comments/**} (лаб 10) — REST-клієнти (Postman, curl): HTTP Basic, без сесії й CSRF,
 *       відповіді 401/403 у форматі ApiError (JSON);</li>
 *   <li>решта — HTML-сторінки: форма логіну, сесія, CSRF-токен у формах, сторінка /403.</li>
 * </ol>
 * Шаблони адрес задано через AntPathRequestMatcher: окрім DispatcherServlet у застосунку є сервлет
 * H2 Console, і рядкові шаблони Spring Security не може однозначно віднести до Spring MVC.
 */
@Configuration
@EnableMethodSecurity(jsr250Enabled = true)   // @RolesAllowed у сервісах core (+ @PreAuthorize/@PostAuthorize)
public class SecurityConfig {

    static final String USER = "USER";
    static final String ADMIN = "ADMIN";

    /** BCrypt: адаптивний хеш із сіллю; той самий бін хешує паролі під час реєстрації (порт PasswordHasher). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Ланцюг для API: перевіряється першим (@Order(1)) і обслуговує лише свої адреси (securityMatcher). */
    @Bean
    @Order(1)
    public SecurityFilterChain apiSecurity(HttpSecurity http, ObjectMapper objectMapper) throws Exception {
        JsonSecurityHandlers json = new JsonSecurityHandlers(objectMapper);
        http.securityMatcher(new OrRequestMatcher(ant("/api/**"), ant("/actuator/**"), ant("/comments/**")))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(ant("/actuator/health")).permitAll()
                .requestMatchers(ant(HttpMethod.GET, "/api/**")).hasAnyRole(USER, ADMIN)
                // відгуки — будь-який автентифікований читач; права на чужий відгук перевіряє CommentService
                .requestMatchers(ant(HttpMethod.POST, "/api/books/*/comments"), ant("/api/comments/**"),
                                 ant(HttpMethod.DELETE, "/api/books/*/comments/*"),
                                 ant(HttpMethod.POST, "/comments/delete")).hasAnyRole(USER, ADMIN)   // лаб 10
                .requestMatchers(ant("/api/**"), ant("/actuator/**")).hasRole(ADMIN)
                .anyRequest().denyAll())
            .httpBasic(basic -> basic.authenticationEntryPoint(json))   // без облікових даних → 401 + WWW-Authenticate
            .exceptionHandling(ex -> ex.authenticationEntryPoint(json).accessDeniedHandler(json))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(AbstractHttpConfigurer::disable);   // немає сесійних cookie — немає й CSRF-атаки
        return http.build();
    }

    /** Ланцюг для сторінок. */
    @Bean
    @Order(2)
    public SecurityFilterChain webSecurity(HttpSecurity http, WebAccessDeniedHandler accessDenied) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(ant("/css/**"), ant("/js/**"), ant("/images/**"), ant("/img/**"),
                                 ant("/favicon.ico")).permitAll()
                .requestMatchers(ant("/login"), ant("/register"), ant("/confirm"),
                                 ant("/403"), ant("/404"), ant("/error"), ant("/")).permitAll()
                .requestMatchers(ant("/dev/**")).permitAll()             // скринька GreenMail (лише профіль local-mail)
                .requestMatchers(ant("/h2-console/**")).hasRole(ADMIN)
                // зміна каталогу — лише ADMIN (перевіряється до загального правила GET /books/**)
                .requestMatchers(ant("/books/add"), ant("/books/*/edit"), ant("/books/*/delete")).hasRole(ADMIN)
                .requestMatchers(ant(HttpMethod.GET, "/books/**"), ant(HttpMethod.GET, "/users/**")).hasAnyRole(USER, ADMIN)
                .requestMatchers(ant(HttpMethod.POST, "/books/*/comments"),
                                 ant(HttpMethod.POST, "/books/*/comments/*/delete")).hasAnyRole(USER, ADMIN)
                .requestMatchers(ant("/books/**")).hasRole(ADMIN)
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")                 // власна сторінка templates/auth/login.html
                .defaultSuccessUrl("/books")         // після входу — /books (або сторінка, з якої перенаправили на логін)
                .failureHandler((req, res, e) -> res.sendRedirect(req.getContextPath()
                        + (e instanceof DisabledException ? "/login?disabled" : "/login?error")))
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")                // POST з CSRF-токеном
                .logoutSuccessUrl("/login?logout")
                .permitAll())
            .exceptionHandling(ex -> ex.accessDeniedHandler(accessDenied))
            // H2 Console працює у фреймах і надсилає власні форми без CSRF-токена
            .csrf(csrf -> csrf.ignoringRequestMatchers(ant("/h2-console/**")))
            .headers(h -> h.frameOptions(f -> f.sameOrigin()));
        return http.build();
    }

    private static AntPathRequestMatcher ant(String pattern) {
        return AntPathRequestMatcher.antMatcher(pattern);
    }

    private static AntPathRequestMatcher ant(HttpMethod method, String pattern) {
        return AntPathRequestMatcher.antMatcher(method, pattern);
    }
}
