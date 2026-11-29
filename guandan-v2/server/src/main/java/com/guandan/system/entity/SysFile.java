package com.guandan.system.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.*;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("sys_file")
public class SysFile extends BaseEntity {
    @ExcelProperty("原始文件名") private String originalName;
    @ExcelProperty("存储对象名") private String objectName;
    @ExcelProperty("访问地址") private String url;
    @ExcelProperty("文件大小(字节)") private Long fileSize;
    @ExcelProperty("文件类型") private String contentType;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("存储方式") private String storage;
    @ExcelProperty("业务类型") private String bizType;
    @ExcelProperty("上传人") private String uploader;
}
