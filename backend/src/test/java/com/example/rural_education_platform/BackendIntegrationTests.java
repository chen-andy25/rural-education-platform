package com.example.rural_education_platform;

import com.example.rural_education_platform.dto.LoginDTO;
import com.example.rural_education_platform.exception.AppException;
import com.example.rural_education_platform.service.AuthRefreshTokenService;
import com.example.rural_education_platform.websocket.WebSocketEventService;
import com.example.rural_education_platform.vo.LoginResponseVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Sql(scripts = {"/schema.sql", "/data.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class BackendIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuthRefreshTokenService authRefreshTokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @SpyBean
    private WebSocketEventService webSocketEventService;

    @BeforeEach
    void prepareTestUploads() throws Exception {
        Path uploadDir = Path.of("test-uploads");
        Files.createDirectories(uploadDir);
        Files.writeString(uploadDir.resolve("test_resource.txt"), "test resource for download");
    }

    @Test
    void loginRefreshAndMeFlowWorks() throws Exception {
        AuthSession session = login("student1", "123456");

        mockMvc.perform(get("/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.username").value("student1"));

        mockMvc.perform(post("/auth/refresh")
                        .cookie(session.refreshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.access_token").isNotEmpty());
    }

    @Test
    void refreshEndpointReturnsAuthRefreshMissingWhenCookieAbsent() throws Exception {
        mockMvc.perform(post("/auth/refresh"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("AUTH_REFRESH_MISSING"));
    }

    @Test
    void refreshEndpointReturnsAuthRefreshInvalidForUnknownToken() throws Exception {
        Cookie fakeRefreshCookie = new Cookie("refresh_token", "invalid-refresh-token");
        fakeRefreshCookie.setPath("/auth");

        mockMvc.perform(post("/auth/refresh")
                        .cookie(fakeRefreshCookie))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("AUTH_REFRESH_INVALID"));
    }

    @Test
    void refreshEndpointReturnsAuthRefreshExpiredWhenTokenExpired() throws Exception {
        AuthSession session = login("student1", "123456");
        jdbcTemplate.update("UPDATE auth_refresh_tokens SET expires_at = DATEADD('DAY', -1, CURRENT_TIMESTAMP), revoked_at = NULL");

        mockMvc.perform(post("/auth/refresh")
                        .cookie(session.refreshCookie))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("AUTH_REFRESH_EXPIRED"));
    }

    @Test
    void refreshTokenReuseDetectionRevokesEntireFamily() {
        LoginDTO loginDTO = new LoginDTO();
        loginDTO.setUsername("student1");
        loginDTO.setPassword("123456");

        LoginResponseVO initialLogin = (LoginResponseVO) authRefreshTokenService.login(loginDTO).getData();
        String initialToken = initialLogin.getToken();
        LoginResponseVO rotatedLogin = (LoginResponseVO) authRefreshTokenService.refreshToken(initialToken).getData();
        String rotatedToken = rotatedLogin.getToken();

        assertThat(rotatedToken).isNotEqualTo(initialToken);

        assertThatThrownBy(() -> authRefreshTokenService.refreshToken(initialToken))
                .isInstanceOf(AppException.class)
                .satisfies((exception) -> assertThat(((AppException) exception).getErrorCode()).isEqualTo("AUTH_REFRESH_REUSE_DETECTED"));

        assertThatThrownBy(() -> authRefreshTokenService.refreshToken(rotatedToken))
                .isInstanceOf(AppException.class)
                .satisfies((exception) -> assertThat(((AppException) exception).getErrorCode()).isEqualTo("AUTH_REFRESH_REUSE_DETECTED"));
    }

    @Test
    void studentTeacherParentMatchFlowReachesMatched() throws Exception {
        AuthSession studentSession = login("student1", "123456");
        MvcResult createResult = mockMvc.perform(post("/student/matches/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"teacher_id":2,"request_message":"希望获得英语辅导"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("pending"))
                .andReturn();

        int matchId = readJson(createResult).path("data").path("id").asInt();

        AuthSession teacherSession = login("teacher2", "123456");
        mockMvc.perform(put("/teacher/matches/" + matchId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"approved":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("pending_parent"));

        AuthSession parentSession = login("parent1", "123456");
        mockMvc.perform(patch("/parent/matches/" + matchId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(parentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"approved":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("matched"));
    }

    @Test
    void matchStateMachineSupportsTeacherStudentParentTransitions() throws Exception {
        AuthSession teacherSession = login("teacher2", "123456");
        MvcResult createResult = mockMvc.perform(post("/teacher/matches")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"student_id":1,"request_message":"老师主动发起辅导邀请"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("pending"))
                .andReturn();

        int matchId = readJson(createResult).path("data").path("id").asInt();

        AuthSession studentSession = login("student1", "123456");
        mockMvc.perform(put("/student/matches/" + matchId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"approved":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("pending_parent"));

        AuthSession parentSession = login("parent1", "123456");
        mockMvc.perform(patch("/parent/matches/" + matchId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(parentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"approved":false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("rejected"));
    }

    @Test
    void studentChatSendAppliesModeration() throws Exception {
        AuthSession studentSession = login("student1", "123456");

        MvcResult result = mockMvc.perform(post("/student/chat/send")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"receiver_id":2,"message":"你这个傻瓜"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();

        String storedMessage = readJson(result).path("data").path("message").asText();
        assertThat(storedMessage).doesNotContain("傻瓜");
        assertThat(storedMessage).contains("*");
    }

    @Test
    @Sql(statements = "UPDATE teacher_student_matches SET status = 'pending_parent', parent_confirm = FALSE, updated_at = CURRENT_TIMESTAMP WHERE id = 1001",
            executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
    void teacherCanShareResourceToPendingParentStudentAndStudentCanDownloadIt() throws Exception {
        AuthSession teacherSession = login("teacher1", "123456");
        clearInvocations(webSocketEventService);

        mockMvc.perform(post("/resource-shares/resource/3001")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"student_ids":[1]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].student.id").value(1))
                .andExpect(jsonPath("$.data[0].resource.id").value(3001));
        assertDashboardRefreshRecipients(1, 2, 3, 4);

        AuthSession studentSession = login("student1", "123456");
        MvcResult sharedResources = mockMvc.perform(get("/resource-shares/my")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].resource.id").value(3001))
                .andExpect(jsonPath("$.data[0].resource.teacher.user.name").value("李老师"))
                .andReturn();

        int resourceId = readJson(sharedResources).path("data").path(0).path("resource").path("id").asInt();
        mockMvc.perform(get("/resources/" + resourceId + "/download")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("test_resource.txt")));
    }

    @Test
    void aiChatReturnsConfigErrorWhenAiIsDisabled() throws Exception {
        AuthSession studentSession = login("student1", "123456");

        mockMvc.perform(post("/ai/chat")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"请帮我制定学习计划","role":"student"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("AI 服务未启用，请先配置本地 AI 环境变量"));
    }

    @Test
    void studentAiRecommendationsEndpointCanPersistRecommendations() throws Exception {
        AuthSession studentSession = login("student1", "123456");

        mockMvc.perform(get("/student/matches/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());

        Integer recommendationCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ai_recommendations WHERE student_id = ?",
                Integer.class,
                1);
        assertThat(recommendationCount).isNotNull();
        assertThat(recommendationCount).isGreaterThan(0);
    }

    @Test
    void adminAiConfigContractSupportsReadUpdateAndBlankKeyPreserve() throws Exception {
        AuthSession adminSession = login("admin1", "123456");

        mockMvc.perform(get("/admin/ai/config")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.enabled").value(false))
                .andExpect(jsonPath("$.data.has_api_key").value(false));

        mockMvc.perform(put("/admin/ai/config")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"enabled":true,"api_url":"https://example.com/v1","model":"qwen-test","api_key":"secret-test-key-1234"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.enabled").value(true))
                .andExpect(jsonPath("$.data.api_url").value("https://example.com/v1"))
                .andExpect(jsonPath("$.data.model").value("qwen-test"))
                .andExpect(jsonPath("$.data.has_api_key").value(true))
                .andExpect(jsonPath("$.data.api_key_masked").isNotEmpty());

        mockMvc.perform(put("/admin/ai/config")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"enabled":true,"api_url":"https://example.com/v1","model":"qwen-next","api_key":""}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.model").value("qwen-next"))
                .andExpect(jsonPath("$.data.has_api_key").value(true))
                .andExpect(jsonPath("$.data.api_key_masked").isNotEmpty());

        mockMvc.perform(get("/admin/ai/config")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.enabled").value(true))
                .andExpect(jsonPath("$.data.model").value("qwen-next"))
                .andExpect(jsonPath("$.data.has_api_key").value(true))
                .andExpect(jsonPath("$.data.api_key_masked").isNotEmpty());
    }

    @Test
    void adminUsersContractReturnsPagedRowsAndAcceptsSnakeCaseStatus() throws Exception {
        AuthSession adminSession = login("admin1", "123456");

        mockMvc.perform(get("/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.list[0].username").isNotEmpty())
                .andExpect(jsonPath("$.data.list[0].is_enabled").exists())
                .andExpect(jsonPath("$.data.pagination.page").value(1))
                .andExpect(jsonPath("$.data.pagination.page_size").value(10));

        mockMvc.perform(patch("/admin/users/5/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"is_enabled":0}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(5))
                .andExpect(jsonPath("$.data.is_enabled").value(false));
    }

    @Test
    void adminSettingsContractReturnsTypedFields() throws Exception {
        AuthSession adminSession = login("admin1", "123456");

        mockMvc.perform(get("/admin/settings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.platform_name").value("乡村助学平台"))
                .andExpect(jsonPath("$.data.ai_recommendation_threshold").value("0.75"));

        mockMvc.perform(put("/admin/settings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"platform_name":"重构后平台","ai_recommendation_threshold":"0.82"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.platform_name").value("重构后平台"))
                .andExpect(jsonPath("$.data.ai_recommendation_threshold").value("0.82"));
    }

    @Test
    void adminDashboardContractReportsExplicitPendingAndMatchedCounts() throws Exception {
        AuthSession studentSession = login("student1", "123456");
        createPendingMatch(studentSession, 2, "希望尝试英语辅导");

        AuthSession adminSession = login("admin1", "123456");
        mockMvc.perform(get("/admin/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.users.teacher").value(2))
                .andExpect(jsonPath("$.data.users.student").value(1))
                .andExpect(jsonPath("$.data.users.parent").value(1))
                .andExpect(jsonPath("$.data.matches.matched").value(1))
                .andExpect(jsonPath("$.data.matches.pending").value(1));
    }

    @Test
    void teacherDashboardStatsContractReportsUnreadMessages() throws Exception {
        AuthSession studentSession = login("student1", "123456");
        sendStudentMessage(studentSession, 2, "老师您好，我想确认下周计划");

        AuthSession teacherSession = login("teacher1", "123456");
        mockMvc.perform(get("/teacher/dashboard/stats")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.total_students").value(1))
                .andExpect(jsonPath("$.data.matched_students").value(1))
                .andExpect(jsonPath("$.data.pending_matches").value(0))
                .andExpect(jsonPath("$.data.completed_assessments").value(0))
                .andExpect(jsonPath("$.data.resources_count").value(1))
                .andExpect(jsonPath("$.data.unread_messages").value(1));
    }

    @Test
    @Sql(statements = "UPDATE teacher_student_matches SET status = 'pending_parent', parent_confirm = FALSE, updated_at = CURRENT_TIMESTAMP WHERE id = 1001",
            executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
    void teacherDashboardStatsTreatsPendingParentAsActiveStudent() throws Exception {
        AuthSession teacherSession = login("teacher1", "123456");

        mockMvc.perform(get("/teacher/dashboard/stats")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.total_students").value(1))
                .andExpect(jsonPath("$.data.matched_students").value(0))
                .andExpect(jsonPath("$.data.pending_matches").value(1));
    }

    @Test
    void parentDashboardContractUsesLatestAssessmentDateFromAssessments() throws Exception {
        AuthSession teacherSession = login("teacher1", "123456");
        createTeacherAssessment(teacherSession, 1, 88, "状态稳定", "继续观察", "2026-04-18 09:30:00");

        AuthSession parentSession = login("parent1", "123456");
        mockMvc.perform(get("/parent/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, bearer(parentSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.stats.total_children").value(1))
                .andExpect(jsonPath("$.data.stats.matched_teachers").value(1))
                .andExpect(jsonPath("$.data.stats.pending_matches").value(0))
                .andExpect(jsonPath("$.data.stats.assessment_count").value(1))
                .andExpect(jsonPath("$.data.stats.latest_assessment_date").value("2026-04-18 09:30:00"));
    }

    @Test
    void parentReportsContractReturnsLearningProgressSummaryRows() throws Exception {
        AuthSession teacherSession = login("teacher1", "123456");
        saveTeacherLearningProgress(teacherSession, 1, "英语", 82, 90, "阅读理解继续加强");

        AuthSession parentSession = login("parent1", "123456");
        mockMvc.perform(get("/parent/reports")
                        .header(HttpHeaders.AUTHORIZATION, bearer(parentSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].student_name").value("张小明"))
                .andExpect(jsonPath("$.data[0].subjects_count").value(2))
                .andExpect(jsonPath("$.data[0].average_progress").value(75.0))
                .andExpect(jsonPath("$.data[0].latest_subject").value("英语"))
                .andExpect(jsonPath("$.data[0].latest_notes").value("阅读理解继续加强"))
                .andExpect(jsonPath("$.data[0].score").doesNotExist())
                .andExpect(jsonPath("$.data[0].assessment_date").doesNotExist())
                .andExpect(jsonPath("$.data[0].comments").doesNotExist());
    }

    @Test
    void parentPsychologyContractReturnsSnakeCaseRows() throws Exception {
        AuthSession teacherSession = login("teacher1", "123456");
        createTeacherAssessment(teacherSession, 1, 85, "心理状态平稳", "建议保持", "2026-04-18 14:00:00");

        AuthSession parentSession = login("parent1", "123456");
        mockMvc.perform(get("/parent/psychology")
                        .header(HttpHeaders.AUTHORIZATION, bearer(parentSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].student_name").value("张小明"))
                .andExpect(jsonPath("$.data[0].assessor_name").value("李老师"))
                .andExpect(jsonPath("$.data[0].assessor_role").value("teacher"))
                .andExpect(jsonPath("$.data[0].assessment_date").value("2026-04-18 14:00:00"));
    }

    @Test
    void parentChildrenContractReturnsPagedRowsWithNestedStudentAndAcceptsSnakeCaseUpdate() throws Exception {
        AuthSession parentSession = login("parent1", "123456");

        mockMvc.perform(get("/parent/children")
                        .header(HttpHeaders.AUTHORIZATION, bearer(parentSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.list[0].username").value("student1"))
                .andExpect(jsonPath("$.data.list[0].name").value("张小明"))
                .andExpect(jsonPath("$.data.list[0].student.id").value(1))
                .andExpect(jsonPath("$.data.list[0].student.user.username").value("student1"))
                .andExpect(jsonPath("$.data.list[0].student.user.name").value("张小明"))
                .andExpect(jsonPath("$.data.list[0].learning_needs").value("需要稳定辅导节奏"))
                .andExpect(jsonPath("$.data.list[0].psychological_status").value("良好"))
                .andExpect(jsonPath("$.data.pagination.page").value(1));

        mockMvc.perform(put("/parent/children/1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(parentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"learning_needs":"需要更多陪伴","psychological_status":"需关注","grade":"初二"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.student.id").value(1))
                .andExpect(jsonPath("$.data.student.user.username").value("student1"))
                .andExpect(jsonPath("$.data.learning_needs").value("需要更多陪伴"))
                .andExpect(jsonPath("$.data.psychological_status").value("需关注"))
                .andExpect(jsonPath("$.data.grade").value("初二"));
    }

    @Test
    void teacherStudentsContractReturnsRowsWithNestedStudent() throws Exception {
        AuthSession teacherSession = login("teacher1", "123456");

        mockMvc.perform(get("/teacher/students")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].username").value("student1"))
                .andExpect(jsonPath("$.data[0].name").value("张小明"))
                .andExpect(jsonPath("$.data[0].student.id").value(1))
                .andExpect(jsonPath("$.data[0].student.user.username").value("student1"))
                .andExpect(jsonPath("$.data[0].student.user.name").value("张小明"))
                .andExpect(jsonPath("$.data[0].psychological_status").value("良好"))
                .andExpect(jsonPath("$.data[0].match_status").value("matched"));
    }

    @Test
    @Sql(statements = "UPDATE teacher_student_matches SET status = 'pending_parent', parent_confirm = FALSE, updated_at = CURRENT_TIMESTAMP WHERE id = 1001",
            executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
    void teacherStudentsContractIncludesPendingParentStudents() throws Exception {
        AuthSession teacherSession = login("teacher1", "123456");

        mockMvc.perform(get("/teacher/students")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].username").value("student1"))
                .andExpect(jsonPath("$.data[0].student.id").value(1))
                .andExpect(jsonPath("$.data[0].student.user.username").value("student1"))
                .andExpect(jsonPath("$.data[0].match_status").value("pending_parent"));
    }

    @Test
    @Sql(statements = "UPDATE teacher_student_matches SET status = 'pending_parent', parent_confirm = FALSE, updated_at = CURRENT_TIMESTAMP WHERE id = 1001",
            executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
    void teacherCanManagePsychologyAndLearningProgressForPendingParentStudent() throws Exception {
        AuthSession teacherSession = login("teacher1", "123456");

        mockMvc.perform(get("/teacher/learning-progress/1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].student_id").value(1))
                .andExpect(jsonPath("$.data[0].subject").value("数学"));

        clearInvocations(webSocketEventService);
        mockMvc.perform(post("/teacher/psychology/assessments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"student_id":1,"score":90,"comments":"状态稳定","recommendations":"继续保持","assessment_date":"2026-04-20 10:00:00"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.student_id").value(1))
                .andExpect(jsonPath("$.data.comments").value("状态稳定"));
        assertDashboardRefreshRecipients(1, 2, 3, 4);

        mockMvc.perform(get("/teacher/psychology/assessments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].student_id").value(1));

        clearInvocations(webSocketEventService);
        mockMvc.perform(post("/teacher/learning-progress/1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"subject":"英语","progress":72,"target_score":88,"notes":"阅读理解继续加强"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.student_id").value(1))
                .andExpect(jsonPath("$.data.subject").value("英语"))
                .andExpect(jsonPath("$.data.target_score").value(88.0));
        assertDashboardRefreshRecipients(1, 2, 3, 4);
    }

    @Test
    void studentSendMessageCreatesSingleVisibleRecordAndRefreshesDashboards() throws Exception {
        AuthSession studentSession = login("student1", "123456");
        clearInvocations(webSocketEventService);

        mockMvc.perform(post("/student/chat/send")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"receiver_id":2,"message":"老师您好"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.message").value("老师您好"));
        assertDashboardRefreshRecipients(1, 2, 3);

        AuthSession teacherSession = login("teacher1", "123456");
        mockMvc.perform(get("/teacher/chats/3")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].sender_id").value(3))
                .andExpect(jsonPath("$.data[0].receiver_id").value(2))
                .andExpect(jsonPath("$.data[0].message").value("老师您好"));
    }

    @Test
    void chatTargetsFilterByRoleForTeacherStudentAndParent() throws Exception {
        AuthSession teacherSession = login("teacher1", "123456");
        mockMvc.perform(get("/teacher/chats/targets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken))
                        .param("roles", "student,parent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[?(@.username=='student1')]").isNotEmpty())
                .andExpect(jsonPath("$.data[?(@.username=='parent1')]").isNotEmpty())
                .andExpect(jsonPath("$.data[?(@.username=='admin1')]").isEmpty());

        AuthSession studentSession = login("student1", "123456");
        mockMvc.perform(get("/student/chat/targets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken))
                        .param("roles", "teacher,parent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[?(@.username=='teacher1')]").isNotEmpty())
                .andExpect(jsonPath("$.data[?(@.username=='parent1')]").isNotEmpty())
                .andExpect(jsonPath("$.data[?(@.username=='admin1')]").isEmpty());

        AuthSession parentSession = login("parent1", "123456");
        mockMvc.perform(get("/parent/chats/targets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(parentSession.accessToken))
                        .param("roles", "teacher"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[?(@.username=='teacher1')]").isNotEmpty())
                .andExpect(jsonPath("$.data[?(@.username=='student1')]").isEmpty());
    }

    @Test
    void matchLifecycleEmitsDashboardRefreshForAffectedUsers() throws Exception {
        AuthSession studentSession = login("student1", "123456");
        clearInvocations(webSocketEventService);

        MvcResult createResult = mockMvc.perform(post("/student/matches/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"teacher_id":2,"request_message":"希望获得英语辅导"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("pending"))
                .andReturn();
        assertDashboardRefreshRecipients(1, 3, 4, 5);

        int matchId = readJson(createResult).path("data").path("id").asInt();

        AuthSession teacherSession = login("teacher2", "123456");
        clearInvocations(webSocketEventService);
        mockMvc.perform(put("/teacher/matches/" + matchId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"approved":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("pending_parent"));
        assertDashboardRefreshRecipients(1, 3, 4, 5);

        AuthSession parentSession = login("parent1", "123456");
        clearInvocations(webSocketEventService);
        mockMvc.perform(patch("/parent/matches/" + matchId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(parentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"approved":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("matched"));
        assertDashboardRefreshRecipients(1, 3, 4, 5);
    }

    private AuthSession login(String username, String password) throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.access_token").isNotEmpty())
                .andReturn();

        JsonNode jsonNode = readJson(loginResult);
        Cookie refreshCookie = loginResult.getResponse().getCookie("refresh_token");
        assertThat(refreshCookie).isNotNull();
        return new AuthSession(jsonNode.path("data").path("access_token").asText(), refreshCookie);
    }

    private JsonNode readJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private void createTeacherAssessment(
            AuthSession teacherSession,
            int studentId,
            double score,
            String comments,
            String recommendations,
            String assessmentDate) throws Exception {
        mockMvc.perform(post("/teacher/psychology/assessments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"student_id":%d,"score":%s,"comments":"%s","recommendations":"%s","assessment_date":"%s"}
                                """.formatted(studentId, score, comments, recommendations, assessmentDate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    private void saveTeacherLearningProgress(
            AuthSession teacherSession,
            int studentId,
            String subject,
            double progress,
            double targetScore,
            String notes) throws Exception {
        mockMvc.perform(post("/teacher/learning-progress/" + studentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"subject":"%s","progress":%s,"target_score":%s,"notes":"%s"}
                                """.formatted(subject, progress, targetScore, notes)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    private void createPendingMatch(AuthSession studentSession, int teacherId, String requestMessage) throws Exception {
        mockMvc.perform(post("/student/matches/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"teacher_id":%d,"request_message":"%s"}
                                """.formatted(teacherId, requestMessage)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("pending"));
    }

    private void sendStudentMessage(AuthSession studentSession, int receiverId, String message) throws Exception {
        mockMvc.perform(post("/student/chat/send")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"receiver_id":%d,"message":"%s"}
                                """.formatted(receiverId, message)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    private void assertDashboardRefreshRecipients(Integer... expectedUserIds) {
        verify(webSocketEventService, atLeastOnce()).emitDashboardRefresh(
                argThat((Collection<Integer> recipients) -> recipients != null && recipients.containsAll(List.of(expectedUserIds))),
                argThat((Collection<String> scopes) -> scopes != null && scopes.contains("dashboard")));
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private record AuthSession(String accessToken, Cookie refreshCookie) {
    }
}
