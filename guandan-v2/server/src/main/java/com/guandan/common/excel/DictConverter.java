package com.guandan.common.excel;

import com.alibaba.excel.converters.Converter;
import com.alibaba.excel.converters.ReadConverterContext;
import com.alibaba.excel.converters.WriteConverterContext;
import com.alibaba.excel.enums.CellDataTypeEnum;
import com.alibaba.excel.metadata.data.WriteCellData;
import com.guandan.common.annotation.Dict;
import com.guandan.common.utils.SpringUtils;
import com.guandan.system.service.DictService;

import java.lang.reflect.Field;

/** Excel 字典转换：导出时值转标签，导入时标签转值（字段需标注 @Dict） */
public class DictConverter implements Converter<Integer> {
    @Override
    public Class<?> supportJavaTypeKey() { return Integer.class; }

    @Override
    public CellDataTypeEnum supportExcelTypeKey() { return CellDataTypeEnum.STRING; }

    @Override
    public Integer convertToJavaData(ReadConverterContext<?> ctx) {
        String text = ctx.getReadCellData().getType() == CellDataTypeEnum.NUMBER
                ? ctx.getReadCellData().getNumberValue().stripTrailingZeros().toPlainString()
                : ctx.getReadCellData().getStringValue();
        if (text == null || text.isBlank()) return null;
        String type = dictType(ctx.getContentProperty().getField());
        String value = type == null ? text : SpringUtils.getBean(DictService.class).valueOf(type, text.trim());
        try { return Integer.valueOf(value); } catch (Exception e) { return null; }
    }

    @Override
    public WriteCellData<?> convertToExcelData(WriteConverterContext<Integer> ctx) {
        Integer v = ctx.getValue();
        if (v == null) return new WriteCellData<>("");
        String type = dictType(ctx.getContentProperty().getField());
        String label = type == null ? String.valueOf(v) : SpringUtils.getBean(DictService.class).labelOf(type, String.valueOf(v));
        return new WriteCellData<>(label);
    }

    private String dictType(Field f) {
        Dict d = f == null ? null : f.getAnnotation(Dict.class);
        return d == null ? null : d.value();
    }
}
