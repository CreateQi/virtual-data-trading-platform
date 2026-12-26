package cn.gudeyou.entity;

import com.baomidou.mybatisplus.annotation.*;

@TableName("gd_plan")
public class Plan {
    @TableId(type = IdType.AUTO)
    public Long id;
    public String name;
    public Integer days;
    public Integer cents;
    public Boolean enabled;
}
