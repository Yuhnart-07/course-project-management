package vn.edu.ptit.courseproject.support.seed;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SeedSourceTest {
    @Test void noUnverifiedSource() throws Exception {
        var f=SeedPlan.load().files().get(0);
        assertThrows(IOException.class,()->SeedPlan.read("files/absent.pdf"));
        assertThrows(IllegalStateException.class,()->sample(f,"../outside.pdf",f.mime(),f.size(),f.sha()).verified());
        assertThrows(IllegalStateException.class,()->sample(f,f.name(),"application/zip",f.size(),f.sha()).verified());
        assertThrows(IllegalStateException.class,()->sample(f,f.name(),f.mime(),f.size()+1,f.sha()).verified());
        assertThrows(IllegalStateException.class,()->sample(f,f.name(),f.mime(),f.size(),"0".repeat(64)).verified());
    }

    private SeedPlan.Sample sample(SeedPlan.Sample f,String name,String mime,int bytes,String hash) {
        return new SeedPlan.Sample(f.course(),f.team(),f.kind(),f.rev(),f.key(),name,mime,bytes,hash);
    }
}
