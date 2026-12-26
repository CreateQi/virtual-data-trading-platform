package cn.gudeyou.service;

import org.springframework.stereotype.Service;

import cn.gudeyou.mapper.*;

import java.util.*;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;
import javax.servlet.http.HttpSession;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {
    final Store store;
    final Images images;
    private final CatalogMapper mapper;
    public CatalogService(Store store, Images images, CatalogMapper mapper){
        this.mapper = mapper;
        this.store = store;
        this.images = images;
    }
    public ResponseEntity<FileSystemResource> image(String id) {
        return images.read(id);
    }
    public List<Map<String,Object>> categories() {
        List<Map<String,Object>> rows=mapper.categories();
        for(Map<String,Object> row:rows){
            List<String> covers=new ArrayList<>();
            for(int i=1;i<=3;i++){
                String cover=Objects.toString(row.remove("cover"+i),"");
                if(!cover.isEmpty())covers.add(Images.isId(cover)?"/api/images/"+cover:cover);
            }
            row.put("covers",covers);
        }
        return rows;
    }
    public Map<String,Object> site() {
        Map<String,Object> data=new HashMap<>();
        mapper.settings().forEach(r->data.put((String)r.get("name"),r.get("content")));
        return data;
    }
    public Map<String,Object> list(String q,long category,String sort,int page) {
        String term="%"+q.trim()+"%";
        Map<String,Object> out=new HashMap<>();
        out.put("total",mapper.countMaterials(category, term, sort));
        out.put("items",Images.presentList(mapper.listMaterials(category, term, sort, 15L*Math.max(0L,(long)page-1))));
        return out;
    }
    @Transactional public Map<String,Object> detail(long id) {
        mapper.incrementViews(id);
        Map<String,Object> data=Store.required(mapper.publishedDetail(id));
        Map<String,Object> previous=mapper.previousMaterial(id);
        data.put("previous", previous == null ? null : previous.get("id"));
        data.put("previousTitle", previous == null ? null : previous.get("title"));
        Map<String,Object> next=mapper.nextMaterial(id);
        data.put("next", next == null ? null : next.get("id"));
        data.put("nextTitle", next == null ? null : next.get("title"));
        return Images.present(data);
    }
    public Map<String,Object> summary(long id,HttpSession session) {
        Map<String,Object> result=Images.present(Store.required(mapper.publishedDetail(id)));
        if(session.getAttribute("user")!=null){
            long user=store.user(session);
            result.put("purchased",mapper.purchaseCount(id, user));
            result.put("balance_cents",mapper.balance(user));
        }
        return result;
    }
    @Transactional public Map<String,Object> delivery(long id,HttpSession s) {
        long user=store.user(s);
        if(mapper.incrementDownloads(id, user)!=1)
            throw Store.error(403,"请开通会员或购买已上架的视频");
        return Store.required(mapper.delivery(id));
    }
    public List<Map<String,Object>> plans() {return mapper.activePlans();}
    public List<Map<String,Object>> orders(HttpSession s) {return mapper.buyerOrders(store.user(s));}
    @Transactional(readOnly=true)
    public Map<String,Object> purchases(int page,HttpSession session) {
        long user=store.user(session);
        long total=mapper.orderCount(user);
        long current=Math.min(Math.max(1,page),Math.max(1,(total+9)/10));
        List<Map<String,Object>> rows=mapper.orderPage(user,(current-1)*10);
        for(Map<String,Object> row:rows){
            String cover=Objects.toString(row.get("cover"),"");
            if(Images.isId(cover))row.put("cover","/api/images/"+cover);
        }
        Map<String,Object> result=new HashMap<>();
        result.put("items",rows);
        result.put("page",current);
        result.put("total",total);
        return result;
    }
    public void hidePending(String number,HttpSession session) {
        mapper.hidePending(store.user(session),number);
    }

}
