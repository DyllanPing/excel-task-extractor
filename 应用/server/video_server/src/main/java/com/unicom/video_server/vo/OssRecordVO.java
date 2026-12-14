package com.unicom.video_server.vo;

import com.unicom.video_server.dto.OssRecordInfoDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云（商企版）v1.0]
 * @date 2024/8/9
 */

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class OssRecordVO {

    @Schema(description = "总记录数")
    private int total;

    @Schema(description = "总页数")
    private int pages;

    @Schema(description = "当前页面数量")
    private int size;

    @Schema(description = "每页记录数量")
    private int pageSize;

    @Schema(description = "OSS录像列表")
    private List<OssRecordInfoDTO> list;

    @Schema(description = "页码")
    private int pageNum;
}
