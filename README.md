# 🚀 Spring Boot MVC Security Demo – User Registration with Validation, bcrypt & JPA

This project extends the previous Spring Security + JPA example by adding a **complete user registration module**. New users can sign up with a username, password, first name, last name, and email. The password is securely hashed with **bcrypt**, and the user is automatically assigned the default role `ROLE_EMPLOYEE`. The registration form includes **server‑side validation** using Bean Validation (JSR 380) and displays error messages using Thymeleaf. After successful registration, the user can log in immediately. A custom **`AuthenticationSuccessHandler`** stores the user object in the HTTP session for later use.

---

## 📦 Technologies Used

| Category                | Technology                                                                               | Icon |
|-------------------------|------------------------------------------------------------------------------------------|------|
| **Backend**             | Spring Boot 3.4.3, Spring MVC, Spring Security, Spring Data JPA (Hibernate)              | 🍃   |
| **Frontend**            | Thymeleaf, HTML5, Bootstrap 5, CSS                                                       | 🎨   |
| **Security**            | Spring Security 6, bcrypt password encoder, custom `UserDetailsService`                  | 🔐   |
| **Validation**          | Jakarta Bean Validation (Hibernate Validator)                                            | ✅   |
| **Database**            | MySQL                                                                                    | 🗄️   |
| **Build Tool**          | Maven                                                                                    | 📦   |
| **Development**         | Java 17, Spring Boot DevTools (hot reload)                                               | ☕   |

---

## 📁 Project Structure (Updated)

```
03-spring-boot-spring-mvc-security-jpa-hibernate-bcrypt/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── dev/jaqs/springboot/demosecurity/
│   │   │       ├── DemosecurityApplication.java
│   │   │       ├── controller/
│   │   │       │   ├── DemoController.java
│   │   │       │   ├── LoginController.java
│   │   │       │   └── RegistrationController.java      # 🆕 Handles registration form
│   │   │       ├── security/
│   │   │       │   ├── DemoSecurityConfig.java          # 🔐 Updated with custom success handler
│   │   │       │   └── CustomAuthenticationSuccessHandler.java # 🆕 Stores user in session after login
│   │   │       ├── service/
│   │   │       │   ├── UserService.java                 # Added save(WebUser) method
│   │   │       │   └── UserServiceImpl.java
│   │   │       ├── dao/
│   │   │       │   ├── UserDao.java                     # Added save(User) method
│   │   │       │   ├── UserDaoImpl.java
│   │   │       │   ├── RoleDao.java
│   │   │       │   └── RoleDaoImpl.java
│   │   │       ├── entity/
│   │   │       │   ├── User.java                         # Added firstName, lastName, email fields
│   │   │       │   └── Role.java
│   │   │       └── user/
│   │   │           └── WebUser.java                      # 🆕 DTO for registration form with validation
│   │   └── resources/
│   │       ├── static/css/style.css
│   │       ├── templates/
│   │       │   ├── ... (existing: home, leaders, systems, login, access-denied)
│   │       │   └── register/
│   │       │       ├── registration-form.html           # 🆕 Registration form
│   │       │       └── registration-confirmation.html   # 🆕 Success page
│   │       └── application.properties
│   └── test/
└── pom.xml                                               # 📦 Added spring-boot-starter-validation
```

---

## 🗄️ Database Schema Enhancements

The `user` table now includes additional columns for personal information:

```sql
CREATE TABLE user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(68) NOT NULL,
    enabled TINYINT(1) NOT NULL,
    first_name VARCHAR(50),
    last_name VARCHAR(50),
    email VARCHAR(100)
);

CREATE TABLE role (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE users_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES user(id),
    FOREIGN KEY (role_id) REFERENCES role(id)
);
```

The `first_name`, `last_name`, and `email` columns are added to store user details. The `role` table should contain at least `ROLE_EMPLOYEE`.

---

## 🧱 JPA Entities – Updated

### `User.java` (new fields)

```java
@Entity
@Table(name = "user")
public class User {
    // existing fields id, userName, password, enabled, roles

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Column(name = "email")
    private String email;

    // getters & setters
}
```

