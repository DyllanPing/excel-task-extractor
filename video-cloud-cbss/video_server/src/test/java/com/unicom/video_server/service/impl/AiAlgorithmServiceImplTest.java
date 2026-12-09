package com.unicom.video_server.service.impl;

import com.unicom.video_server.entity.AiAlgorithmEntity;
import com.unicom.video_server.mapper.AiAlgorithmMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiAlgorithmServiceImplTest {

    @Mock
    private AiAlgorithmMapper mockAiAlgorithmMapper;

    @InjectMocks
    private AiAlgorithmServiceImpl aiAlgorithmServiceImplUnderTest;

    @Test
    void testGetByCode() {
        // Setup
        final AiAlgorithmEntity expectedResult = new AiAlgorithmEntity();
        expectedResult.setId(0);
        expectedResult.setAlgorithmName("algorithmName");
        expectedResult.setAlgorithmCode("algorithmCode");
        expectedResult.setCreateTime(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        expectedResult.setUpdateTime(LocalDateTime.of(2020, 1, 1, 0, 0, 0));

        // Configure AiAlgorithmMapper.getByCode(...).
        final AiAlgorithmEntity aiAlgorithmEntity = new AiAlgorithmEntity();
        aiAlgorithmEntity.setId(0);
        aiAlgorithmEntity.setAlgorithmName("algorithmName");
        aiAlgorithmEntity.setAlgorithmCode("algorithmCode");
        aiAlgorithmEntity.setCreateTime(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        aiAlgorithmEntity.setUpdateTime(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        when(mockAiAlgorithmMapper.getByCode("algorithmCode")).thenReturn(aiAlgorithmEntity);

        // Run the test
        final AiAlgorithmEntity result = aiAlgorithmServiceImplUnderTest.getByCode("algorithmCode");

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
    }
}
