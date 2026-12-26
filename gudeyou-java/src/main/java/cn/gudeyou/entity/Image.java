package cn.gudeyou.entity;

import com.baomidou.mybatisplus.annotation.*;

@TableName("gd_image")
public class Image {
    @TableId(type = IdType.INPUT)
    public String id;
    public String folder;
    public String extension;
}