### `Role.java` (unchanged)

---

## 📝 Registration DTO – `WebUser.java`

The registration form uses a separate DTO (`WebUser`) to capture input. It is **not an entity** – it only carries data from the form to the controller.

```java
public class WebUser {

    @NotNull(message = "is required")
    @Size(min = 1, message = "is required")
    private String userName;

    @NotNull(message = "is required")
    @Size(min = 1, message = "is required")
    private String password;

    @NotNull(message = "is required")
    @Size(min = 1, message = "is required")
    private String firstName;

    @NotNull(message = "is required")
    @Size(min = 1, message = "is required")
    private String lastName;

    @NotNull(message = "is required")
    @Size(min = 1, message = "is required")
    @Pattern(regexp = "^[_A-Za-z0-9-\\+]+(\\.[_A-Za-z0-9-]+)*@[A-Za-z0-9-]+(\\.[A-Za-z0-9]+)*(\\.[A-Za-z]{2,})$",
             message = "must be a valid email")
    private String email;

    // getters & setters
}
```

**Validation annotations**:
- `@NotNull` + `@Size(min=1)` ensure the field is not empty.
- `@Pattern` on email validates the format using a regex.

---

## 🎮 Registration Controller – `RegistrationController.java`

The controller handles two endpoints:

- `GET /register/showRegistrationForm` – displays the empty form.
- `POST /register/processRegistrationForm` – processes the submitted form.

```java
@Controller
@RequestMapping("/register")
public class RegistrationController {

    private Logger logger = Logger.getLogger(getClass().getName());
    private UserService userService;

    @Autowired
    public RegistrationController(UserService userService) {
        this.userService = userService;
    }

    // Trims input strings (e.g., spaces become null)
    @InitBinder
    public void initBinder(WebDataBinder dataBinder) {
        StringTrimmerEditor editor = new StringTrimmerEditor(true);
        dataBinder.registerCustomEditor(String.class, editor);
    }

    @GetMapping("/showRegistrationForm")
    public String showRegistrationForm(Model model) {
        model.addAttribute("webUser", new WebUser());
        return "register/registration-form";
    }

    @PostMapping("/processRegistrationForm")
    public String processRegistrationForm(
            @Valid @ModelAttribute("webUser") WebUser webUser,
            BindingResult bindingResult,
            HttpSession session,
            Model model) {

        String userName = webUser.getUserName();
        logger.info("Processing registration for: " + userName);

        // 1. Check validation errors
        if (bindingResult.hasErrors()) {
            return "register/registration-form";
        }

        // 2. Check if username already exists
        User existing = userService.findByUserName(userName);
        if (existing != null) {
            model.addAttribute("webUser", new WebUser());
            model.addAttribute("registrationError", "User name already exists.");
            logger.warning("User name already exists.");
            return "register/registration-form";
        }

        // 3. Save the new user
        userService.save(webUser);
        logger.info("Successfully created user: " + userName);

        // 4. Store user in session (optional – used for confirmation page)
        session.setAttribute("user", webUser);

        return "register/registration-confirmation";
    }
}
```

**Key steps**:
- `@Valid` triggers validation on the `WebUser` object.
- `BindingResult` captures any validation errors.
- If the username already exists in the database, an error message is added to the model and the form is redisplayed.
- On success, the user is saved and a confirmation page is shown.

---

## 🔐 Service & DAO – Saving a New User

### `UserDao.java` – added `save` method

```java
public interface UserDao {
    User findByUserName(String userName);
    void save(User theUser);      // new method
}
```

### `UserDaoImpl.java` – implementation

```java
@Override
@Transactional
public void save(User theUser) {
    entityManager.merge(theUser);
}
```

`merge` inserts a new user or updates an existing one. Because the user is new (no `id` set), it performs an `INSERT`.

### `UserService.java` – added `save(WebUser)` method

```java
public interface UserService extends UserDetailsService {
    User findByUserName(String userName);
    void save(WebUser webUser);   // new method
}
```

