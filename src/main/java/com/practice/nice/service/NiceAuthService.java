package com.practice.nice.service;

import com.practice.nice.config.NiceProperties;
import com.practice.nice.dto.NiceAuthResult;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nice.intc.module.IntcClient;
import nice.intc.module.model.AuthResultData;
import nice.intc.module.model.IntcResultReqInfo;
import nice.intc.module.model.IntcResultResInfo;
import nice.intc.module.model.IntcUrlReqInfo;
import nice.intc.module.model.IntcUrlResInfo;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Slf4j
@Service
@RequiredArgsConstructor
public class NiceAuthService {

    private final NiceProperties niceProperties;
    private IntcClient intcClient;

    @PostConstruct
    public void init() {
        intcClient = new IntcClient();
        if (niceProperties.isMockEnabled()) {
            log.info("NICE 본인인증 Mock 모드가 활성화되었습니다.");
        }
    }

    /**
     * NICE 인증 URL을 요청하여 반환한다.
     */
    public IntcUrlResInfo requestAuthUrl(String requestNo) {
        if (niceProperties.isMockEnabled()) {
            return createMockUrlResInfo(requestNo);
        }

        try {
            IntcUrlReqInfo urlReqInfo = new IntcUrlReqInfo();
            urlReqInfo.setApiDomain(niceProperties.getApiUrl());
            urlReqInfo.setClientId(niceProperties.getClientId());
            urlReqInfo.setClientSecret(niceProperties.getClientSecret());
            urlReqInfo.setRequestNo(requestNo);
            urlReqInfo.setResultUrl(niceProperties.getResultUrl());
            urlReqInfo.setSvcTypes(Arrays.asList("M", "F", "U", "I"));

            IntcUrlResInfo urlResInfo = intcClient.getAuthUrl(urlReqInfo);

            if (urlResInfo == null || !"0000".equals(urlResInfo.getReturnCode())) {
                String errorMsg = urlResInfo != null ? urlResInfo.getResultMessage() : "응답 없음";
                log.error("NICE 인증 URL 요청 실패 [code={}, msg={}]",
                        urlResInfo != null ? urlResInfo.getReturnCode() : "null", errorMsg);
                throw new RuntimeException("인증 URL 요청에 실패했습니다: " + errorMsg);
            }

            return urlResInfo;

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("NICE 인증 URL 요청 중 오류 발생", e);
            throw new RuntimeException("인증 URL 요청 중 오류가 발생했습니다.", e);
        }
    }

    /**
     * 콜백에서 받은 정보로 인증 결과를 조회한다.
     * webTransactionId: 표준창에서 콜백 URL로 전달되는 파라미터
     */
    public NiceAuthResult getAuthResult(String requestNo, String transactionId, String webTransactionId) {
        if (niceProperties.isMockEnabled()) {
            return createMockAuthResult();
        }

        try {
            IntcResultReqInfo resultReqInfo = new IntcResultReqInfo();
            resultReqInfo.setApiDomain(niceProperties.getApiUrl());
            resultReqInfo.setClientId(niceProperties.getClientId());
            resultReqInfo.setClientSecret(niceProperties.getClientSecret());
            resultReqInfo.setRequestNo(requestNo);
            resultReqInfo.setTransactionId(transactionId);
            resultReqInfo.setWebTransactionId(webTransactionId);

            IntcResultResInfo resultResInfo = intcClient.getAuthResult(resultReqInfo);

            if (resultResInfo == null || !"0000".equals(resultResInfo.getReturnCode())) {
                String errorMsg = resultResInfo != null ? resultResInfo.getResultMessage() : "응답 없음";
                log.error("NICE 인증 결과 조회 실패: {}", errorMsg);
                throw new RuntimeException("인증 결과 조회에 실패했습니다: " + errorMsg);
            }

            AuthResultData authData = resultResInfo.getAuthResultData();

            return NiceAuthResult.builder()
                    .name(authData.getName())
                    .birthDate(authData.getBirthdate())
                    .gender(authData.getGender())
                    .nationalInfo(authData.getNationalInfo())
                    .mobileNo(authData.getMobileNo())
                    .mobileCo(authData.getMobileCo())
                    .di(authData.getDi())
                    .ci(authData.getCi())
                    .build();

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("NICE 인증 결과 조회 중 오류 발생", e);
            throw new RuntimeException("인증 결과 조회 중 오류가 발생했습니다.", e);
        }
    }

    // --- Mock 데이터 ---

    private IntcUrlResInfo createMockUrlResInfo(String requestNo) {
        log.info("[Mock] 인증 URL 요청 - requestNo: {}", requestNo);
        IntcUrlResInfo resInfo = new IntcUrlResInfo("0000", "성공");
        resInfo.setRequestNo(requestNo);
        resInfo.setAuthUrl(niceProperties.getResultUrl());
        resInfo.setTransactionId("MOCK_TX_" + System.currentTimeMillis());
        return resInfo;
    }

    private NiceAuthResult createMockAuthResult() {
        log.info("[Mock] 인증 결과 반환 - 더미 사용자 데이터");
        return NiceAuthResult.builder()
                .name("홍길동")
                .birthDate("19900101")
                .gender("1")
                .nationalInfo("0")
                .mobileNo("01012345678")
                .mobileCo("SKT")
                .di("MOCK_DI_1234567890abcdef")
                .ci("MOCK_CI_abcdef1234567890")
                .build();
    }
}
