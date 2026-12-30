package vn.edu.ptit.courseproject.registration.topic.application;

import java.util.Map;
import java.sql.Timestamp;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.registration.review.application.StaffAccess;
import vn.edu.ptit.courseproject.registration.topic.infrastructure.TopicStore;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.shared.exception.*;

@Service
public class TopicService {
    private final StaffAccess access;
    private final TopicStore store;
    private final ServerTime time;
    public TopicService(StaffAccess access, TopicStore store,ServerTime time) {
        this.access=access;
        this.store=store;
        this.time=time;
    }

    @Transactional
    public String save(long classroom, Map<String,String> form) {
        access.check(classroom,false,true);
        String title = form.getOrDefault("title","").strip();
        String description = form.getOrDefault("description","").strip();
        String key = form.getOrDefault("topic","");
        boolean retire = "retire".equals(form.get("operation"));
        if (!retire && (title.isBlank() || title.codePointCount(0,title.length())>200 || description.isBlank()
                || description.codePointCount(0,description.length())>5000))
            return "Nhập tên tối đa 200 ký tự và mô tả tối đa 5.000 ký tự.";
        long id;
        if (key.isEmpty() && !retire) {
            id = store.create(classroom,title,description,Timestamp.from(time.now()));
        } else {
            id = StaffAccess.id(key);
            var t = store.list(classroom,true).stream().filter(x -> x.id()==id).findFirst()
                    .orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
            if (!t.active() || t.approved()) throw new ContractException(ErrorCode.INVALID_STATE);
            StaffAccess.checkVersion(t.stamp().equals(form.get("stamp")));
            store.update(id,retire ? t.title() : title,retire ? t.description() : description,
                    !retire,Timestamp.from(time.now()));
        }
        access.record(retire ? "TOPIC_RETIRE" : "TOPIC_SAVE","topics",id,key.isEmpty()?null:"ACTIVE",
                retire?"INACTIVE":"ACTIVE",null);
        return null;
    }
}
