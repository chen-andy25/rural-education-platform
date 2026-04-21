package com.example.rural_education_platform;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Sql(scripts = {"/schema.sql", "/data.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class BackendIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
    void studentTeacherParentMatchFlowReachesMatched() throws Exception {
        AuthSession studentSession = login("student1", "123456");
        MvcResult createResult = mockMvc.perform(post("/student/matches/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"teacherId":2,"requestMessage":"希望获得英语辅导"}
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
    void studentChatSendAppliesModeration() throws Exception {
        AuthSession studentSession = login("student1", "123456");

        MvcResult result = mockMvc.perform(post("/student/chat/send")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"receiverId":2,"message":"你这个傻瓜"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();

        String storedMessage = readJson(result).path("data").path("message").asText();
        assertThat(storedMessage).doesNotContain("傻瓜");
        assertThat(storedMessage).contains("*");
    }

    @Test
    void teacherShareResourceThenStudentCanQueryIt() throws Exception {
        AuthSession teacherSession = login("teacher1", "123456");
        mockMvc.perform(post("/resource-shares/resource/3001")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentIds":[1]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        AuthSession studentSession = login("student1", "123456");
        mockMvc.perform(get("/resource-shares/my")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].resource.id").value(3001))
                .andExpect(jsonPath("$.data[0].resource.teacher.user.name").value("李老师"));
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
                .andExpect(jsonPath("$.data.pagination.pageSize").value(10));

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
                .andExpect(jsonPath("$.data.totalStudents").value(1))
                .andExpect(jsonPath("$.data.pendingMatches").value(0))
                .andExpect(jsonPath("$.data.completedAssessments").value(0))
                .andExpect(jsonPath("$.data.resourcesCount").value(1))
                .andExpect(jsonPath("$.data.unreadMessages").value(1));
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
                .andExpect(jsonPath("$.data.stats.totalChildren").value(1))
                .andExpect(jsonPath("$.data.stats.matchedTeachers").value(1))
                .andExpect(jsonPath("$.data.stats.pendingMatches").value(0))
                .andExpect(jsonPath("$.data.stats.assessmentCount").value(1))
                .andExpect(jsonPath("$.data.stats.latestAssessmentDate").value("2026-04-18 09:30:00"));
    }

    @Test
    void parentReportsContractReturnsLatestAssessmentPerChild() throws Exception {
        AuthSession teacherSession = login("teacher1", "123456");
        createTeacherAssessment(teacherSession, 1, 72, "第一次评估", "继续辅导", "2026-04-17 08:00:00");
        createTeacherAssessment(teacherSession, 1, 91, "第二次评估", "保持节奏", "2026-04-19 10:30:00");

        AuthSession parentSession = login("parent1", "123456");
        mockMvc.perform(get("/parent/reports")
                        .header(HttpHeaders.AUTHORIZATION, bearer(parentSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].student_name").value("张小明"))
                .andExpect(jsonPath("$.data[0].score").value(91.0))
                .andExpect(jsonPath("$.data[0].assessment_date").value("2026-04-19 10:30:00"))
                .andExpect(jsonPath("$.data[0].comments").value("第二次评估"));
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
    void parentChildrenContractReturnsPagedFlatRowsAndAcceptsSnakeCaseUpdate() throws Exception {
        AuthSession parentSession = login("parent1", "123456");

        mockMvc.perform(get("/parent/children")
                        .header(HttpHeaders.AUTHORIZATION, bearer(parentSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.list[0].username").value("student1"))
                .andExpect(jsonPath("$.data.list[0].name").value("张小明"))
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
                .andExpect(jsonPath("$.data.learning_needs").value("需要更多陪伴"))
                .andExpect(jsonPath("$.data.psychological_status").value("需关注"))
                .andExpect(jsonPath("$.data.grade").value("初二"));
    }

    @Test
    void teacherStudentsContractReturnsFlatRows() throws Exception {
        AuthSession teacherSession = login("teacher1", "123456");

        mockMvc.perform(get("/teacher/students")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacherSession.accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].username").value("student1"))
                .andExpect(jsonPath("$.data[0].name").value("张小明"))
                .andExpect(jsonPath("$.data[0].psychological_status").value("良好"));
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
                                {"studentId":%d,"score":%s,"comments":"%s","recommendations":"%s","assessmentDate":"%s"}
                                """.formatted(studentId, score, comments, recommendations, assessmentDate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    private void createPendingMatch(AuthSession studentSession, int teacherId, String requestMessage) throws Exception {
        mockMvc.perform(post("/student/matches/create")
                        .header(HttpHeaders.AUTHORIZATION, bearer(studentSession.accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"teacherId":%d,"requestMessage":"%s"}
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
                                {"receiverId":%d,"message":"%s"}
                                """.formatted(receiverId, message)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private record AuthSession(String accessToken, Cookie refreshCookie) {
    }
}
