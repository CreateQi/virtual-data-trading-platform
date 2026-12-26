package cn.gudeyou.entity;

import com.baomidou.mybatisplus.annotation.*;

@TableName("gd_category")
public class Category {
    @TableId(type = IdType.AUTO)
    public Long id;
    public String name;
    @TableField("sort_order")
    public Integer sortOrder;
}
