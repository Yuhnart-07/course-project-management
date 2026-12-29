package vn.edu.ptit.courseproject.shared.pagination;

import java.util.List;

/** total là tổng sau khi lọc quyền, trước khi chia trang. */
public record PageResult<T>(List<T> items, long total) {
    public PageResult {
        items = List.copyOf(items);
        if (total < items.size()) {
            throw new IllegalArgumentException("total must cover all returned items");
        }
    }
}
