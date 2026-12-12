package team.dresscode.domain.member.controller;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import team.dresscode.domain.auth.service.AuthService;
import team.dresscode.domain.auth.service.GoogleCodeExchanger;
import team.dresscode.domain.auth.service.GoogleTokenVerifier;
import team.dresscode.domain.auth.service.GoogleUser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "springdoc.api-docs.enabled=true")
class MemberApiTest {
    @MockitoBean GoogleTokenVerifier google;
    @MockitoBean GoogleCodeExchanger codes;
    @Autowired AuthService auth;
    @LocalServerPort int port;

    private record Member(long userId, String token) {}

    private Member signUp() {
        var subject = "member-" + UUID.randomUUID();
        when(codes.exchange("code", "uri")).thenReturn("id-token");
        when(google.verify("id-token")).thenReturn(new GoogleUser(subject, "다운"));
        var login = auth.loginWithGoogle("code", "uri");
        return new Member(login.user().id(), login.tokens().accessToken());
    }

    private HttpResponse<String> send(String method, String path, String accessToken, String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        if (accessToken != null) {
            request.header("Authorization", "Bearer " + accessToken);
        }
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> patch(Member member, String body) throws Exception {
        return send("PATCH", "/me", member.token(), body);
    }

    private String me(Member member) throws Exception {
        var response = send("GET", "/me", member.token(), null);
        assertThat(response.statusCode()).isEqualTo(200);
        return response.body();
    }

    @Test
    void newMemberHasDefaults() throws Exception {
        var member = signUp();
        assertThat(me(member)).contains("\"code\":\"COMMON200\"", "\"userId\":" + member.userId(),
                "\"nickname\":\"다운\"", "\"terminologyEnabled\":true", "\"hasBaseDesign\":false",
                "\"hasHall\":false");
    }

    @Test
    void hasHallFollowsRegistration() throws Exception {
        var member = signUp();
        assertThat(send("PUT", "/me/hall", member.token(), "{\"mood\":\"BRIGHT\",\"size\":\"SMALL\"}")
                .statusCode()).isEqualTo(200);
        assertThat(me(member)).contains("\"hasHall\":true");
        assertThat(me(signUp())).contains("\"hasHall\":false");
    }

    @Test
    void patchChangesOnlySentValues() throws Exception {
        var member = signUp();
        var other = signUp();

        var response = patch(member, "{\"terminologyEnabled\":false}");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"message\":\"내 정보를 수정했습니다.\"", "\"nickname\":\"다운\"",
                "\"terminologyEnabled\":false").doesNotContain("hasHall");

        assertThat(patch(member, "{\"nickname\":\"  새 이름 \"}").body())
                .contains("\"nickname\":\"새 이름\"", "\"terminologyEnabled\":false");
        assertThat(patch(member, "{}").statusCode()).isEqualTo(200);
        assertThat(patch(member, "{\"nickname\":null,\"terminologyEnabled\":null}").statusCode()).isEqualTo(200);
        assertThat(me(member)).contains("\"nickname\":\"새 이름\"", "\"terminologyEnabled\":false");
        assertThat(me(other)).contains("\"nickname\":\"다운\"", "\"terminologyEnabled\":true");
    }

    @Test
    void nicknameMustBeOneToTwentyCharacters() throws Exception {
        var member = signUp();
        var body = "{\"nickname\":\"%s\"}";
        assertThat(patch(member, body.formatted("🌸".repeat(20))).statusCode()).isEqualTo(200);
        assertThat(patch(member, body.formatted("가")).statusCode()).isEqualTo(200);
        for (var bad : new String[] {
                body.formatted(""), body.formatted("   "), body.formatted("가".repeat(21)),
                "{\"nickname\":\"바뀌면 안 됨\",\"terminologyEnabled\":\"abc\"}", "not json"}) {
            var response = patch(member, bad);
            assertThat(response.statusCode()).as(bad).isEqualTo(400);
            assertThat(response.body()).as(bad).contains("\"code\":\"COMMON400\"");
        }
        assertThat(me(member)).contains("\"nickname\":\"가\"", "\"terminologyEnabled\":true");
    }

    @Test
    void requiresLogin() throws Exception {
        for (var method : new String[] {"GET", "PATCH"}) {
            var response = send(method, "/me", null, method.equals("PATCH") ? "{}" : null);
            assertThat(response.statusCode()).isEqualTo(401);
            assertThat(response.body()).contains("\"code\":\"AUTH401\"");
        }
    }

    @Test
    void apiDocsIncludeMemberOperations() throws Exception {
        var docs = send("GET", "/v3/api-docs", signUp().token(), null);
        assertThat(docs.body()).contains("\"/me\"", "terminologyEnabled", "hasBaseDesign");
    }
}
