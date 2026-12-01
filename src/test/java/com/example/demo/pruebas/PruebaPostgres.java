package com.example.demo.pruebas;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = {
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.properties.hibernate.hbm2ddl.halt_on_error=true",
    "spring.sql.init.mode=never",
    "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Import(PostgresDePruebas.class)
@Sql(statements = "TRUNCATE TABLE users, locations CASCADE")
public @interface PruebaPostgres {
}
