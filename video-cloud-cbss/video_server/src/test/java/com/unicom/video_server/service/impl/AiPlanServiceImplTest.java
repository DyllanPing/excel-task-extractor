package com.unicom.video_server.service.impl;

import com.unicom.video_server.dto.AiPlanDTO;
import com.unicom.video_server.mapper.AiPlanMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AiPlanServiceImplTest {

    @Mock
    private AiPlanMapper mockAiPlanMapper;

    @InjectMocks
    private AiPlanServiceImpl aiPlanServiceImplUnderTest;

    @Test
    void testInsertOrUpdate() {
        // Setup
        final AiPlanDTO aiPlanDTO = new AiPlanDTO();
        aiPlanDTO.setDeviceId(0L);
        aiPlanDTO.setAlgorithmId(0);
        aiPlanDTO.setCron("cron");
        aiPlanDTO.setWeekDay(1);
        final List<AiPlanDTO> aiPlanList = Arrays.asList(aiPlanDTO);

        // Run the test
        aiPlanServiceImplUnderTest.insertOrUpdate(aiPlanList);

        // Verify the results
        // Confirm AiPlanMapper.insertOrUpdate(...).
        final AiPlanDTO aiPlanDTO1 = new AiPlanDTO();
        aiPlanDTO1.setDeviceId(0L);
        aiPlanDTO1.setAlgorithmId(0);
        aiPlanDTO1.setCron("cron");
        aiPlanDTO1.setWeekDay(1);
        final List<AiPlanDTO> aiPlanList1 = Arrays.asList(aiPlanDTO1);
        verify(mockAiPlanMapper).insertBatchAiPlan(aiPlanList1);
    }
}
