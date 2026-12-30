package com.meteowatch.user;

import com.jayway.jsonpath.JsonPath;
import com.meteowatch.user.config.GatewayRolesConverter;
import com.meteowatch.user.repository.AbonnementRepository;
import com.meteowatch.user.repository.UtilisateurRepository;
import com.meteowatch.user.repository.VilleFavoriteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** API complete avec H2 et des jetons simules : ni PostgreSQL, ni Keycloak, ni Eureka. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:user_test",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.config.import=",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
class UserServiceApplicationTests {

    private static final String ME = "/api/users/me";
    private static final String ABOS = ME + "/subscriptions";
    private static final String FAVORIS = ME + "/favorites";

    @Autowired
    MockMvc mvc;
    @Autowired
    UtilisateurRepository utilisateurs;
    @Autowired
    AbonnementRepository abonnements;
    @Autowired
    VilleFavoriteRepository favoris;

    @BeforeEach
    void vider() {
        abonnements.deleteAll();
        favoris.deleteAll();
        utilisateurs.deleteAll();
    }

    @Test
    void sansJetonRefuseMaisSanteEtSwaggerOuverts() throws Exception {
        mvc.perform(get(ME)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/actuator/info")).andExpect(status().isUnauthorized());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/users/me'].get.parameters").doesNotExist());
    }

    @Test
    void profilCreeUneSeuleFoisDepuisLeJeton() throws Exception {
        for (int i = 0; i < 2; i++) {
            mvc.perform(get(ME).with(user("ali"))).andExpect(status().isOk())
                    .andExpect(jsonPath("$.keycloakId").value("ali"))
                    .andExpect(jsonPath("$.nom").value("Nom ali"))
                    .andExpect(jsonPath("$.email").value("ali@meteowatch.tn"));
        }
        org.junit.jupiter.api.Assertions.assertEquals(1, utilisateurs.count());
    }

    @Test
    void profilModifieEtConserve() throws Exception {
        mvc.perform(json(put(ME), "{\"nom\":\"Ali B\",\"email\":\"b@test.tn\",\"telephone\":\"+216 20123456\"}")
                .with(user("ali"))).andExpect(status().isOk());
        mvc.perform(get(ME).with(user("ali")))
                .andExpect(jsonPath("$.nom").value("Ali B"))
                .andExpect(jsonPath("$.telephone").value("+216 20123456"));
        mvc.perform(json(put(ME), "{\"nom\":\"\",\"email\":\"pas-un-email\"}").with(user("ali")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", allOf(hasKey("nom"), hasKey("email"))));
    }

    @Test
    void villesFavorites() throws Exception {
        mvc.perform(json(post(FAVORIS), "{\"ville\":\"Tunis\"}").with(user("ali"))).andExpect(status().isCreated());
        mvc.perform(json(post(FAVORIS), "{\"ville\":\"tunis\"}").with(user("ali"))).andExpect(status().isConflict());
        mvc.perform(json(post(FAVORIS), "{\"ville\":\" \"}").with(user("ali"))).andExpect(status().isBadRequest());
        mvc.perform(get(FAVORIS).with(user("maha"))).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(delete(FAVORIS + "/Tunis").with(user("maha"))).andExpect(status().isNotFound());
        mvc.perform(delete(FAVORIS + "/Tunis").with(user("ali"))).andExpect(status().isNoContent());
        mvc.perform(get(FAVORIS).with(user("ali"))).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void abonnementsCycleComplet() throws Exception {
        int id = abonner("ali", "Nord", "ORANGE", "EMAIL", true);
        mvc.perform(json(post(ABOS), abo("nord", "VERT", "EMAIL", true)).with(user("ali")))
                .andExpect(status().isConflict());
        int push = abonner("ali", "Nord", "VERT", "PUSH", true);
        mvc.perform(json(put(ABOS + "/" + push), abo("Nord", "VERT", "EMAIL", true)).with(user("ali")))
                .andExpect(status().isConflict());
        mvc.perform(json(put(ABOS + "/" + id), abo("Nord", "ROUGE", "EMAIL", false)).with(user("ali")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.niveauMin").value("ROUGE"))
                .andExpect(jsonPath("$.actif").value(false));
        mvc.perform(delete(ABOS + "/" + id).with(user("ali"))).andExpect(status().isNoContent());
        mvc.perform(delete(ABOS + "/" + id).with(user("ali"))).andExpect(status().isNotFound());
    }

    @Test
    void abonnementInvalide() throws Exception {
        mvc.perform(json(post(ABOS), abo("Nord", "VIOLET", "EMAIL", true)).with(user("ali")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.details.niveauMin").exists());
        mvc.perform(json(post(ABOS), abo("Nord", "VERT", "SMS", true)).with(user("ali")))
                .andExpect(status().isBadRequest());
        mvc.perform(delete(ABOS + "/abc").with(user("ali"))).andExpect(status().isBadRequest());
    }

    @Test
    void abonnementDUnAutreInaccessible() throws Exception {
        int id = abonner("ali", "Nord", "ORANGE", "EMAIL", true);
        mvc.perform(get(ABOS).with(user("maha"))).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(json(put(ABOS + "/" + id), abo("Sud", "VERT", "PUSH", true)).with(user("maha")))
                .andExpect(status().isNotFound());
        mvc.perform(delete(ABOS + "/" + id).with(user("maha"))).andExpect(status().isNotFound());
        mvc.perform(get(ABOS).with(user("ali"))).andExpect(jsonPath("$[0].region").value("Nord"));
    }

    @Test
    void abonnesFiltresParRegionEtNiveauSansJeton() throws Exception {
        abonner("ali", "Nord", "ORANGE", "EMAIL", true);
        abonner("maha", "Nord", "VERT", "PUSH", true);
        abonner("maha", "Nord", "VERT", "EMAIL", false);
        abonner("maha", "Sud", "VERT", "PUSH", true);
        String uri = "/api/users/subscribers";
        mvc.perform(get(uri).param("region", "Nord")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get(uri).param("region", "Nord").param("niveau", "JAUNE"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].keycloakId").value("maha"))
                .andExpect(jsonPath("$[0].email").value("maha@meteowatch.tn"))
                .andExpect(jsonPath("$[0].canal").value("PUSH"));
        mvc.perform(get(uri).param("region", "Nord").param("niveau", "ORANGE")).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get(uri).param("region", "Nord").param("niveau", "BLEU")).andExpect(status().isBadRequest());
        mvc.perform(get(uri)).andExpect(status().isBadRequest());
    }

    @Test
    void listeCompleteReserveeAAdmin() throws Exception {
        abonner("ali", "Nord", "ORANGE", "EMAIL", true);
        mvc.perform(get("/api/users").with(user("ali"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/users").with(jeton("maha", "admin"))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].keycloakId").value("ali"))
                .andExpect(jsonPath("$[0].abonnements[0].region").value("Nord"));
    }

    private int abonner(String qui, String region, String niveau, String canal, boolean actif) throws Exception {
        String corps = mvc.perform(json(post(ABOS), abo(region, niveau, canal, actif)).with(user(qui)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(corps, "$.id");
    }

    private static String abo(String region, String niveau, String canal, boolean actif) {
        return "{\"region\":\"%s\",\"niveauMin\":\"%s\",\"canal\":\"%s\",\"actif\":%s}"
                .formatted(region, niveau, canal, actif);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder req, String corps) {
        return req.contentType(MediaType.APPLICATION_JSON).content(corps);
    }

    private static RequestPostProcessor user(String sub) {
        return jeton(sub, "user");
    }

    /** Jeton au format Keycloak ; les roles passent par le vrai convertisseur du service. */
    private static RequestPostProcessor jeton(String sub, String role) {
        return jwt().jwt(j -> j.subject(sub)
                        .claim("email", sub + "@meteowatch.tn")
                        .claim("name", "Nom " + sub)
                        .claim("resource_access", Map.of("gateway", Map.of("roles", List.of(role)))))
                .authorities(new GatewayRolesConverter());
    }
}
