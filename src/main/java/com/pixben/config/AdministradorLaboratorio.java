
package com.pixben.config;

import com.pixben.model.Usuario;
import com.pixben.repository.UsuarioRepository;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("laboratorio")
public class AdministradorLaboratorio implements CommandLineRunner {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final DataSource dataSource;

    @Value("${server.address:}")
    private String direccion;

    public AdministradorLaboratorio(
            UsuarioRepository usuarios,
            PasswordEncoder encoder,
            DataSource dataSource) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.dataSource = dataSource;
    }

    @Override
    public void run(String... args) throws Exception {

        try (var conexion = dataSource.getConnection()) {
            String url = conexion.getMetaData().getURL();

            if (!url.split(";")[0].equals("jdbc:h2:mem:pixben_lab")
                    || !"127.0.0.1".equals(direccion)) {
                throw new IllegalStateException(
                        "Administrador permitido solo en laboratorio local");
            }
        }

        String password = System.getenv("PIXBEN_LAB_ADMIN_PASSWORD");

        if (password == null || password.length() < 12) {
            throw new IllegalStateException(
                    "Configura una contraseña de laboratorio");
        }

        String correo = "admin.lab@pixben.test";

        if (usuarios.findByCorreoIgnoreCase(correo).isEmpty()) {

            Usuario admin = new Usuario();

            admin.setNombre("Administrador");
            admin.setApellido("Laboratorio");
            admin.setCorreo(correo);
            admin.setPassword(encoder.encode(password));
            admin.setRol("admin");

            usuarios.save(admin);

            System.out.println(
                    "Administrador de laboratorio creado correctamente");
        }
    }
}
