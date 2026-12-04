package cl.duoc.toyworld;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// Se excluye el usuario "user" con contraseña autogenerada que Spring Security crea por defecto:
// aquí los usuarios viven en la base de datos y se autentican con JWT.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class ToyworldApplication {

    public static void main(String[] args) {
        SpringApplication.run(ToyworldApplication.class, args);
    }
}