### `UserServiceImpl.java` – `save` implementation

```java
@Override
public void save(WebUser webUser) {
    User user = new User();
    user.setUserName(webUser.getUserName());
    user.setPassword(passwordEncoder.encode(webUser.getPassword())); // bcrypt
    user.setFirstName(webUser.getFirstName());
    user.setLastName(webUser.getLastName());
    user.setEmail(webUser.getEmail());
    user.setEnabled(true);

    // Assign default role "ROLE_EMPLOYEE"
    Role employeeRole = roleDao.findRoleByName("ROLE_EMPLOYEE");
    user.setRoles(Arrays.asList(employeeRole));

    userDao.save(user);
}
```

- The password is **encoded using bcrypt** before storing.
- The user is enabled by default.
- The default role is fetched from the database using `RoleDao`.

---

## 🔑 Custom Authentication Success Handler

After a successful login, we may want to store the full `User` object in the session for easy access (e.g., to display the user's name in the UI). Spring Security allows this via a custom `AuthenticationSuccessHandler`.

### `CustomAuthenticationSuccessHandler.java`

```java
@Component
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private UserService userService;

    public CustomAuthenticationSuccessHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication)
            throws IOException, ServletException {

        System.out.println("CustomAuthenticationSuccessHandler invoked");

        String userName = authentication.getName();
        User theUser = userService.findByUserName(userName);

        // Store user in session
        HttpSession session = request.getSession();
        session.setAttribute("user", theUser);

        // Redirect to home page
        response.sendRedirect(request.getContextPath() + "/");
    }
}
```

This handler is invoked after a successful login. It retrieves the full `User` entity from the database and places it in the HTTP session.

---

## 🔐 Security Configuration – Updated

The `DemoSecurityConfig` now:

- Permits all requests under `/register/**` (so unauthenticated users can register).
- Uses the custom `AuthenticationSuccessHandler`.
- Injects the `UserService` into the authentication provider (unchanged).

```java
@Configuration
public class DemoSecurityConfig {

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(UserService userService) {
        DaoAuthenticationProvider auth = new DaoAuthenticationProvider();
        auth.setUserDetailsService(userService);
        auth.setPasswordEncoder(passwordEncoder());
        return auth;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           AuthenticationSuccessHandler customAuthenticationSuccessHandler)
            throws Exception {

        http.authorizeHttpRequests(configurer ->
                configurer
                        .requestMatchers("/").hasRole("EMPLOYEE")
                        .requestMatchers("/leaders/**").hasRole("MANAGER")
                        .requestMatchers("/systems/**").hasRole("ADMIN")
                        .requestMatchers("/register/**").permitAll()   // <-- allow registration
                        .anyRequest().authenticated()
                )
                .formLogin(form ->
                        form
                                .loginPage("/showMyLoginPage")
                                .loginProcessingUrl("/authenticateTheUser")
                                .successHandler(customAuthenticationSuccessHandler) // <-- custom handler
                                .permitAll()
                )
                .logout(logout -> logout.permitAll())
                .exceptionHandling(configurer ->
                        configurer.accessDeniedPage("/access-denied")
                );

        return http.build();
    }
}
```

---

## 🌐 Thymeleaf Templates

### `registration-form.html` (excerpt)

The form binds to `webUser` and displays validation errors.

```html
<form th:action="@{/register/processRegistrationForm}"
      th:object="${webUser}" method="POST">

    <!-- Display global error if username exists -->
    <div th:if="${param.registrationError}">
        <div class="alert alert-danger" th:text="${param.registrationError}"></div>
    </div>

    <!-- Username field -->
    <input type="text" th:field="*{userName}" placeholder="Username (*)" />
    <div th:if="${#fields.hasErrors('userName')}" class="text-danger">
        <ul>
            <li th:each="err : ${#fields.errors('userName')}" th:text="'User name ' + ${err}" />
        </ul>
    </div>

    <!-- Password, first name, last name, email similarly -->
    ...
</form>
```

- `#fields.hasErrors('field')` checks if a field has validation errors.
- `#fields.errors('field')` returns the error messages.

### `registration-confirmation.html`

Displays the submitted data and a link to the login page.

```html
<ul>
    <li th:text="'User name: ' + ${webUser.userName}"></li>
    <li th:text="'First name: ' + ${webUser.firstName}"></li>
    <li th:text="'Last name: ' + ${webUser.lastName}"></li>
    <li th:text="'Email: ' + ${webUser.email}"></li>
</ul>
<a th:href="@{/showMyLoginPage}">Login with new user name</a>
```

---

## 📊 Registration Process Flow

```mermaid
graph TD
    A[User clicks 'Register'] --> B[GET /register/showRegistrationForm]
    B --> C[Display empty form]
    C --> D[User fills form and submits]
    D --> E[POST /register/processRegistrationForm]
    E --> F{Validation OK?}
    F -->|No| C
    F -->|Yes| G{Username exists?}
    G -->|Yes| C[with error message]
    G -->|No| H[Create User entity]
    H --> I[Encode password with bcrypt]
    I --> J[Assign default role ROLE_EMPLOYEE]
    J --> K[Save via UserDao]
    K --> L[Show confirmation page]
    L --> M[User clicks 'Login' link]
    M --> N[Login page]
    N --> O[User logs in]
    O --> P[CustomAuthenticationSuccessHandler stores user in session]
    P --> Q[Redirect to home page]
```

---

## ✅ Testing the Registration

1. **Start the application** (ensure MySQL is running and database is created).
2. **Navigate to** [http://localhost:8080/register/showRegistrationForm](http://localhost:8080/register/showRegistrationForm)
3. **Fill the form** (e.g., username: `newuser`, password: `secret`, first name: `New`, last name: `User`, email: `new@example.com`).
4. **Submit** – you should see the confirmation page.
5. **Click the login link** and log in with the new credentials.
6. After login, you'll be redirected to the home page. The custom success handler stored the user in session, so you could (if you added UI code) display the user's name.

---

## 📚 Key Concepts Demonstrated (Registration)

| Concept                          | Implementation                                                                 |
|----------------------------------|--------------------------------------------------------------------------------|
| ✅ **User Registration**           | Dedicated controller, DTO, and service method                                 |
| ✅ **Form Validation**             | `@Valid`, `BindingResult`, `@NotNull`, `@Size`, `@Pattern` on `WebUser`        |
| ✅ **Password Encoding**           | `BCryptPasswordEncoder` before saving                                          |
| ✅ **Default Role Assignment**     | New users automatically get `ROLE_EMPLOYEE`                                   |
| ✅ **Unique Username Check**       | Query database before saving, show error if exists                            |
| ✅ **Custom Login Success Handler**| Store full `User` object in session after login                               |
| ✅ **Security Configuration**      | Permit registration URLs, set custom success handler                          |
| ✅ **Thymeleaf Error Display**     | `#fields.hasErrors`, `#fields.errors`                                         |
| ✅ **Session Management**          | Store user in `HttpSession` for later use                                     |

---

## 🧪 Maven Dependencies Added

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

This starter brings `jakarta.validation` API and Hibernate Validator.

---

## 🔮 Next Steps & Enhancements

- Add **email confirmation** or **account activation** via email link.
- Implement **password strength validation** (e.g., using a custom validator).
- Add **profile editing** for logged-in users.
- Use **Spring Data JPA repositories** instead of manual DAO implementations.
- Add **remember‑me** authentication.
- Internationalize validation messages.

---

## 📖 References

- [Spring Boot Validation](https://docs.spring.io/spring-boot/reference/features/validation.html)
- [Spring Security – Custom Authentication Success Handler](https://www.baeldung.com/spring-security-redirect-login-success)
- [BCrypt Password Encoding](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html#authentication-password-storage-bcrypt)
- [Thymeleaf Field Errors](https://www.thymeleaf.org/doc/tutorials/3.1/thymeleafspring.html#field-errors)

---

**Happy Registering!** 🔐🚀  
If you found this project helpful, please ⭐ it on GitHub!