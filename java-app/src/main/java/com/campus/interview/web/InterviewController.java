package com.campus.interview.web;

import com.campus.interview.model.ChatMessage;
import com.campus.interview.model.InterviewSession;
import com.campus.interview.model.InterviewState;
import com.campus.interview.model.ScenarioConfig;
import com.campus.interview.service.ConfigLoader;
import com.campus.interview.service.InterviewEngine;
import com.campus.interview.service.ReportGenerator;
import com.campus.interview.service.ReportRepository;
import com.campus.interview.service.SessionPersistence;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 学生端访谈页面（对应 Python 版 render_student_interview / create_new_interview）。
 * URL 参数：?mode=interview&scenario=canteen&shop=一食堂
 */
@Controller
public class InterviewController {

    private final ConfigLoader configLoader;
    private final SessionPersistence sessionPersistence;
    private final ReportGenerator reportGenerator;
    private final ReportRepository reportRepository;
    private final InterviewEngine interviewEngine;

    public InterviewController(ConfigLoader configLoader,
                               SessionPersistence sessionPersistence,
                               ReportGenerator reportGenerator,
                               ReportRepository reportRepository,
                               InterviewEngine interviewEngine) {
        this.configLoader = configLoader;
        this.sessionPersistence = sessionPersistence;
        this.reportGenerator = reportGenerator;
        this.reportRepository = reportRepository;
        this.interviewEngine = interviewEngine;
    }

    @GetMapping("/interview")
    public String interview(@RequestParam(name = "scenario", required = false) String scenario,
                            @RequestParam(name = "shop", required = false) String shop,
                            HttpSession httpSession,
                            Model model) {
        List<String> scenarios = configLoader.getAvailableScenarios();
        if (scenario == null || scenario.isBlank() || !scenarios.contains(scenario)) {
            model.addAttribute("invalidLink", true);
            return "interview";
        }

        InterviewChatState state = getChatState(httpSession);
        String linkSignature = scenario + "|" + (shop == null ? "" : shop);
        if (!linkSignature.equals(state.getLinkSignature())) {
            // 链接签名变化：重置会话（对应 Python 版 student_link_signature 逻辑）
            state.reset(scenario, shop, linkSignature);
        }

        if (state.getSessionId() == null) {
            createNewInterview(state, scenario, shop);
        }

        model.addAttribute("scenario", scenario);
        model.addAttribute("shop", shop == null || shop.isBlank() ? "该商铺" : shop);
        // 供 JS 回传的原始 shop 参数（保持链接签名一致）
        model.addAttribute("shopParam", shop == null ? "" : shop);
        model.addAttribute("messages", state.getMessages());
        model.addAttribute("sessionId", state.getSessionId());
        return "interview";
    }

    /** 发送一条回答，返回新的助手消息（前端追加渲染）。 */
    @PostMapping(value = "/interview/message", produces = "application/json;charset=UTF-8")
    @ResponseBody
    public Map<String, Object> sendMessage(@RequestParam(name = "scenario") String scenario,
                                           @RequestParam(name = "shop", required = false) String shop,
                                           @RequestParam(name = "message") String message,
                                           HttpSession httpSession) {
        InterviewChatState state = getChatState(httpSession);
        String linkSignature = scenario + "|" + (shop == null ? "" : shop);
        if (state.getSessionId() == null || !linkSignature.equals(state.getLinkSignature())) {
            return Map.of("error", "会话未初始化，请重新打开商家链接");
        }

        InterviewSession session = sessionPersistence.loadSession(state.getSessionId());
        ScenarioConfig config = configLoader.loadScenario(scenario, shop);
        if (session == null) {
            return Map.of("error", "会话初始化失败，请重新打开商家链接");
        }

        state.getMessages().add(new ChatMessage("user", message));

        InterviewEngine.ProcessResult result = interviewEngine.processResponse(session, config, message);

        String reply = result.getNextQuestion();
        if (reply != null) {
            state.getMessages().add(new ChatMessage("assistant", reply));
        }

        // 访谈完成：落报告（对应 Python 版 is_complete 分支）
        boolean justCompleted = false;
        if (session.isComplete() || session.getState() == InterviewState.COMPLETED) {
            if (session.getEndTime() == null) {
                session.setEndTime(LocalDateTime.now());
                justCompleted = true;
            }
            session.setComplete(true);
            if (session.getReportId() == null) {
                String reportMd = reportGenerator.generateReport(session, config);
                var record = reportRepository.createBaseReport(
                        session.getScenarioType(), session.getShopName(), session.getSessionId(), reportMd);
                session.setReportId(record.getReportId());
            }
        }

        sessionPersistence.saveSession(session);

        return Map.of(
                "reply", reply == null ? "" : reply,
                "complete", session.isComplete(),
                "invalid", result.isInvalid(),
                "justCompleted", justCompleted
        );
    }

    private void createNewInterview(InterviewChatState state, String scenario, String shop) {
        String newSessionId = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        InterviewSession session = new InterviewSession();
        session.setSessionId(newSessionId);
        session.setScenarioType(scenario);
        session.setShopName(shop == null || shop.isBlank() ? null : shop);
        sessionPersistence.saveSession(session);

        state.setSessionId(newSessionId);

        // 先发开场白，再发首个正式问题（与 Python 版一致）
        ScenarioConfig config = configLoader.loadScenario(scenario, shop);
        String greeting = interviewEngine.getNextQuestion(session, config);
        if (greeting != null) {
            state.getMessages().add(new ChatMessage("assistant", greeting));
        }
        String firstQuestion = interviewEngine.getNextQuestion(session, config);
        if (firstQuestion != null) {
            state.getMessages().add(new ChatMessage("assistant", firstQuestion));
        }

        // conversation_history 与界面消息保持一致
        session.setConversationHistory(new java.util.ArrayList<>());
        for (ChatMessage msg : state.getMessages()) {
            Map<String, String> m = new java.util.LinkedHashMap<>();
            m.put("role", msg.getRole());
            m.put("content", msg.getContent());
            session.getConversationHistory().add(m);
        }
        sessionPersistence.saveSession(session);
    }

    private InterviewChatState getChatState(HttpSession httpSession) {
        InterviewChatState state = (InterviewChatState) httpSession.getAttribute("interviewChatState");
        if (state == null) {
            state = new InterviewChatState();
            httpSession.setAttribute("interviewChatState", state);
        }
        return state;
    }
}
