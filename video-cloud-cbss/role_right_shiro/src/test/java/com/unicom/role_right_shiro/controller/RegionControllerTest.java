package com.unicom.role_right_shiro.controller;

import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.vo.RegionVO;
import com.unicom.utils.ResponseResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云标准产品v1.1]
 */

@ExtendWith(MockitoExtension.class)
class RegionControllerTest {


    @InjectMocks
    private RegionController regionController;

    @Mock
    private RegionService regionService;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void getRegionsTest() {
        when(regionService.getRegionTree()).thenReturn(new ArrayList<>());
        ResponseResult<List<RegionVO>> response = regionController.getRegions();
        assertEquals(200, response.getCode());
    }

}
