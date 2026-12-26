package cn.gudeyou.service;

import org.springframework.stereotype.Service;

import cn.gudeyou.mapper.*;
import cn.gudeyou.entity.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import static cn.gudeyou.service.Store.*;

@Service
public class ManagementService {
    final Images images;
    private final ManagementMapper mapper;
    private final CategoryMapper categoryMapper;
    private final PlanMapper planMapper;
    private final MaterialMapper materialMapper;
    public ManagementService(Images images, ManagementMapper mapper, CategoryMapper categoryMapper, PlanMapper planMapper, MaterialMapper materialMapper){
        this.mapper = mapper;
        this.categoryMapper = categoryMapper;
        this.planMapper = planMapper;
        this.materialMapper = materialMapper;
        this.images = images;
    }
    public Map<String,String> upload(MultipartFile file) throws IOException {
        return Collections.singletonMap("id",images.upload(file));
    }
    public List<Map<String,Object>> materials() {return Images.presentList(mapper.materials());}
    public void deleteUser(long id) {
        if (mapper.deleteUser(id) == 0) throw Store.error(404, "用户不存在或已删除");
    }

    public List<Map<String,Object>> users() {return mapper.users();}
    public List<Map<String,Object>> plans() {return mapper.plans();}
    public List<Map<String,Object>> orders() {return mapper.orders();}

    private String url(Map<String,String>b,String key,boolean netdisk){
        String value=field(b,key,2048,netdisk);
        if(value.isEmpty())return value;
        try{
            URI uri=URI.create(value);
            if("https".equalsIgnoreCase(uri.getScheme()) && uri.getHost()!=null && uri.getUserInfo()==null &&
                (!netdisk || "pan.baidu.com".equalsIgnoreCase(uri.getHost()))) return value;
        }catch(IllegalArgumentException ignored){}
        throw error(400,"网址无效 "+key);
    }
    private boolean flag(Map<String,String>b,String key){return "true".equals(b.get(key)) || "1".equals(b.get(key));}
    @Transactional public void material(ObjectNode body) {
        Map<String,String> b=new HashMap<>();
        body.fields().forEachRemaining(entry -> {
            if(entry.getValue().isValueNode() && !entry.getValue().isNull())
                b.put(entry.getKey(),entry.getValue().asText());
        });
        Map<String,Object> previous=b.containsKey("id")
            ? Store.required(mapper.lockMaterial(Long.parseLong(b.get("id"))))
            : Collections.emptyMap();
        String cover=Objects.toString(previous.get("cover"),"");
        if(b.containsKey("cover_id")){
            String id=b.get("cover_id");
            if(!id.isEmpty()) cover=images.requireId(id);
            else if(!cover.startsWith("https://") || !cover.equals(b.get("cover"))) cover="";
        }else if(b.containsKey("cover")){
            String value=b.get("cover");
            if(value.startsWith("/api/images/"))cover=images.requireId(value.substring("/api/images/".length()));
            else if(value.isEmpty())cover="";
            else if(!value.equals(cover))cover=images.requireId(value);
        }
        String details=Objects.toString(previous.get("detail_images"),"");
        if(body.has("detail_images")){
            JsonNode nodes=body.get("detail_images");
            if(!nodes.isArray() || nodes.size()>100)throw error(400,"详情图片应为最多 100 个文件 ID 的数组");
            List<String> ids=new ArrayList<>();
            nodes.forEach(node -> ids.add(images.requireId(node.asText())));
            details=String.join(",",ids);
        }
        java.math.BigDecimal price=(java.math.BigDecimal)previous.get("price");
        if(body.has("price")){
            String value=b.getOrDefault("price","").trim();
            if(!value.isEmpty() && !value.matches("[0-9]{1,7}(?:[.][0-9]{1,2})?"))throw error(400,"视频金额最多七位整数、两位小数");
            price=value.isEmpty()?null:new java.math.BigDecimal(value);
        }
        int category=positive(b,"category_id",Integer.MAX_VALUE);
        Store.required(mapper.categoryExists(category));
        
        Material entity = new Material();
        entity.title = field(b,"title",160,true);
        entity.game = field(b,"game",100,true);
        entity.categoryId = category;
        entity.description = field(b,"description",12000,false);
        entity.price = price;
        entity.cover = cover;
        entity.detailImages = details;
        entity.preview = url(b,"preview",false);
        entity.link = url(b,"link",true);
        entity.code = field(b,"code",64,false);
        entity.published = flag(b,"published");
        entity.featured = flag(b,"featured");
        entity.updated = new java.sql.Timestamp(System.currentTimeMillis());
        if (b.get("id") == null) {
            materialMapper.insert(entity);
        } else {
            entity.id = Long.valueOf(b.get("id"));
            if (materialMapper.updateById(entity) == 0 && materialMapper.selectById(entity.id) == null) throw error(404,"记录不存在");
        }
    
    }
    @Transactional public void category(Map<String,String>b) {
        Category entity = new Category();
        if (b.containsKey("sortOrder")) {
            try {
                entity.sortOrder = Integer.valueOf(b.get("sortOrder"));
            } catch (NumberFormatException ex) {
                throw error(400, "排序值必须为整数");
            }
        }
        entity.name = field(b,"name",80,true);
        if (b.get("id") == null) {
            categoryMapper.insert(entity);
        } else {
            entity.id = Long.valueOf(b.get("id"));
            if (categoryMapper.updateById(entity) == 0 && categoryMapper.selectById(entity.id) == null) throw error(404,"记录不存在");
        }
    }
    @Transactional public void plan(Map<String,String>b) {
        Plan entity = new Plan();
        entity.name = field(b,"name",80,true);
        entity.days = positive(b,"days",3650);
        entity.cents = positive(b,"cents",10000000);
        entity.enabled = flag(b,"enabled");
        if (b.get("id") == null) {
            planMapper.insert(entity);
        } else {
            entity.id = Long.valueOf(b.get("id"));
            if (planMapper.updateById(entity) == 0 && planMapper.selectById(entity.id) == null) throw error(404,"记录不存在");
        }
    }
    public List<Map<String,Object>> history(long id) {
        return mapper.history(id);
    }
    @Transactional public void extend(long id,Map<String,String>b) {
        int days=positive(b,"days",3650);
        if(mapper.extendMembership(days, id)!=1) throw error(404,"用户不存在");
        mapper.recordExtension(days, id);
    }
    public Map<String,Object> siteSettings() {
        Map<String,Object> settings = new HashMap<>();
        mapper.siteSettings().forEach(row -> settings.put((String) row.get("name"), row.get("content")));
        return settings;
    }

    @Transactional public void site(Map<String,String>b) {
        if (b.containsKey("invalidEmails")) {
            Set<String> entries = new LinkedHashSet<>();
            for (String raw : field(b,"invalidEmails",10000,false).split(",")) {
                String entry = raw.trim().toLowerCase(Locale.ROOT);
                if (entry.isEmpty()) continue;
                if (!entry.contains("@")) entry = "@" + entry;
                if (!entry.matches("[^@\\s,，]*@[a-z0-9-]+(?:\\.[a-z0-9-]+)+"))
                    throw error(400,"无效邮箱设置格式错误，请填写邮箱地址或域名，并用英文逗号分隔");
                entries.add(entry);
            }
            mapper.saveSetting("invalidEmails", String.join(",", entries));
        }
        for(String key:Arrays.asList("logo","navigation","notice","support","terms","disclaimer")){
            String v="logo".equals(key)?url(b,key,false):field(b,key,10000,false);
            mapper.saveSetting(key, v);
        }
    }
}
