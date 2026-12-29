package vn.edu.ptit.courseproject.shared.web;

import java.util.function.IntFunction;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;

/** Hàm URL do trang cung cấp, giữ nguyên phạm vi, bộ lọc và thứ tự. */
public record PageLinks(String range, int number, String previous, String next) {
    public static PageLinks of(PageRequest request, PageResult<?> result, IntFunction<String> url) {
        int page = request.page();
        long offset = (long) page * request.size();
        long end = offset + result.items().size();
        String range = result.items().isEmpty() ? "0" : (offset + 1) + "–" + end;
        return new PageLinks(range + " / " + result.total(), page + 1,
                page > 0 ? url.apply(page - 1) : null,
                offset + request.size() < result.total() ? url.apply(page + 1) : null);
    }
}
