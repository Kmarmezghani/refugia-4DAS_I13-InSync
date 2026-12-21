package com.awd.ms6visitesrendezvous;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(classes = com.awd.visites.Ms6VisitesRendezvousApplication.class)
class Ms6VisitesRendezvousApplicationTests {

    // Pas de Keycloak pendant les tests : le decodeur de token est simule
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void contextLoads() {
    }

}
