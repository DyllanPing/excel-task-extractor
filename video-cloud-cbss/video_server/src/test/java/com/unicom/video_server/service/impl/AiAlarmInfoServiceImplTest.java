package com.unicom.video_server.service.impl;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.role_right_shiro.mapper.RegionMapper;
import com.unicom.video_server.dto.FalseAlarmDTO;
import com.unicom.video_server.mapper.AiAlarmInfoMapper;
import com.unicom.video_server.vo.PageFalseAlarmVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;


@ExtendWith(MockitoExtension.class)
class AiAlarmInfoServiceImplTest {

    @Mock
    private AiAlarmInfoMapper aiAlarmInfoMapper;

    @Mock
    private RegionMapper regionMapper;

    @InjectMocks
    private AiAlarmInfoServiceImpl aiAlarmInfoService;

    private FalseAlarmDTO falseAlarmDTO;

    private PageFalseAlarmVO pageFalseAlarmVO;

    @BeforeEach
    public void setUp() {
        falseAlarmDTO = new FalseAlarmDTO();
        falseAlarmDTO.setAlgorithmId(1);
        falseAlarmDTO.setRegionId("1");
        falseAlarmDTO.setConfirmMisreport(0);
        falseAlarmDTO.setStartTime("2023-01-01 00:00:00");
        falseAlarmDTO.setEndTime("2023-01-02 00:00:00");
        falseAlarmDTO.setPageNum(1);
        falseAlarmDTO.setPageSize(10);

        pageFalseAlarmVO = new PageFalseAlarmVO();
        pageFalseAlarmVO.setImageName("test.jpg");
        pageFalseAlarmVO.setId(1L);
        pageFalseAlarmVO.setAlgorithmName("testAlgorithm");
        pageFalseAlarmVO.setConfirmMisreport(0);
        pageFalseAlarmVO.setDeviceId("testDeviceId");
        pageFalseAlarmVO.setDeviceName("testDeviceName");
        pageFalseAlarmVO.setRegionId("testRegionId");
        pageFalseAlarmVO.setRegionName("testRegionName");
        pageFalseAlarmVO.setAlarmTime("2023-01-01 00:00:00");
    }

    public interface OssUtilInterface {
        URL getObjectUrl(String fileName, String bucketName);
    }

//    @Test
//    void testPageFalseAlarm_WithRegionId_Success() throws Exception {
//        List<String> regionIds = new ArrayList<>();
//        regionIds.add("1");
//        List<RegionVO> asList = new ArrayList<>();
//        RegionVO regionVO = new RegionVO();
//        regionVO.setId("1");
//        asList.add(regionVO);
//        when(regionMapper.getChildren("1")).thenReturn(asList);
//        when(aiAlarmInfoMapper.pageFalseAlarm(any(), anyInt(), anyList(), anyInt(), anyString(), anyString()))
//                .thenReturn(createIPageWithRecord(pageFalseAlarmVO));
//
//        URL url = new URL("http://example.com/test.jpg");
//        MockedStatic<OssUtil> ossUtil = mockStatic(OssUtil.class);
//
//        IPage<PageFalseAlarmVO> result = aiAlarmInfoService.pageFalseAlarm(falseAlarmDTO);
//
//        assertEquals(1, result.getRecords().size());
//        assertEquals("http://example.com/test.jpg", result.getRecords().get(0).getImageUrl());
//
//        verify(aiAlarmInfoMapper, times(1)).pageFalseAlarm(any(), anyInt(), anyList(), anyInt(), anyString(), anyString());
//    }

//    @Test
//    void testPageFalseAlarm_WithoutRegionId_Success() throws Exception {
//        falseAlarmDTO.setRegionId(null);
//
//        when(aiAlarmInfoMapper.pageFalseAlarm(any(), anyInt(), anyList(), anyInt(), anyString(), anyString()))
//                .thenReturn(createIPageWithRecord(pageFalseAlarmVO));
//
//        URL url = new URL("http://example.com/test.jpg");
//        when(OssUtil.getObjectUrl("test.jpg", any())).thenReturn(url);
//
//        IPage<PageFalseAlarmVO> result = aiAlarmInfoService.pageFalseAlarm(falseAlarmDTO);
//
//        assertEquals(1, result.getRecords().size());
//        assertEquals("http://example.com/test.jpg", result.getRecords().get(0).getImageUrl());
//
//        verify(aiAlarmInfoMapper, times(1)).pageFalseAlarm(any(), anyInt(), anyList(), anyInt(), anyString(), anyString());
//    }

    private IPage<PageFalseAlarmVO> createIPageWithRecord(PageFalseAlarmVO pageFalseAlarmVO) {
        List<PageFalseAlarmVO> records = new ArrayList<>();
        records.add(pageFalseAlarmVO);
        IPage<PageFalseAlarmVO> page = new Page<>();
        page.setRecords(records);
        page.setCurrent(1);
        page.setSize(10);
        page.setTotal(1);
        return page;
    }
}
