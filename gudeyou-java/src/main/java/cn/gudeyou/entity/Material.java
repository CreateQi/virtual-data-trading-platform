package cn.gudeyou.entity;

import com.baomidou.mybatisplus.annotation.*;

@TableName("gd_material")
public class Material {
    @TableId(type = IdType.AUTO)
    public Long id;
    public String title;
    public String game;
    public Integer categoryId;
    public String description;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    public java.math.BigDecimal price;
    public String cover;
    public String detailImages;
    public String preview;
    public String link;
    public String code;
    public Boolean published;
    public Boolean featured;
    public java.sql.Timestamp updated;
}
