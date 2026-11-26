package com.practice.nice.controller;

import com.practice.nice.config.NiceProperties;
import com.practice.nice.dto.NiceAuthResult;
import com.practice.nice.service.NiceAuthService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nice.intc.module.model.IntcUrlResInfo;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@Slf4j
@Controller
@RequestMapping("/auth/nice")
@RequiredArgsConstructor
public class NiceAuthController {

    private final NiceAuthService niceAuthService;
    private final NiceProperties niceProperties;

    /**
     * 본인인증 요청 페이지
     * - 인증 URL을 생성하여 request.html에 전달
     */
    @GetMapping("/request")
    public String requestAuth(Model model, HttpSession session) {
        try {
            String requestNo = UUID.randomUUID().toString().replace("-", "").substring(0, 20);
            session.setAttribute("niceRequestNo", requestNo);

            IntcUrlResInfo urlResInfo = niceAuthService.requestAuthUrl(requestNo);

            session.setAttribute("niceTransactionId", urlResInfo.getTransactionId());
            model.addAttribute("authUrl", urlResInfo.getAuthUrl());
            model.addAttribute("mockMode", niceProperties.isMockEnabled());

            return "auth/request";
        } catch (Exception e) {
            log.error("본인인증 요청 페이지 로드 실패", e);
            model.addAttribute("errorMessage", e.getMessage());
            return "auth/fail";
        }
    }

    /**
     * NICE 인증 완료 후 콜백
     * - 표준창에서 web_transaction_id 파라미터를 GET으로 전달받음
     * - 세션의 requestNo, transactionId와 함께 인증 결과를 조회
     */
    @GetMapping("/callback")
    public String callback(
            @RequestParam(value = "web_transaction_id", required = false) String webTransactionId,
            Model model,
            HttpSession session) {
        try {
            String requestNo = (String) session.getAttribute("niceRequestNo");
            String transactionId = (String) session.getAttribute("niceTransactionId");

            if (requestNo == null || transactionId == null) {
                model.addAttribute("errorMessage", "인증 세션 정보가 없습니다. 다시 시도해주세요.");
                return "auth/fail";
            }

            NiceAuthResult authResult = niceAuthService.getAuthResult(requestNo, transactionId, webTransactionId);

            session.removeAttribute("niceRequestNo");
            session.removeAttribute("niceTransactionId");
            model.addAttribute("result", authResult);

            return "auth/success";
        } catch (Exception e) {
            log.error("인증 결과 조회 실패", e);
            model.addAttribute("errorMessage", e.getMessage());
            return "auth/fail";
        }
    }

    /**
     * 인증 실패 페이지
     */
    @GetMapping("/fail")
    public String fail(Model model) {
        model.addAttribute("errorMessage", "본인인증에 실패하였습니다.");
        return "auth/fail";
    }
}
