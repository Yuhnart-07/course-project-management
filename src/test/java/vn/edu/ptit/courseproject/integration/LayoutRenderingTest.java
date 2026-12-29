package vn.edu.ptit.courseproject.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.*;
import java.util.*;
import vn.edu.ptit.courseproject.shared.web.*;
import vn.edu.ptit.courseproject.shared.web.PageShell.*;
import vn.edu.ptit.courseproject.shared.pagination.*;
import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@SpringBootTest(properties="spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
@AutoConfigureMockMvc
@Import(LayoutRenderingTest.Probe.class)
class LayoutRenderingTest {
    @Autowired MockMvc mvc;

    @Test void pages() throws Exception {
        mvc.perform(get("/ui-test")).andExpect(status().isForbidden());
        for (String page : List.of("auth","office","lecturer","student","advisor","combined","history")) {
            String html = mvc.perform(get("/ui-test").session(WebSecurityTest.session(1L)).param("page",page))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertThat(html).containsOnlyOnce("<h1").containsOnlyOnce("<main").containsOnlyOnce("/css/app.css")
                    .contains("lang=\"vi\"").doesNotContain("secret-password","<script>alert","PRIVATE-MARKER");
            if (page.equals("auth")) assertThat(html).doesNotContain("sidebar","<script");
            else {
                assertThat(html).containsOnlyOnce("/js/shared/main.js").containsOnlyOnce("Tổng quan")
                        .contains("&lt;script&gt;","20 MiB","aria-current=\"page\"","1–2");
                if (page.equals("combined")) assertThat(html).contains("Chấm điểm","Cấu hình lớp").containsOnlyOnce(">Kết quả<");
                if (page.equals("student")) assertThat(html).contains("Điểm của tôi").doesNotContain("Chấm điểm");
                if (page.equals("history")) assertThat(html).doesNotContain("Chấm điểm","Lưu nháp");
                if (page.equals("office")) assertThat(html).contains("Phân bổ sinh viên").doesNotContain("Chấm điểm");
            }
            Files.writeString(Path.of("target","ui-"+page+".html"),html);
        }
    }

    @Test void renderExamples() throws Exception {
        for (String name : List.of("list","detail","review")) {
            String html = mvc.perform(get("/ui-test").session(WebSecurityTest.session(1L)).param("page",name))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertThat(html).containsOnlyOnce("<h1").containsOnlyOnce("<main");
            switch (name) {
                case "list" -> assertThat(html).contains("Đã gửi đăng ký","Lần gửi 2","Xem hồ sơ");
                case "detail" -> assertThat(html).contains("Phiên bản 2","GVHD").doesNotContain("Lưu nháp");
                case "review" -> assertThat(html).contains("8,10","Chốt bảng điểm").doesNotContain("Công bố");
            }
            Files.writeString(Path.of("target","ui-"+name+".html"),html);
        }
    }

    @Test void pagination() {
        for (int n : List.of(0,1,2,3,4)) for (int p : List.of(0,1,2)) {
            var data = java.util.stream.IntStream.range(0,n).skip(2*p).limit(2).boxed().toList();
            var links = PageLinks.of(new PageRequest(p,2,null,false),new PageResult<>(data,n), i -> "/?q=a&page="+i);
            assertThat(links.number()).isEqualTo(p+1);
            assertThat(links.previous()).isEqualTo(p==0 ? null : "/?q=a&page="+(p-1));
            assertThat(links.next()).isEqualTo(n>(p+1)*2 ? "/?q=a&page="+(p+1) : null);
            assertThat(links.range()).doesNotContain("1–0");
        }
    }

    // Các mẫu đã lọc trước khi render. Quyết định quyền thật thuộc module sở hữu.
    private static final Map<String, String> VISIBLE = Map.ofEntries(
            Map.entry("lead","Đổi đại diện|Gửi đăng ký"),
            Map.entry("member","Nhóm của tôi"),
            Map.entry("locked","Nhóm đã khóa"),
            Map.entry("expired","Lời mời hết hiệu lực"),
            Map.entry("private","Đề tài riêng"),
            Map.entry("other","Danh sách đề tài"),
            Map.entry("late","Hàng chờ|Quá hạn|Đã gửi đăng ký"),
            Map.entry("capacity","Thiếu nguồn lực hướng dẫn"),
            Map.entry("opportunity","Thiếu cơ hội nộp"),
            Map.entry("criteria","Tiêu chí đánh giá"),
            Map.entry("official","Nộp bài|Hạn đúng hạn|Đóng nhận"),
            Map.entry("advisor","Gửi phản hồi|Phiên bản 2"),
            Map.entry("previous","Lớp phụ trách"),
            Map.entry("draft","Nháp|8,10|Lưu nháp"),
            Map.entry("returned","Lần chốt 1|Đã trả lại"),
            Map.entry("office","Đã chốt|Công bố"),
            Map.entry("own","Điểm của tôi|8,01"),
            Map.entry("before","Tiêu chí đánh giá"),
            Map.entry("coordinator","Đã công bố|8,20|Xuất CSV"),
            Map.entry("supervisor","Đã công bố|8,10|Xuất CSV"),
            Map.entry("closed","Lịch sử|Không hoàn thành"),
            Map.entry("absent","Chưa tham gia"),
            Map.entry("waiting","L02|Xử lý ngoại lệ"));

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource(delimiter=':', value={
            "lead:Chấm điểm",
            "member:Đổi đại diện|Gửi đăng ký",
            "locked:Đổi đại diện|Mời thành viên",
            "expired:Chấp nhận",
            "private:Chấm điểm",
            "other:Đề tài riêng",
            "late:Không hoàn thành",
            "capacity:Thiếu cơ hội nộp",
            "opportunity:Thiếu nguồn lực hướng dẫn",
            "criteria:Sửa tiêu chí|Nộp bài",
            "official:Gửi phản hồi",
            "advisor:Nộp bài",
            "previous:Gửi phản hồi|Nháp|Xuất CSV",
            "draft:Công bố",
            "returned:Nháp|8,10|Lưu nháp",
            "office:Nháp|Xuất CSV",
            "own:Điểm bạn khác|Xuất CSV|Nháp",
            "before:Điểm của tôi|8,01|Nháp",
            "coordinator:Nháp",
            "supervisor:Công bố toàn bảng điểm",
            "closed:Nộp bài|0,00|Chưa tham gia",
            "absent:Không hoàn thành|0,00",
            "waiting:Đăng ký ngay"})
    void limitedModel(String scope,String denied) throws Exception {
        String html = mvc.perform(get("/ui-test").session(WebSecurityTest.session(1L)).param("page",scope+"-scope"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).contains(VISIBLE.get(scope).split("[|]")).doesNotContain(denied.split("[|]"));
    }

    @Controller
    static class Probe {
        static Link link(String label) {
            return new Link(label,"/test/"+Math.abs(label.hashCode()),"\uf02d");
        }
        static Group group(String title,String... labels) {
            return new Group(title,Arrays.stream(labels).map(Probe::link).toList());
        }
        @GetMapping("/ui-test")
        String show(@RequestParam(defaultValue="auth") String page, Model model) {
            if (page.endsWith("-scope")) {
                model.addAttribute("shell",new PageShell("Minh","Mẫu",null,List.of(),List.of(),
                        null,List.of(),List.of()));
                model.addAttribute("visible",Arrays.stream(VISIBLE.get(page.replace("-scope","")).split("[|]"))
                        .map(label -> new StatusBadge(label,"neutral")).toList());
                return "ui-test/scope";
            }
            var all = List.of(
                group("Quản lý đào tạo", "Tài khoản", "Danh mục đào tạo", "Lớp học phần", "Phân bổ sinh viên"),
                group("Điều phối", "Nguồn lực hướng dẫn", "Kế hoạch lớp", "Xử lý ngoại lệ"),
                group("Kết quả", "Kiểm tra và công bố điểm", "Kết thúc lớp"),
                group("Lớp học phần", "Cấu hình lớp", "Đề tài", "Xét duyệt đăng ký", "Phân công GVHD"),
                group("Đánh giá", "Lịch nộp", "Tiêu chí đánh giá", "Kết quả"),
                group("Xử lý cuối đợt", "Hồ sơ không hoàn thành", "Sinh viên chưa tham gia"),
                group("Hướng dẫn", "Đồ án được phân công", "Bài nộp và phản hồi"),
                group("Đánh giá", "Chấm điểm", "Kết quả"),
                group("Đăng ký đồ án", "Nhóm của tôi", "Lời mời", "Danh sách đề tài", "Hồ sơ đăng ký"),
                group("Thực hiện đồ án", "Đồ án của tôi", "Bài nộp và phản hồi", "Tiêu chí đánh giá"),
                group("Kết quả", "Điểm của tôi"));
            List<Group> groups = new ArrayList<>();
            groups.add(group(null,"Tổng quan"));
            groups.addAll(switch(page) {
                case "list" -> all.subList(3,6);
                case "review","detail" -> all.subList(6,8);
                case "office" -> all.subList(0,3);
                case "lecturer" -> all.subList(3,6);
                case "combined" -> all.subList(3,8);
                case "advisor" -> all.subList(6,8);
                case "student" -> all.subList(8,11);
                default -> List.of(group("Hướng dẫn","Đồ án được phân công"));
            });
            var headings = Map.of("list","Xét duyệt đăng ký","detail","Đồ án được phân công","review","Chấm điểm");
            if (headings.containsKey(page)) {
                var course = link(page.equals("list") ? "L04 · Cơ sở dữ liệu" : "L05 · Kỹ thuật phần mềm");
                model.addAttribute("shell",new PageShell("Nguyễn Minh Anh",page.equals("list") ? "GV phụ trách lớp" : "GV hướng dẫn",
                        link(headings.get(page)).url(),groups,List.of(course),course.url(),List.of(link("Tài khoản")),List.of()));
                model.addAttribute("example",page);
                model.addAttribute("heading",headings.get(page));
                if (page.equals("list")) {
                    model.addAttribute("sections",List.of(new Link("Hàng chờ","/queue",""),link("Lịch sử")));
                    model.addAttribute("order",Map.of("new","Mới nhất","old","Cũ nhất"));
                    model.addAttribute("badge",StatusBadge.project("SUBMITTED"));
                    model.addAttribute("paging",PageLinks.of(new PageRequest(0,5,null,false),
                            new PageResult<>(List.of(1),1),i -> "/queue?page="+i));
                } else if (page.equals("detail")) {
                    model.addAttribute("tabs",List.of("Tổng quan","Bài nộp","Phản hồi"));
                    model.addAttribute("details",Map.of("Thành viên","Bảo Ngọc, Anh Tuấn","GVHD","Minh Anh","Đóng nhận","31/12/2026"));
                } else {
                    model.addAttribute("criteria",List.of("Tiến độ · 30%","Sản phẩm · 40%","Báo cáo · 30%"));
                    model.addAttribute("students",List.of("Trần Bảo Ngọc","Phạm Anh Tuấn"));
                    model.addAttribute("points",List.of(8,9,7));
                    model.addAttribute("total","8,10");
                }
                return "ui-test/examples";
            }
            var classes = List.of(link("L05 · Phân tích và thiết kế hệ thống thông tin ".repeat(3)),link("L06"));
            model.addAttribute("shell",new PageShell("Trần Minh",page,link("Tổng quan").url(),groups,
                    page.equals("office") ? List.of() : classes,classes.get(0).url(),
                    List.of(link("Tài khoản cá nhân")),List.of(link("Mẫu"))));
            model.addAttribute("options",Map.of("a","Lớp A","b","Lớp B"));
            model.addAttribute("errors",Map.of("name","Tên không hợp lệ"));
            model.addAttribute("selected",List.of("a"));
            model.addAttribute("value","<script>alert(1)</script>");
            model.addAttribute("badge",StatusBadge.project("SUBMITTED"));
            model.addAttribute("links",PageLinks.of(new PageRequest(0,2,null,false),
                    new PageResult<>(List.of(1,2),3),i -> "/?page="+i));
            return "ui-test/" + (page.equals("auth") ? "auth" : "gallery");
        }
    }

    @Test void statusLabels() {
        var expected = List.of(
            StatusBadge.project("DRAFT"),
            StatusBadge.project("SUBMITTED"),
            StatusBadge.project("REVISION_REQUIRED"),
            StatusBadge.project("REJECTED"),
            StatusBadge.project("APPROVED"),
            StatusBadge.project("IN_PROGRESS"),
            StatusBadge.project("FINAL_SUBMITTED"),
            StatusBadge.project("GRADING"),
            StatusBadge.project("GRADED"),
            StatusBadge.project("COMPLETED"),
            StatusBadge.project("NOT_COMPLETED"),
            StatusBadge.sheet("DRAFT"),
            StatusBadge.sheet("FINALIZED"),
            StatusBadge.sheet("PUBLISHED"));
        assertThat(expected).extracting(StatusBadge::label).containsExactly(
                "Nháp",
                "Đã gửi đăng ký",
                "Yêu cầu sửa",
                "Từ chối",
                "Đã duyệt",
                "Đang thực hiện",
                "Đã nộp cuối kỳ",
                "Đang chấm điểm",
                "Đã chốt điểm",
                "Hoàn thành",
                "Không hoàn thành",
                "Nháp",
                "Đã chốt",
                "Đã công bố");
        assertThat(expected).extracting(StatusBadge::tone).containsExactly(
                "neutral", "information", "warning", "danger", "success", "processing", "information", "processing", "information", "success", "danger", "neutral", "information", "success");
    }
}
